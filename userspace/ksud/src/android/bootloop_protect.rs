//! Built-in bootloop protection.
//!
//! Two layers, both gated by one marker file (`.bootloop_protect`):
//!
//! 1. Boot counter: incremented in post-fs-data, cleared in boot-completed. If three boots in a
//!    row never reached boot-completed, every module is disabled and the device reboots.
//! 2. Watchdog: a small daemon started from the `service` stage. It waits for `sys.boot_completed`
//!    (timeout), then keeps an eye on SystemUI for a short window. On failure it disables every
//!    module and reboots.
//!
//! Neither layer runs in safe mode, in late-load (jailbreak) mode or when Magisk is present.
//! A trip only reboots if at least one enabled module was actually disabled, so a failure that is
//! not caused by modules can never turn into an endless reboot loop.

use std::{
    fs::{self, File, OpenOptions},
    io::Write,
    os::{fd::AsRawFd, unix::fs::OpenOptionsExt},
    path::Path,
    process::Command as Process,
    thread,
    time::{Duration, Instant, SystemTime, UNIX_EPOCH},
};

use anyhow::{Context, Result, bail};
use clap::Subcommand;
use const_format::concatcp;
use log::{info, warn};

use crate::{
    android::{ksucalls, module, utils},
    defs,
};

const MARKER_PATH: &str = concatcp!(crate::defs::WORKING_DIR, ".bootloop_protect");
const COUNTER_PATH: &str = concatcp!(crate::defs::WORKING_DIR, ".bootloop_count");
const WATCHDOG_LOCK_PATH: &str = concatcp!(crate::defs::WORKING_DIR, ".bootloop_watchdog.lock");
const LATE_LOAD_STATE_PATH: &str = concatcp!(crate::defs::WORKING_DIR, ".bootloop_late_load");
const LOG_PATH: &str = concatcp!(crate::defs::LOG_DIR, "bootloop_protect.log");

/// Failed boots in a row before modules are disabled.
const MAX_FAILED_BOOTS: u32 = 3;
/// Time allowed for `sys.boot_completed` to become 1.
const BOOT_TIMEOUT: Duration = Duration::from_secs(180);
const POLL_INTERVAL: Duration = Duration::from_secs(5);
/// How long SystemUI is watched after boot completed.
const SYSTEMUI_WINDOW: Duration = Duration::from_secs(180);
/// SystemUI may be down this long before it counts as a failure.
const SYSTEMUI_DOWN_LIMIT: Duration = Duration::from_secs(25);
const SYSTEMUI_PROCESS: &str = "com.android.systemui";
/// Late-load (temp root): how long a fresh session is watched before it counts as stable.
const LATE_LOAD_WINDOW: Duration = Duration::from_secs(90);
const LOG_MAX_BYTES: u64 = 64 * 1024;

#[derive(Debug, Clone, Subcommand)]
pub enum Command {
    Status,
    Enable,
    Disable,
}

fn is_enabled() -> bool {
    Path::new(MARKER_PATH).exists()
}

fn log_line(msg: &str) {
    info!("bootloop_protect: {msg}");
    let _ = fs::create_dir_all(defs::LOG_DIR);
    if fs::metadata(LOG_PATH).map(|m| m.len()).unwrap_or(0) > LOG_MAX_BYTES {
        let _ = fs::remove_file(LOG_PATH);
    }
    let ts = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_secs())
        .unwrap_or(0);
    if let Ok(mut f) = OpenOptions::new().create(true).append(true).open(LOG_PATH) {
        let _ = writeln!(f, "{ts} {msg}");
    }
}

fn read_counter() -> u32 {
    fs::read_to_string(COUNTER_PATH)
        .ok()
        .and_then(|s| s.trim().parse().ok())
        .unwrap_or(0)
}

fn write_counter(value: u32) -> Result<()> {
    let mut file = OpenOptions::new()
        .write(true)
        .create(true)
        .truncate(true)
        .mode(0o600)
        .open(COUNTER_PATH)
        .with_context(|| format!("Open {COUNTER_PATH}"))?;
    write!(file, "{value}").context("Write boot counter")?;
    file.sync_all().context("Sync boot counter")?;
    Ok(())
}

fn clear_counter() {
    let _ = fs::remove_file(COUNTER_PATH);
}

fn write_marker() -> Result<()> {
    let file = OpenOptions::new()
        .write(true)
        .create(true)
        .truncate(true)
        .mode(0o600)
        .open(MARKER_PATH)
        .with_context(|| format!("Open {MARKER_PATH}"))?;
    file.sync_all().context("Sync bootloop protect marker")?;
    Ok(())
}

fn remove_marker() -> Result<()> {
    match fs::remove_file(MARKER_PATH) {
        Ok(()) => Ok(()),
        Err(e) if e.kind() == std::io::ErrorKind::NotFound => Ok(()),
        Err(e) => Err(e).context("Remove bootloop protect marker"),
    }
}

/// Protection applies only on a normal boot with the toggle on.
fn guard_applicable() -> bool {
    if !is_enabled() {
        return false;
    }
    if utils::has_magisk() {
        return false;
    }
    if ksucalls::is_late_load() {
        return false;
    }
    if utils::is_safe_mode() {
        return false;
    }
    true
}

fn enabled_module_count() -> usize {
    let Ok(dir) = fs::read_dir(defs::MODULE_DIR) else {
        return 0;
    };
    dir.flatten()
        .map(|e| e.path())
        .filter(|p| {
            p.is_dir()
                && !p.join(defs::DISABLE_FILE_NAME).exists()
                && !p.join(defs::REMOVE_FILE_NAME).exists()
        })
        .count()
}

fn reboot() -> bool {
    unsafe { libc::sync() };
    match Process::new("reboot").status() {
        Ok(_) => true,
        Err(e) => {
            warn!("bootloop_protect: reboot failed: {e}");
            false
        }
    }
}

/// Disable every module and reboot. Returns true when a reboot was issued.
fn trip(reason: &str) -> bool {
    log_line(&format!("bootloop detected: {reason}"));
    clear_counter();

    let active = enabled_module_count();
    if active == 0 {
        log_line("no enabled module left, not rebooting");
        return false;
    }
    if let Err(e) = module::disable_all_modules() {
        warn!("bootloop_protect: disable all modules failed: {e:#}");
        log_line("disable all modules failed, not rebooting");
        return false;
    }
    log_line(&format!("disabled {active} module(s), rebooting"));
    reboot()
}

/// post-fs-data hook. Returns true when a reboot was issued and the rest of post-fs-data must
/// be skipped.
pub fn on_post_fs_data() -> bool {
    if !guard_applicable() {
        return false;
    }
    let failed = read_counter();
    if failed >= MAX_FAILED_BOOTS {
        return trip(&format!("{failed} boots in a row did not complete"));
    }
    if let Err(e) = write_counter(failed + 1) {
        warn!("bootloop_protect: write boot counter failed: {e:#}");
    }
    false
}

/// boot-completed hook: this boot survived, reset the counter.
pub fn confirm_boot() {
    clear_counter();
}

fn boot_completed() -> bool {
    utils::getprop("sys.boot_completed").as_deref() == Some("1")
}

/// When pidof cannot be run, assume SystemUI is fine rather than risking a false trip.
fn systemui_running() -> bool {
    match Process::new("pidof").arg(SYSTEMUI_PROCESS).output() {
        Ok(out) => out.status.success(),
        Err(_) => true,
    }
}

fn acquire_watchdog_lock() -> Option<File> {
    let file = OpenOptions::new()
        .write(true)
        .create(true)
        .truncate(false)
        .mode(0o600)
        .open(WATCHDOG_LOCK_PATH)
        .ok()?;
    let rc = unsafe { libc::flock(file.as_raw_fd(), libc::LOCK_EX | libc::LOCK_NB) };
    if rc == 0 { Some(file) } else { None }
}

fn run_watchdog() {
    let Some(_lock) = acquire_watchdog_lock() else {
        info!("bootloop_protect: watchdog already running");
        return;
    };

    let started = Instant::now();
    loop {
        if !is_enabled() {
            return;
        }
        if boot_completed() {
            break;
        }
        if started.elapsed() >= BOOT_TIMEOUT {
            trip(&format!(
                "boot not completed after {}s",
                BOOT_TIMEOUT.as_secs()
            ));
            return;
        }
        thread::sleep(POLL_INTERVAL);
    }

    let window_start = Instant::now();
    let mut down_since: Option<Instant> = None;
    while window_start.elapsed() < SYSTEMUI_WINDOW {
        thread::sleep(POLL_INTERVAL);
        if !is_enabled() {
            return;
        }
        // System restarting (soft reboot): nothing to judge until it is back.
        if !boot_completed() || systemui_running() {
            down_since = None;
            continue;
        }
        let since = *down_since.get_or_insert_with(Instant::now);
        if since.elapsed() >= SYSTEMUI_DOWN_LIMIT {
            trip(&format!(
                "SystemUI down for {}s",
                SYSTEMUI_DOWN_LIMIT.as_secs()
            ));
            return;
        }
    }
}

/// service-stage hook: start the watchdog daemon. Returns immediately in the caller.
pub fn start_watchdog() {
    if !guard_applicable() {
        return;
    }
    match utils::create_daemon(true) {
        Ok(true) => {
            run_watchdog();
            unsafe { libc::_exit(0) }
        }
        Ok(false) => {}
        Err(e) => warn!("bootloop_protect: start watchdog failed: {e:#}"),
    }
}

// ---------------------------------------------------------------------------------------------
// Late-load (temp root, e.g. `ksud late-load --magica`).
//
// No init events fire here and a real reboot drops root, so the boot counter and the watchdog
// above do not apply. Instead each late-load session is tracked by kernel boot_id:
// state = "<boot_id>\n<failed sessions>". A session that never got stable leaves its state
// behind; the next session on a different boot counts it as failed. After MAX_FAILED_BOOTS
// failed sessions every module is disabled and module stages are skipped. Never reboots.
// ---------------------------------------------------------------------------------------------

fn current_boot_id() -> String {
    fs::read_to_string("/proc/sys/kernel/random/boot_id")
        .map(|s| s.trim().to_string())
        .unwrap_or_default()
}

fn late_load_applicable() -> bool {
    is_enabled() && !utils::has_magisk() && !utils::is_safe_mode()
}

fn read_late_state() -> Option<(String, u32)> {
    let content = fs::read_to_string(LATE_LOAD_STATE_PATH).ok()?;
    let mut lines = content.lines();
    let boot_id = lines.next()?.trim().to_string();
    let failed = lines.next().and_then(|l| l.trim().parse().ok()).unwrap_or(0);
    Some((boot_id, failed))
}

fn write_late_state(boot_id: &str, failed: u32) -> Result<()> {
    let mut file = OpenOptions::new()
        .write(true)
        .create(true)
        .truncate(true)
        .mode(0o600)
        .open(LATE_LOAD_STATE_PATH)
        .with_context(|| format!("Open {LATE_LOAD_STATE_PATH}"))?;
    write!(file, "{boot_id}\n{failed}\n").context("Write late-load state")?;
    file.sync_all().context("Sync late-load state")?;
    Ok(())
}

fn clear_late_state() {
    let _ = fs::remove_file(LATE_LOAD_STATE_PATH);
}

/// Called from `late_load::run` after module updates are applied and before any module code
/// runs. Returns true when modules were just disabled and the module stages must be skipped.
pub fn on_late_load() -> bool {
    if !late_load_applicable() {
        return false;
    }
    let boot_id = current_boot_id();
    if boot_id.is_empty() {
        warn!("bootloop_protect: boot_id unavailable, skip late-load guard");
        return false;
    }
    let failed = match read_late_state() {
        Some((prev, n)) if prev != boot_id => n + 1,
        Some((_, n)) => n,
        None => 0,
    };
    if failed >= MAX_FAILED_BOOTS {
        log_line(&format!(
            "late-load: {failed} sessions in a row never became stable"
        ));
        clear_late_state();
        let active = enabled_module_count();
        if active == 0 {
            log_line("late-load: no enabled module left, continuing normally");
            return false;
        }
        if let Err(e) = module::disable_all_modules() {
            warn!("bootloop_protect: disable all modules failed: {e:#}");
            log_line("late-load: disable all modules failed, continuing normally");
            return false;
        }
        log_line(&format!("late-load: disabled {active} module(s)"));
        return true;
    }
    if let Err(e) = write_late_state(&boot_id, failed) {
        warn!("bootloop_protect: write late-load state failed: {e:#}");
    }
    false
}

fn run_late_load_confirm() {
    let Some(_lock) = acquire_watchdog_lock() else {
        info!("bootloop_protect: watchdog already running");
        return;
    };
    let started = Instant::now();
    let mut down_since: Option<Instant> = None;
    while started.elapsed() < LATE_LOAD_WINDOW {
        thread::sleep(POLL_INTERVAL);
        if !is_enabled() {
            clear_late_state();
            return;
        }
        if !boot_completed() || systemui_running() {
            down_since = None;
            continue;
        }
        let since = *down_since.get_or_insert_with(Instant::now);
        if since.elapsed() >= SYSTEMUI_DOWN_LIMIT {
            log_line(&format!(
                "late-load: SystemUI down for {}s, disabling all modules (no reboot)",
                SYSTEMUI_DOWN_LIMIT.as_secs()
            ));
            if enabled_module_count() > 0 {
                if let Err(e) = module::disable_all_modules() {
                    warn!("bootloop_protect: disable all modules failed: {e:#}");
                }
            }
            clear_late_state();
            return;
        }
    }
    clear_late_state();
    log_line("late-load: session stable");
}

/// Called at the end of `late_load::run`: watch the new session in a daemon and confirm it.
pub fn start_late_load_confirm() {
    if !late_load_applicable() {
        return;
    }
    match utils::create_daemon(false) {
        Ok(true) => {
            run_late_load_confirm();
            unsafe { libc::_exit(0) }
        }
        Ok(false) => {}
        Err(e) => warn!("bootloop_protect: start late-load confirm failed: {e:#}"),
    }
}

fn ensure_root() -> Result<()> {
    if unsafe { libc::geteuid() } != 0 {
        bail!("Root is required for bootloop protection");
    }
    Ok(())
}

pub fn run(command: &Command) -> Result<()> {
    ensure_root()?;
    match command {
        Command::Status => {
            println!("{}", if is_enabled() { "enabled" } else { "disabled" });
            Ok(())
        }
        Command::Enable => {
            clear_counter();
            clear_late_state();
            write_marker()
        }
        Command::Disable => {
            clear_counter();
            clear_late_state();
            remove_marker()
        }
    }
}
