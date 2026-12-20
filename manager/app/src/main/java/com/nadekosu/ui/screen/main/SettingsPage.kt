package com.nadekosu.ui.screen.main

import com.nadekosu.ui.theme.NadekoMiuixTheme
import com.nadekosu.ui.component.popupGlassActive
import com.nadekosu.ui.component.GlassSheet
import com.nadekosu.ui.component.PopupTextButton
import com.nadekosu.ui.component.TopBarScope
import com.nadekosu.ui.component.AdaptiveTopAppBar
import com.nadekosu.ui.component.rememberMainScrollBehavior
import com.nadekosu.ui.component.rememberTopBarAutoHide
import com.nadekosu.ui.component.topBarAutoHide
import com.nadekosu.ui.theme.BackgroundManager
import com.nadekosu.ui.screen.themeSettings.util.restartActivity
import com.nadekosu.ui.screen.themeSettings.component.LanguageSelectionDialog
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Translate
import androidx.compose.material.icons.twotone.DisplaySettings
import com.nadekosu.data.UiStyle
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.Article
import androidx.compose.material.icons.automirrored.twotone.Undo
import androidx.compose.material.icons.twotone.Adb
import androidx.compose.material.icons.twotone.BugReport
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.material.icons.twotone.DeleteForever
import androidx.compose.material.icons.twotone.ElectricalServices
import androidx.compose.material.icons.twotone.Fence
import androidx.compose.material.icons.twotone.FolderDelete
import androidx.compose.material.icons.twotone.FolderOff
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Policy
import androidx.compose.material.icons.twotone.VisibilityOff
import androidx.compose.material.icons.twotone.RadioButtonChecked
import androidx.compose.material.icons.twotone.RadioButtonUnchecked
import androidx.compose.material.icons.twotone.RemoveCircle
import androidx.compose.material.icons.twotone.RemoveModerator
import androidx.compose.material.icons.twotone.RestartAlt
import androidx.compose.material.icons.twotone.Save
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.Share
import androidx.compose.material.icons.twotone.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nadekosu.BuildConfig
import com.nadekosu.Natives
import com.nadekosu.R
import com.nadekosu.ksuApp
import com.nadekosu.ui.component.ConfirmResult
import com.nadekosu.ui.component.DialogHandle
import com.nadekosu.ui.component.SwipeableSnackbarHost
import com.nadekosu.ui.component.ksuIsValid
import com.nadekosu.ui.component.rememberConfirmDialog
import com.nadekosu.ui.component.rememberCustomDialog
import com.nadekosu.ui.component.rememberLoadingDialog
import com.nadekosu.ui.component.settings.SegmentedColumn
import com.nadekosu.ui.component.settings.SettingsBaseWidget
import com.nadekosu.ui.component.settings.SettingsChooseWidget
import com.nadekosu.ui.component.settings.SettingsJumpPageWidget
import com.nadekosu.ui.component.settings.SettingsSwitchWidget
import com.nadekosu.ui.navigation.LocalNavigator
import com.nadekosu.ui.navigation.Route
import com.nadekosu.ui.screen.FlashIt
import com.nadekosu.ui.theme.CardConfig
import com.nadekosu.ui.theme.ThemeConfig
import com.nadekosu.ui.theme.blurEffect
import com.nadekosu.ui.theme.blurSource
import com.nadekosu.ui.util.LocalIsCurrentPage
import com.nadekosu.ui.util.LocalSnackbarHost
import com.nadekosu.ui.util.SusfsLkmState
import com.nadekosu.ui.util.getBugreportFile
import com.nadekosu.ui.util.getSusfsLkmState
import com.nadekosu.ui.util.loadSusfsLkmNow
import com.nadekosu.ui.util.setSusfsLkmEnabled
import com.nadekosu.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * @author ShirkNeko
 * @date 2025/9/29.
 */
private val SPACING_MEDIUM = 8.dp
private val SPACING_LARGE = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialSettingsPage(bottomPadding: Dp) {
    val navigator = LocalNavigator.current
    val scrollBehavior = rememberMainScrollBehavior(rememberTopAppBarState())
    val snackBarHost = LocalSnackbarHost.current
    val context = LocalContext.current
    val settingsViewModel = viewModel<SettingsViewModel>(viewModelStoreOwner = ksuApp)
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val isCurrentPage = LocalIsCurrentPage.current
    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) settingsViewModel.loadFeatureSettings(context)
    }

    val autoHide = rememberTopBarAutoHide()

    Scaffold(
        modifier = Modifier.nestedScroll(autoHide),
        topBar = {
            TopBarScope(autoHide) {
                Box(Modifier.topBarAutoHide(autoHide)) {
                    TopBar(scrollBehavior = scrollBehavior)
                }
            }
        },
        snackbarHost = {
            SwipeableSnackbarHost(
                modifier = Modifier.padding(bottom = bottomPadding),
                hostState = snackBarHost
            )
        },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        val loadingDialog = rememberLoadingDialog()
        var showBottomsheet by remember { mutableStateOf(false) }
        val logSaved = stringResource(R.string.log_saved)
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var susfsLkm by remember { mutableStateOf<SusfsLkmState?>(null) }
        var susfsLkmBusy by remember { mutableStateOf(false) }
        LaunchedEffect(isCurrentPage) {
            if (isCurrentPage) susfsLkm = runCatching { getSusfsLkmState() }.getOrNull()
        }
        val exportBugreportLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/gzip")
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch(Dispatchers.IO) {
                loadingDialog.show()
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    getBugreportFile(context).inputStream().use {
                        it.copyTo(output)
                    }
                }
                loadingDialog.hide()
                snackBarHost.showSnackbar(logSaved)
            }
        }

        LazyColumn(
            modifier =
                Modifier
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .blurSource(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 5.dp,
                start = 0.dp,
                end = 0.dp,
                bottom = innerPadding.calculateBottomPadding() + bottomPadding + 15.dp
            )
        ) {
            // Update checks
            item {
                SegmentedColumn {
                        expandableItem(
                            expanded = uiState.checkUpdate,
                            topContent = {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Update,
                                    title = stringResource(R.string.settings_check_update),
                                    description = stringResource(R.string.settings_check_update_summary),
                                    checked = uiState.checkUpdate,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.handleCheckUpdateChange(context, enabled)
                                    }
                                )
                            }
                        ) {
                            item(
                                topPadding = 1.dp
                            ) {
                                SettingsSwitchWidget(
                                    title = stringResource(R.string.settings_check_beta_update),
                                    description = stringResource(R.string.settings_check_beta_update_summary),
                                    checked = uiState.checkBetaUpdate,
                                    onCheckedChange = { enabled ->
                                        settingsViewModel.handleCheckBetaUpdateChange(
                                            context,
                                            enabled
                                        )
                                    }
                                )
                            }
                        }
                }
            }

            // Interface: UI style, language, theme
            item {
                SegmentedColumn {
                    item {
                        SettingsChooseWidget(
                            icon = Icons.TwoTone.DisplaySettings,
                            title = stringResource(R.string.ui_style_title),
                            description = stringResource(R.string.ui_style_summary),
                            items = listOf(
                                stringResource(R.string.ui_style_material),
                                stringResource(R.string.ui_style_miuix),
                            ),
                            selectedIndex = UiStyle.supported.indexOf(ThemeConfig.uiStyle).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                BackgroundManager.saveUiStyle(
                                    context,
                                    UiStyle.supported.getOrElse(index) { UiStyle.DEFAULT }
                                )
                            },
                        )
                    }

                    item {
                        val languageSystemDefault = stringResource(R.string.language_system_default)
                        val currentLanguageDisplay = remember(uiState.currentAppLocale) {
                            uiState.currentAppLocale?.let { it.getDisplayName(it) } ?: languageSystemDefault
                        }
                        SettingsJumpPageWidget(
                            icon = Icons.TwoTone.Translate,
                            title = stringResource(R.string.settings_language),
                            description = currentLanguageDisplay,
                            onClick = { settingsViewModel.setLanguageDialogVisible(true) }
                        )
                    }

                        item {
                            // 更多设置
                            SettingsJumpPageWidget(
                                icon = Icons.TwoTone.Palette,
                                title = stringResource(R.string.theme_settings),
                                description = stringResource(R.string.theme_settings_summary),
                                onClick = {
                                    navigator.push(Route.ThemeSettings)
                                }
                            )
                        }
                }
                if (uiState.showLanguageDialog) {
                    LanguageSelectionDialog(
                        onLanguageSelected = {
                            settingsViewModel.refreshCurrentLocale(context)
                            restartActivity(context)
                        },
                        onDismiss = { settingsViewModel.setLanguageDialogVisible(false) }
                    )
                }
            }

            if (ksuIsValid()) {
                item {
                    SegmentedColumn {
                            item {
                                // 配置文件模板入口
                                SettingsJumpPageWidget(
                                    icon = Icons.TwoTone.Fence,
                                    title = stringResource(R.string.settings_profile_template),
                                    description = stringResource(R.string.settings_profile_template_summary),
                                    onClick = {
                                        navigator.push(Route.AppProfileTemplate)
                                    }
                                )
                            }
                    }
                }

                item {
                    val modeItems = listOf(
                        stringResource(id = R.string.settings_mode_default),
                        stringResource(id = R.string.settings_mode_disable_until_reboot),
                        stringResource(id = R.string.settings_mode_disable_always),
                    )

                    SegmentedColumn {
                            item {
                                val suSummary = when (uiState.suStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    else -> stringResource(id = R.string.settings_sucompat_summary)
                                }
                                SettingsChooseWidget(
                                    icon = Icons.TwoTone.RemoveModerator,
                                    title = stringResource(id = R.string.settings_sucompat),
                                    description = suSummary,
                                    items = modeItems,
                                    enabled = uiState.suStatus == "supported",
                                    selectedIndex = uiState.suCompatMode,
                                    onSelectedIndexChange = { index ->
                                        settingsViewModel.handleSuCompatModeChange(context, index)
                                    },
                                )
                            }
                            item {
                                val umountSummary = when (uiState.kernelUmountStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    else -> stringResource(id = R.string.settings_kernel_umount_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.RemoveCircle,
                                    title = stringResource(id = R.string.settings_kernel_umount),
                                    description = umountSummary,
                                    enabled = uiState.kernelUmountStatus == "supported",
                                    checked = uiState.isKernelUmountEnabled,
                                    onCheckedChange = settingsViewModel::handleKernelUmountChange,
                                )
                            }
                            item {
                                val selinuxHideSummary = when (uiState.selinuxHideStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    else -> stringResource(id = R.string.settings_selinux_hide_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Policy,
                                    title = stringResource(id = R.string.settings_selinux_hide),
                                    description = selinuxHideSummary,
                                    enabled = uiState.selinuxHideStatus == "supported",
                                    checked = uiState.isSelinuxHideEnabled,
                                    onCheckedChange = { checked ->
                                        settingsViewModel.handleSelinuxHideChange(context, checked)
                                    },
                                )
                            }
                            item {
                                val sulogSummary = when (uiState.sulogStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    else -> stringResource(id = R.string.settings_sulog_summary)
                                }
                                SettingsSwitchWidget(
                                    icon = Icons.AutoMirrored.TwoTone.Article,
                                    title = stringResource(id = R.string.settings_sulog),
                                    description = sulogSummary,
                                    enabled = uiState.sulogStatus == "supported",
                                    checked = uiState.isSuLogEnabled,
                                    onCheckedChange = settingsViewModel::handleSuLogChange,
                                )
                            }
                            item(
                                visible = Build.VERSION.SDK_INT > Build.VERSION_CODES.Q
                            ) {
                                val adbRootSummary = when (uiState.adbRootStatus) {
                                    "unsupported" -> stringResource(id = R.string.feature_status_unsupported_summary)
                                    "managed" -> stringResource(id = R.string.feature_status_managed_summary)
                                    else -> stringResource(id = R.string.settings_adb_root_summary)
                                }

                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Adb,
                                    title = stringResource(id = R.string.settings_adb_root),
                                    description = adbRootSummary,
                                    checked = uiState.isAdbRootEnabled,
                                    enabled = uiState.adbRootStatus == "supported",
                                    onCheckedChange = settingsViewModel::handleAdbRootChange,
                                )
                            }
                            item {
                                // Jailbreak (late-load) mode forces soft reboot on, since a full
                                // reboot there would lose the jailbreak session and root access
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.RestartAlt,
                                    title = stringResource(id = R.string.settings_soft_reboot),
                                    description = stringResource(id = R.string.settings_soft_reboot_summary),
                                    enabled = !Natives.isLateLoadMode,
                                    checked = Natives.isLateLoadMode || uiState.useSoftReboot,
                                    onCheckedChange = { value ->
                                        settingsViewModel.handleUseSoftRebootChange(context, value)
                                    }
                                )
                            }
                    }
                }

                item {
                    SegmentedColumn {
                            item {
                                // 卸载模块开关
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.FolderDelete,
                                    title = stringResource(id = R.string.settings_umount_modules_default),
                                    description = stringResource(id = R.string.settings_umount_modules_default_summary),
                                    checked = uiState.defaultUmountModules,
                                    onCheckedChange = settingsViewModel::handleDefaultUmountModulesChange,
                                )
                            }
                            item(
                                visible = Natives.isLateLoadMode
                            ) {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.ElectricalServices,
                                    title = stringResource(id = R.string.settings_auto_jailbreak),
                                    description = stringResource(id = R.string.settings_auto_jailbreak_summary),
                                    checked = uiState.autoJailbreakEnabled,
                                    onCheckedChange = { value ->
                                        settingsViewModel.handleAutoJailbreakChange(context, value)
                                    }
                                )
                            }
                            item {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.VisibilityOff,
                                    title = stringResource(id = R.string.settings_nadeko_hide),
                                    description = stringResource(id = R.string.settings_nadeko_hide_summary),
                                    checked = uiState.isBootHideEnabled,
                                    onCheckedChange = { checked ->
                                        settingsViewModel.handleBootHideChange(context, checked)
                                    },
                                )
                            }
                            item {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.RestartAlt,
                                    title = stringResource(id = R.string.settings_bootloop_protect),
                                    description = stringResource(id = R.string.settings_bootloop_protect_summary),
                                    checked = uiState.isBootloopProtectEnabled,
                                    onCheckedChange = { checked ->
                                        settingsViewModel.handleBootloopProtectChange(context, checked)
                                    },
                                )
                            }
                            item(
                                visible = Build.SUPPORTED_ABIS.contains("arm64-v8a")
                            ) {
                                val lkmState = susfsLkm
                                val lkmSummary = if (lkmState?.kernelProvided == true) {
                                    stringResource(id = R.string.settings_susfs_lkm_kernel_summary)
                                } else {
                                    stringResource(id = R.string.settings_susfs_lkm_summary)
                                }
                                val lkmChecked = lkmState?.autoLoad ?: false
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Security,
                                    title = stringResource(id = R.string.settings_susfs_lkm),
                                    description = lkmSummary,
                                    enabled = lkmState != null && !lkmState.kernelProvided && !susfsLkmBusy,
                                    checked = lkmChecked,
                                    onCheckedChange = { value ->
                                        susfsLkmBusy = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                runCatching { setSusfsLkmEnabled(value) }.getOrDefault(false)
                                            }
                                            susfsLkm = runCatching { getSusfsLkmState() }.getOrNull() ?: susfsLkm
                                            susfsLkmBusy = false
                                            Toast.makeText(
                                                context,
                                                when {
                                                    !ok -> R.string.settings_susfs_lkm_failed
                                                    value -> R.string.settings_susfs_lkm_on
                                                    else -> R.string.settings_susfs_lkm_off
                                                },
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                )
                            }
                            item(
                                visible = Build.SUPPORTED_ABIS.contains("arm64-v8a") &&
                                    susfsLkm?.let { !it.kernelProvided } == true
                            ) {
                                val lkmLoaded = susfsLkm?.loaded == true
                                SettingsBaseWidget(
                                    icon = Icons.TwoTone.Security,
                                    title = stringResource(id = R.string.settings_susfs_lkm_load_now),
                                    description = stringResource(
                                        id = if (lkmLoaded) R.string.settings_susfs_lkm_load_now_done
                                        else R.string.settings_susfs_lkm_load_now_summary
                                    ),
                                    enabled = !lkmLoaded && !susfsLkmBusy,
                                    onClick = {
                                        susfsLkmBusy = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                runCatching { loadSusfsLkmNow() }.getOrDefault(false)
                                            }
                                            susfsLkm = runCatching { getSusfsLkmState() }.getOrNull() ?: susfsLkm
                                            susfsLkmBusy = false
                                            Toast.makeText(
                                                context,
                                                if (ok) R.string.settings_susfs_lkm_load_now_ok
                                                else R.string.settings_susfs_lkm_failed,
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                ) {}
                            }
                    }
                }

                item {
                    SegmentedColumn {
                            item {
                                SettingsJumpPageWidget(
                                    icon = Icons.TwoTone.Security,
                                    title = stringResource(R.string.dynamic_manager_title),
                                    description = stringResource(R.string.dynamic_manager_settings_summary),
                                    onClick = {
                                        navigator.push(Route.DynamicManager)
                                    }
                                )
                            }
                            item(visible = uiState.isKernelUmountEnabled) {
                                SettingsJumpPageWidget(
                                    icon = Icons.TwoTone.FolderOff,
                                    title = stringResource(R.string.umount_path_manager),
                                    description = stringResource(R.string.umount_path_manager_summary),
                                    onClick = {
                                        navigator.push(Route.UmountManager)
                                    }
                                )
                            }
                    }
                }
            }

            if (Natives.isLkmMode) {
                item {
                    SegmentedColumn {
                        item {
                            UninstallItem {
                                loadingDialog.withLoading(it)
                            }
                        }
                    }
                }
            }

            item {
                SegmentedColumn {
                    item {
                        SettingsBaseWidget(
                            icon = Icons.TwoTone.BugReport,
                            title = stringResource(R.string.send_log),
                            onClick = {
                                showBottomsheet = true
                            }
                        ) {}
                    }

                    item {
                        SettingsJumpPageWidget(
                            icon = Icons.TwoTone.Info,
                            title = stringResource(R.string.about),
                            onClick = {
                                navigator.push(Route.About)
                            }
                        )
                    }
                }
            }

            if (showBottomsheet) {
                item {
                    val sendLog = stringResource(R.string.send_log)
                    LogBottomSheet(
                        onDismiss = { showBottomsheet = false },
                        onSaveLog = {
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
                            val current = LocalDateTime.now().format(formatter)
                            exportBugreportLauncher.launch("KernelSU_bugreport_${current}.tar.gz")
                            showBottomsheet = false
                        },
                        onShareLog = {
                            scope.launch {
                                val bugreport = loadingDialog.withLoading {
                                    withContext(Dispatchers.IO) {
                                        getBugreportFile(context)
                                    }
                                }

                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${BuildConfig.APPLICATION_ID}.fileprovider",
                                    bugreport
                                )

                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    setDataAndType(uri, "application/gzip")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }

                                context.startActivity(
                                    Intent.createChooser(
                                        shareIntent,
                                        sendLog
                                    )
                                )

                                showBottomsheet = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LogBottomSheet(
    onDismiss: () -> Unit,
    onSaveLog: () -> Unit,
    onShareLog: () -> Unit
) {
    if (ThemeConfig.uiStyle == UiStyle.MIUIX && popupGlassActive()) {
        NadekoMiuixTheme {
            GlassSheet(
                show = true,
                title = stringResource(R.string.send_log),
                onDismissRequest = onDismiss,
            ) {
                PopupTextButton(
                    text = stringResource(R.string.save_log),
                    onClick = onSaveLog,
                    modifier = Modifier.fillMaxWidth(),
                )
                PopupTextButton(
                    text = stringResource(R.string.send_log),
                    onClick = onShareLog,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    primary = true,
                )
            }
        }
        return
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SPACING_LARGE),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            LogActionButton(
                icon = Icons.TwoTone.Save,
                text = stringResource(R.string.save_log),
                onClick = onSaveLog
            )

            LogActionButton(
                icon = Icons.TwoTone.Share,
                text = stringResource(R.string.send_log),
                onClick = onShareLog
            )
        }
        Spacer(modifier = Modifier.height(SPACING_LARGE))
    }
}

@Composable
fun LogActionButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(SPACING_MEDIUM)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(SPACING_MEDIUM))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun UninstallItem(
    withLoading: suspend (suspend () -> Unit) -> Unit
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uninstallConfirmDialog = rememberConfirmDialog()
    val showTodo = {
        Toast.makeText(context, "TODO", Toast.LENGTH_SHORT).show()
    }
    val uninstallDialog = rememberUninstallDialog { uninstallType ->
        scope.launch {
            val result = uninstallConfirmDialog.awaitConfirm(
                title = context.getString(uninstallType.title),
                content = context.getString(uninstallType.message)
            )
            if (result == ConfirmResult.Confirmed) {
                withLoading {
                    when (uninstallType) {
                        UninstallType.TEMPORARY -> showTodo()
                        UninstallType.PERMANENT -> navigator.push(Route.Flash.uninstall())
                        UninstallType.RESTORE_STOCK_IMAGE -> navigator.push(Route.Flash.restore())
                        UninstallType.NONE -> Unit
                    }
                }
            }
        }
    }

    SettingsJumpPageWidget(
        icon = Icons.TwoTone.Delete,
        title = stringResource(id = R.string.settings_uninstall),
        onClick = {
            uninstallDialog.show()
        }
    )
}

enum class UninstallType(val title: Int, val message: Int, val icon: ImageVector) {
    TEMPORARY(
        R.string.settings_uninstall_temporary,
        R.string.settings_uninstall_temporary_message,
        Icons.TwoTone.Delete
    ),
    PERMANENT(
        R.string.settings_uninstall_permanent,
        R.string.settings_uninstall_permanent_message,
        Icons.TwoTone.DeleteForever
    ),
    RESTORE_STOCK_IMAGE(
        R.string.settings_restore_stock_image,
        R.string.settings_restore_stock_image_message,
        Icons.AutoMirrored.TwoTone.Undo
    ),
    NONE(0, 0, Icons.TwoTone.Delete)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberUninstallDialog(onSelected: (UninstallType) -> Unit): DialogHandle {
    return rememberCustomDialog { dismiss ->
        val options = listOf(
            UninstallType.PERMANENT,
            UninstallType.RESTORE_STOCK_IMAGE
        )
        var selectedOption by remember { mutableStateOf<UninstallType?>(null) }

        AlertDialog(
            onDismissRequest = {
                dismiss()
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_uninstall),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    options.forEach { option ->
                        val isSelected = selectedOption == option
                        val backgroundColor = if (isSelected)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            Color.Transparent
                        val contentColor = if (isSelected)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onSurface

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(backgroundColor)
                                .clickable {
                                    selectedOption = option
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(end = 16.dp)
                                    .size(24.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(option.title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (option.message != 0) {
                                    Text(
                                        text = stringResource(option.message),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected)
                                            contentColor.copy(alpha = 0.8f)
                                        else
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.TwoTone.RadioButtonChecked,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.TwoTone.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedOption?.let { onSelected(it) }
                        dismiss()
                    },
                    enabled = selectedOption != null,
                ) {
                    Text(
                        text = stringResource(android.R.string.ok)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        dismiss()
                    }
                ) {
                    Text(
                        text = stringResource(android.R.string.cancel),
                    )
                }
            },
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 4.dp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TopBar(
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    AdaptiveTopAppBar(
        modifier = Modifier.blurEffect(
        ),
        title = {
            Text(text = stringResource(R.string.settings))
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor =
                if (ThemeConfig.isEnableBlur)
                    Color.Transparent
                else
                    MaterialTheme.colorScheme.surfaceContainer.copy(CardConfig.cardAlpha * ThemeConfig.topBarAlpha),
            scrolledContainerColor =
                if (ThemeConfig.isEnableBlur)
                    Color.Transparent
                else
                    MaterialTheme.colorScheme.surfaceContainer.copy(CardConfig.cardAlpha * ThemeConfig.topBarAlpha)
        ),
        windowInsets = TopAppBarDefaults.windowInsets.add(WindowInsets(left = 12.dp, right = 12.dp)),
        scrollBehavior = scrollBehavior
    )
}

/** Draws the settings tab with the component set picked in Theme > UI style. */
@Composable
fun SettingsPage(bottomPadding: Dp) {
    if (ThemeConfig.uiStyle == UiStyle.MIUIX) {
        MiuixSettingsPage(bottomPadding)
    } else {
        MaterialSettingsPage(bottomPadding)
    }
}
