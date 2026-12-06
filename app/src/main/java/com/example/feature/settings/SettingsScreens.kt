package com.example.feature.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.example.core.datastore.TransferMode
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.datastore.UserSettings
import com.example.core.ui.components.TsBottomBar
import com.example.core.ui.components.TsBottomTab
import com.example.core.ui.components.TsCard
import com.example.core.ui.components.TsHeader
import com.example.core.ui.components.TsList
import com.example.core.ui.components.TsRow
import com.example.core.ui.components.TsScreenFrame
import com.example.core.ui.components.TsSectionHeader
import com.example.core.ui.components.TsSegmented
import com.example.core.ui.components.TsSwitch
import com.example.core.ui.components.TsTextField
import com.example.core.ui.theme.LocalTsColors
import com.example.core.ui.theme.LocalTsType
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

    BackHandler { onSystemBack() }

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onSaveFolderSelected(uri)
    }

    val themeLabels = listOf(
        stringResource(R.string.theme_system),
        stringResource(R.string.theme_light),
        stringResource(R.string.theme_dark),
        stringResource(R.string.theme_oled)
    )

    TsScreenFrame {
        TsHeader(title = stringResource(R.string.settings_title))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp)
        ) {
            TsSectionHeader(title = stringResource(R.string.section_your_name))
            TsTextField(
                value = settings.customName,
                onValueChange = onNameChange,
                placeholder = settings.deviceModel,
                contentDescription = stringResource(R.string.name_input_cd),
                small = true,
                maxLength = 24,
                testTag = "settings_name_input",
                modifier = Modifier.padding(bottom = 14.dp)
            )

            TsSectionHeader(title = stringResource(R.string.section_appearance))
            TsSegmented(
                items = themeLabels,
                selectedIndex = settings.themeMode.ordinal,
                onSelect = { idx -> onThemeModeChange(ThemeMode.entries[idx]) },
                modifier = Modifier.padding(bottom = 14.dp),
                tagPrefix = "settings_theme"
            )

            TsSectionHeader(title = stringResource(R.string.section_transfers))
            val isP2pSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            val modeLabels = listOf("Hotspot 5GHz", if (isP2pSupported) "Wi-Fi Direct 5GHz" else "Wi-Fi Direct (N/A)")
            TsSegmented(
                items = modeLabels,
                selectedIndex = if (settings.transferMode == TransferMode.HOTSPOT_5GHZ || !isP2pSupported) 0 else 1,
                onSelect = { idx ->
                    if (idx == 1 && !isP2pSupported) return@TsSegmented
                    val mode = if (idx == 0) TransferMode.HOTSPOT_5GHZ else TransferMode.WIFI_DIRECT_5GHZ
                    onTransferModeChange(mode)
                },
                modifier = Modifier.padding(bottom = 6.dp),
                tagPrefix = "settings_transfer_mode"
            )
            Text(
                text = when {
                    !isP2pSupported -> "Wi-Fi Direct requires Android 10+. Hotspot mode is active."
                    settings.transferMode == TransferMode.HOTSPOT_5GHZ -> "Hotspot 5GHz: No QR code scanner needed. Prompts to turn on hotspot if disabled."
                    else -> "Wi-Fi Direct 5GHz: Displays QR Code on Send and launches Camera Scanner on Receive. Prompts to enable Wi-Fi & Location."
                },
                style = t.caption,
                color = c.on2,
                modifier = Modifier.padding(bottom = 14.dp)
            )
            TsList {
                TsRow(
                    iconRes = R.drawable.ic_ts_wifi,
                    title = stringResource(R.string.settings_fast_link_title),
                    subtitle = stringResource(R.string.settings_fast_link_sub),
                    showDivider = true,
                    trailing = {
                        TsSwitch(
                            checked = settings.fastLink,
                            onCheckedChange = onFastLinkChange,
                            contentDescription = stringResource(R.string.settings_fast_link_title),
                            testTag = "settings_fast_link_switch"
                        )
                    }
                )
                TsRow(
                    iconRes = R.drawable.ic_ts_down,
                    title = stringResource(R.string.settings_ask_title),
                    subtitle = stringResource(R.string.settings_ask_sub),
                    showDivider = true,
                    trailing = {
                        TsSwitch(
                            checked = settings.askBeforeAccept,
                            onCheckedChange = onAskBeforeAcceptChange,
                            contentDescription = stringResource(R.string.settings_ask_title),
                            testTag = "settings_ask_switch"
                        )
                    }
                )
                TsRow(
                    iconRes = R.drawable.ic_ts_folder,
                    title = stringResource(R.string.settings_save_folder_title),
                    subtitle = settings.saveFolderLabel,
                    showDivider = false,
                    onClick = { folderLauncher.launch(null) },
                    testTag = "settings_save_folder_row",
                    trailing = {
                        Text(
                            text = stringResource(R.string.action_change),
                            style = t.caption,
                            color = c.on2
                        )
                    }
                )
            }

            TsSectionHeader(title = stringResource(R.string.section_about))
            TsList {
                TsRow(
                    iconRes = R.drawable.ic_ts_check,
                    title = stringResource(R.string.settings_no_ads_title),
                    subtitle = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    showDivider = true
                )
                TsRow(
                    iconRes = R.drawable.ic_ts_link,
                    title = stringResource(R.string.settings_licenses),
                    showDivider = false,
                    onClick = onOpenLicenses,
                    testTag = "settings_licenses_row"
                )
            }
        }

        TsBottomBar(
            selectedTab = TsBottomTab.Settings,
            onSelect = onSelectTab
        )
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
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp)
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
