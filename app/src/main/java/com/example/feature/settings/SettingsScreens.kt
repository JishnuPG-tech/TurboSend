package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.datastore.TransferMode
import com.example.core.datastore.UserSettings
import com.example.core.ui.components.TsBottomBar
import com.example.core.ui.components.TsBottomTab
import com.example.core.ui.components.TsButton
import com.example.core.ui.components.TsButtonKind
import com.example.core.ui.components.TsCard
import com.example.core.ui.components.TsHeader
import com.example.core.ui.components.TsIcon
import com.example.core.ui.components.TsList
import com.example.core.ui.components.TsLogo
import com.example.core.ui.components.TsRow
import com.example.core.ui.components.TsScreenFrame
import com.example.core.ui.components.TsSectionHeader
import com.example.core.ui.components.TsTextField
import com.example.core.ui.theme.LocalTsColors
import com.example.core.ui.theme.LocalTsType
import com.example.core.ui.theme.MochyTokens
import com.example.core.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    onNameChange: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onTransferModeChange: (TransferMode) -> Unit,
    onFastLinkChange: (Boolean) -> Unit,
    onAskBeforeAcceptChange: (Boolean) -> Unit,
    onSaveFolderSelected: (Uri) -> Unit,
    onOpenLicenses: () -> Unit,
    onSelectTab: (TsBottomTab) -> Unit,
    onSystemBack: () -> Unit
) {
    val c = LocalTsColors.current
    val t = LocalTsType.current
    val ctx = LocalContext.current
    var activeSheet by remember { mutableStateOf<String?>(null) }

    BackHandler { onSystemBack() }

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onSaveFolderSelected(uri)
    }

    TsScreenFrame {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MochyTokens.AccentCoral.copy(alpha = 0.16f),
                                MochyTokens.AccentCoral.copy(alpha = 0.04f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                TsHeader(title = stringResource(R.string.settings_title))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp)
                ) {
                    TsSectionHeader(title = "PROFILE")
                    TsList(modifier = Modifier.padding(bottom = 14.dp)) {
                        TsRow(
                            iconRes = R.drawable.ic_ts_user,
                            title = "Username",
                            showDivider = false,
                            onClick = { activeSheet = "username" },
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = settings.displayName, style = t.caption, color = c.on2)
                                    TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                                }
                            }
                        )
                    }

                    TsSectionHeader(title = "PREFERENCES")
                    TsList(modifier = Modifier.padding(bottom = 14.dp)) {
                        TsRow(
                            iconRes = R.drawable.ic_ts_wifi,
                            title = "Transfer Mode",
                            showDivider = true,
                            onClick = {
                                val next = if (settings.transferMode == TransferMode.WIFI_DIRECT_5GHZ) {
                                    TransferMode.HOTSPOT_5GHZ
                                } else {
                                    TransferMode.WIFI_DIRECT_5GHZ
                                }
                                onTransferModeChange(next)
                            },
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (settings.transferMode == TransferMode.WIFI_DIRECT_5GHZ) {
                                            "Wi-Fi Direct 5G"
                                        } else {
                                            "Hotspot 5GHz"
                                        },
                                        style = t.caption,
                                        color = c.on2
                                    )
                                    TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                                }
                            }
                        )
                        TsRow(
                            iconRes = R.drawable.ic_ts_theme,
                            title = "Theme",
                            showDivider = true,
                            onClick = { activeSheet = "theme" },
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = settings.themeMode.name, style = t.caption, color = c.on2)
                                    TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                                }
                            }
                        )
                        TsRow(
                            iconRes = R.drawable.ic_ts_folder,
                            title = "Save Folder",
                            showDivider = false,
                            onClick = { folderLauncher.launch(null) },
                            testTag = "settings_save_folder_row",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = settings.saveFolderLabel, style = t.caption, color = c.on2)
                                    TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                                }
                            }
                        )
                    }

                    TsSectionHeader(title = "ABOUT")
                    TsList {
                        TsRow(
                            iconRes = R.drawable.ic_ts_app,
                            title = "About app",
                            showDivider = true,
                            onClick = { activeSheet = "about" },
                            trailing = {
                                TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                            }
                        )
                        TsRow(
                            iconRes = R.drawable.ic_ts_lock,
                            title = "Privacy Policy",
                            showDivider = true,
                            onClick = { activeSheet = "privacy" },
                            trailing = {
                                TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                            }
                        )
                        TsRow(
                            iconRes = R.drawable.ic_ts_check,
                            title = "App Version",
                            showDivider = false,
                            onClick = { activeSheet = "version" },
                            trailing = {
                                Text(text = "v${BuildConfig.VERSION_NAME}", style = t.caption, color = c.on2)
                            }
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    // Premium Developer Attribution Footer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Designed & Created by Jishnu P G",
                            style = t.caption,
                            color = c.on2.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "@JishnuPG-tech",
                            style = t.rowSub,
                            color = MochyTokens.AccentCoral.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                TsBottomBar(
                    selectedTab = TsBottomTab.Settings,
                    onSelect = onSelectTab
                )
            }
        }

        if (activeSheet != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { activeSheet = null },
                sheetState = sheetState,
                containerColor = c.s1
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (activeSheet) {
                        "username" -> {
                            var draftName by remember(settings.customName) { mutableStateOf(settings.customName) }
                            Text(text = "Edit Username", style = t.appBar, color = c.on)
                            TsTextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                placeholder = settings.deviceModel,
                                contentDescription = "Device Name",
                                small = true,
                                maxLength = 24
                            )
                            TsButton(
                                text = "Save",
                                kind = TsButtonKind.Primary,
                                onClick = {
                                    onNameChange(draftName)
                                    activeSheet = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        "theme" -> {
                            Text(text = "Theme", style = t.appBar, color = c.on)
                            TsList {
                                ThemeMode.entries.forEachIndexed { idx, mode ->
                                    TsRow(
                                        iconRes = R.drawable.ic_ts_theme,
                                        title = mode.name,
                                        showDivider = idx < ThemeMode.entries.lastIndex,
                                        onClick = {
                                            onThemeModeChange(mode)
                                            activeSheet = null
                                        },
                                        trailing = if (settings.themeMode == mode) {
                                            { TsIcon(resId = R.drawable.ic_ts_check, contentDescription = null, size = 18.dp, tint = c.pri) }
                                        } else null
                                    )
                                }
                            }
                        }

                        "about" -> {
                            TsLogo(size = 64.dp)
                            Text(text = "About TurboSend", style = t.headline, color = c.on)
                            Text(text = "v${BuildConfig.VERSION_NAME} • Build 1", style = t.caption, color = c.on2)

                            TsCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "• Offline First: Direct local Wi-Fi & 5GHz Wi-Fi Direct file transfers with zero internet required.",
                                        style = t.body,
                                        color = c.on
                                    )
                                    Text(
                                        text = "• Mochy Dark Glass UI: Premium AMOLED dark glass design system with fluid spring physics.",
                                        style = t.body,
                                        color = c.on
                                    )
                                    Text(
                                        text = "• High Performance: Powered by Rust QUIC & BLAKE3 checksum validation for max speeds.",
                                        style = t.body,
                                        color = c.on
                                    )
                                    Text(
                                        text = "• Private & Secure: Zero accounts, zero cloud servers, zero trackers, and end-to-end certificate pinning.",
                                        style = t.body,
                                        color = c.on
                                    )
                                }
                            }

                            TsSectionHeader(title = "DEVELOPER & REPOSITORY")
                            TsList {
                                TsRow(
                                    iconRes = R.drawable.ic_ts_user,
                                    title = "Jishnu P G",
                                    subtitle = "@JishnuPG-tech • Developer",
                                    showDivider = true,
                                    onClick = {
                                        runCatching {
                                            ctx.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/JishnuPG-tech"))
                                            )
                                        }
                                    },
                                    trailing = {
                                        TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                                    }
                                )
                                TsRow(
                                    iconRes = R.drawable.ic_ts_globe,
                                    title = "GitHub Profile",
                                    subtitle = "https://github.com/JishnuPG-tech",
                                    showDivider = true,
                                    onClick = {
                                        runCatching {
                                            ctx.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/JishnuPG-tech"))
                                            )
                                        }
                                    },
                                    trailing = {
                                        TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                                    }
                                )
                                TsRow(
                                    iconRes = R.drawable.ic_ts_link,
                                    title = "GitHub Repository",
                                    subtitle = "https://github.com/JishnuPG-tech/TurboSend.git",
                                    showDivider = false,
                                    onClick = {
                                        runCatching {
                                            ctx.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/JishnuPG-tech/TurboSend.git"))
                                            )
                                        }
                                    },
                                    trailing = {
                                        TsIcon(resId = R.drawable.ic_ts_chev, contentDescription = null, size = 16.dp, tint = c.on2)
                                    }
                                )
                            }

                            TsButton(
                                text = "Done",
                                kind = TsButtonKind.Tonal,
                                onClick = { activeSheet = null },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        "privacy" -> {
                            Text(text = "Privacy Policy", style = t.appBar, color = c.on)
                            Text(
                                text = "TurboSend transfers files strictly over your local Wi-Fi network. No accounts, no cloud servers, no analytics, and no trackers.",
                                style = t.body,
                                color = c.on2
                            )
                            TsButton(
                                text = "Close",
                                kind = TsButtonKind.Primary,
                                onClick = { activeSheet = null },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        "version" -> {
                            Text(text = "TurboSend", style = t.appBar, color = c.on)
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}\nRust QUIC + BLAKE3 local transfer engine.",
                                style = t.body,
                                color = c.on2
                            )
                            TsButton(
                                text = "OK",
                                kind = TsButtonKind.Primary,
                                onClick = { activeSheet = null },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LicensesScreen(
    onBack: () -> Unit
) {
    val licenses = listOf(
        "Space Grotesk" to "SIL Open Font License 1.1",
        "Inter" to "SIL Open Font License 1.1",
        "AndroidX & Jetpack Compose" to "Apache License 2.0",
        "AndroidX Room & DataStore" to "Apache License 2.0",
        "Kotlin & Kotlinx Coroutines" to "Apache License 2.0",
        "OkHttp" to "Apache License 2.0",
        "ZXing Core" to "Apache License 2.0"
    )

    TsScreenFrame {
        TsHeader(
            title = stringResource(R.string.settings_licenses),
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp)
        ) {
            TsList {
                licenses.forEachIndexed { idx, (name, license) ->
                    TsRow(
                        iconRes = R.drawable.ic_ts_link,
                        title = name,
                        subtitle = license,
                        showDivider = idx < licenses.lastIndex
                    )
                }
            }
        }
    }
}
