# NadekoSU
<p align="right"><picture><source media="(prefers-color-scheme: dark)" srcset="NadekoSU-white.svg"><img src="NadekoSU-black.svg" width="220" alt="NadekoSU Icon"></picture></p>


**English** | [简体中文](./zh/README.md)

A [`BakaSU`](https://github.com/Baka-SU/BakaSU) based fork with a reworked manager, extra kernel/userspace features, and an easier, more stable build.

[![Latest release](https://img.shields.io/github/v/release/dre698/NadekoSU?label=Release&logo=github)](https://github.com/dre698/NadekoSU/releases/latest)
[![Latest CI build (nightly.link)](https://img.shields.io/badge/nightly.link-Latest%20CI%20Build-800080)](https://nightly.link/dre698/NadekoSU/workflows/build-manager/main)
[![Channel](https://img.shields.io/badge/Follow-Telegram-blue.svg?logo=telegram)](https://t.me/dre698trashes)
[![Kernel License: GPL v2](https://img.shields.io/badge/License-GPL%20v2-orange.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![Other part License：GPL v3](https://img.shields.io/github/license/dre698/NadekoSU?logo=gnu)](/LICENSE)

## Features

1. Kernel-based `su` and root access management
2. Module system based on [metamodules](https://kernelsu.org/guide/metamodule.html): Pluggable infrastructure for systemless modifications.
3. [App Profile](https://kernelsu.org/guide/app-profile.html): Lock up the root power in a cage
4. Support non-GKI and GKI 1.0
5. Built-in susfs management tool
6. Multi manager support: with `CONFIG_KSU_MULTI_MANAGER_SUPPORT` enabled (on by default in the CI LKM builds), the kernel also accepts these managers besides NadekoSU: [Official KernelSU](https://github.com/tiann/KernelSU), [RKSU](https://github.com/rsuntk/KernelSU), [MKSU](https://github.com/5ec1cff/KernelSU), [SukiSU Nova](https://github.com/SukiSU-Ultra/SukiSU-Ultra), [BakaSU](https://github.com/Baka-SU/BakaSU), [KernelSU-Next](https://github.com/KernelSU-Next/KernelSU-Next), [KOWX712](https://github.com/KOWX712/KernelSU), [FinaSU](https://github.com/LyraVoid/FinaSU) and [MamboSU](https://github.com/RapliVx/KernelSU)

### What's new in NadekoSU

- **Manager UI**: selectable Home layout (Circle UI / Dashboard UI), custom Home banner with crop, floating navigation bar, liquid glass bar on supported devices, and a redesigned Theme settings page
- **Module repo**: choose the module source (KernelSU registry, community repositories, or a custom Magisk-format repo URL)
- **Nadeko Hide**: hides selected boot properties early at boot, toggled in Settings or with `ksud boot-hide status|enable|disable`
- **Build**: CI builds the manager, `ksud`, `ksuinit` and the LKMs (GKI 5.10 to 6.12), then publishes the APK as a GitHub release on `v*` tags

## Compatibility Status

- NadekoSU officially supports Android GKI 2.0 devices (kernel 5.10+).

- Older kernels (3.4+) are also compatible, but the kernel will have to be built manually.

- Currently, only `arm64-v8a`, `armeabi-v7a` and `X86_64`are supported.

- [SuSFS](https://gitlab.com/simonpunk/susfs4ksu) in this project is **Only** support backport to kernel 4.3+

- `Tracepoint Syscall Redirect hook` is only support with GKI2(5.10+) kernel

## Hook Mode
- `Tracepoint Syscall Redirect hook` The default hook mode, from [upstream](https://github.com/tiann/KernelSU), but its only support GKI2 kernel with `arm64-v8a` or `x86_64` ABI
- `Manual Hook` The most compatible Hook, support from Linux kernel 3.4 to Linux kernel 6.18
- `SuSFS Inline Hook` An hook from [SuSFS](https://github.com/simonpunk/susfs4ksu), like `Manual Hook`, but provide from `SuSFS` project, not this project

## Download

Get the latest APK from [Releases](https://github.com/dre698/NadekoSU/releases/latest), or a CI build from [nightly.link](https://nightly.link/dre698/NadekoSU/workflows/build-manager/main).

## License

- The file in the “kernel” directory is under [GPL-2.0-only](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html) license.
- The images of the files `ic_launcher(?!.*alt.*).*` with anime character sticker are copyrighted by [怡子曰曰](https://space.bilibili.com/10545509), the Brand Intellectual Property in the images is owned by [明风 OuO](https://space.bilibili.com/274939213), and the vectorization is done by @MiRinChan. Before using these files, in addition to complying with [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International](https://creativecommons.org/licenses/by-nc-sa/4.0/legalcode.txt), you also need to comply with the authorization of the two authors to use these artistic contents.
- Except for the files or directories mentioned above, all other parts are under [GPL-3.0 or later](https://www.gnu.org/licenses/gpl-3.0.html) license.

## Translation

To add or fix a manager translation, edit `manager/app/src/main/res/values-<code>/strings.xml` and open a pull request.

## Credit

- [KernelSU](https://github.com/tiann/KernelSU): upstream
- [Baka-SU/BakaSU](https://github.com/Baka-SU/BakaSU): fork source
- [SukiSU Nova](https://github.com/SukiSU-Ultra/SukiSU-Ultra): upstream of BakaSU

<details>
<summary>SukiSU's credit</summary>

- [KernelSU](https://github.com/tiann/KernelSU): upstream
- [MKSU](https://github.com/5ec1cff/KernelSU): Magic Mount
- [RKSU](https://github.com/rsuntk/KernelsU): support non-GKI
- [susfs](https://gitlab.com/simonpunk/susfs4ksu): An addon root hiding kernel patches and userspace module for KernelSU.
- [KernelPatch](https://github.com/bmax121/KernelPatch): KernelPatch is a key part of the APatch implementation of the kernel module
</details>

<details>
<summary>KernelSU's credit</summary>

- [Kernel-Assisted Superuser](https://git.zx2c4.com/kernel-assisted-superuser/about/): The KernelSU idea.
- [Magisk](https://github.com/topjohnwu/Magisk): The powerful root tool.
- [genuine](https://github.com/brevent/genuine/): APK v2 signature validation.
- [Diamorphine](https://github.com/m0nad/Diamorphine): Some rootkit skills.
</details>
