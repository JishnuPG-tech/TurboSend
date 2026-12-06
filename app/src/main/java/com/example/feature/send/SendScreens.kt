package com.example.feature.send

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.PickTab
import com.example.PickUiState
import com.example.R
import com.example.core.data.PeerOfferStatus
import com.example.core.datastore.TransferMode
import com.example.core.domain.Formatters
import com.example.core.domain.Peer
import com.example.core.ui.components.QrCodeView
import com.example.core.ui.components.SystemRequirementCard
import com.example.core.ui.components.TsButton
import com.example.core.ui.components.TsButtonKind
import com.example.core.ui.components.TsCard
import com.example.core.ui.components.TsIconTile
import com.example.core.ui.components.TsBasket
import com.example.core.ui.components.TsCard
import com.example.core.ui.components.TsChips
import com.example.core.ui.components.TsHeader
import com.example.core.ui.components.TsIcon
import com.example.core.ui.components.TsIconTile
import com.example.core.ui.components.TsList
import com.example.core.ui.components.TsPickCell
import com.example.core.ui.components.TsRow
import com.example.core.ui.components.TsScreenFrame
import com.example.core.ui.components.TsSectionHeader
import com.example.core.ui.components.TsSkeletonRow
import com.example.core.ui.theme.LocalTsColors
import com.example.core.ui.theme.LocalTsType
import com.example.feature.home.peerSubtitle

@Composable
fun PickScreen(
    state: PickUiState,
    targetPeer: Peer?,
    onSelectTab: (PickTab) -> Unit,
    onToggleItem: (String) -> Unit,
    onAddSystemFiles: (List<Uri>) -> Unit,
    onAddSystemMedia: (List<Uri>) -> Unit,
    onAddFolder: (Uri) -> Unit,
    onBack: () -> Unit,
    onAction: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    val filesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onAddSystemFiles(uris)
    }

    val mediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) onAddSystemMedia(uris)
    }

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onAddFolder(uri)
    }

    val title = if (targetPeer != null) {
        stringResource(R.string.pick_title_for_device, targetPeer.name)
    } else {
        stringResource(R.string.pick_title_default)
    }
    val actionLabel = when {
        state.forWebShare -> stringResource(R.string.action_share)
        targetPeer != null -> stringResource(R.string.action_send_to, targetPeer.firstWord)
        else -> stringResource(R.string.action_send)
    }
    val tabLabels = listOf(
        stringResource(R.string.pick_tab_files),
        stringResource(R.string.pick_tab_media),
        stringResource(R.string.pick_tab_apps),
        stringResource(R.string.pick_tab_folders)
    )

    TsScreenFrame {
        TsHeader(title = title, onBack = onBack)
        TsChips(
            items = tabLabels,
            selectedIndex = state.activeTab.ordinal,
            onSelect = { idx -> onSelectTab(PickTab.entries[idx]) },
            modifier = Modifier.padding(horizontal = 18.dp),
            tagPrefix = "pick_tab"
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.currentTabItems, key = { "${state.activeTab.name}:${it.uri}" }) { item ->
                val isSelected = item.uri in state.selectedUris
                TsPickCell(
                    name = item.name,
                    sizeLabel = Formatters.formatBytes(item.bytes),
                    iconRes = Formatters.iconResForKind(item.kind),
                    selected = isSelected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleItem(item.uri)
                    },
                    testTag = "pick_cell_${item.name}"
                )
            }

            when (state.activeTab) {
                PickTab.Files -> {
                    item(key = "add_files_cell") {
                        TsPickCell(
                            name = stringResource(R.string.pick_add_files),
                            sizeLabel = stringResource(R.string.pick_add_files_sub),
                            iconRes = R.drawable.ic_ts_file,
                            selected = false,
                            onClick = { filesLauncher.launch(arrayOf("*/*")) },
                            testTag = "pick_add_files_cell"
                        )
                    }
                    item(key = "add_folder_from_files_cell") {
                        TsPickCell(
                            name = stringResource(R.string.pick_add_folder),
                            sizeLabel = stringResource(R.string.pick_add_folder_sub),
                            iconRes = R.drawable.ic_ts_folder,
                            selected = false,
                            onClick = { folderLauncher.launch(null) },
                            testTag = "pick_add_folder_cell"
                        )
                    }
                }
                PickTab.Media -> {
                    item(key = "add_media_cell") {
                        TsPickCell(
                            name = stringResource(R.string.pick_add_media),
                            sizeLabel = stringResource(R.string.pick_add_media_sub),
                            iconRes = R.drawable.ic_ts_img,
                            selected = false,
                            onClick = {
                                mediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            testTag = "pick_add_media_cell"
                        )
                    }
                }
                PickTab.Folders -> {
                    item(key = "add_folder_cell") {
                        TsPickCell(
                            name = stringResource(R.string.pick_add_folder),
                            sizeLabel = stringResource(R.string.pick_add_folder_sub),
                            iconRes = R.drawable.ic_ts_folder,
                            selected = false,
                            onClick = { folderLauncher.launch(null) },
                            testTag = "pick_add_folder_tab_cell"
                        )
                    }
                }
                PickTab.Apps -> Unit
            }
        }

        TsBasket(
            selectedCount = state.selectedUris.size,
            actionLabel = actionLabel,
            onAction = onAction,
            modifier = Modifier.navigationBarsPadding()
        )
    }
}

@Composable
fun ScanScreen(
    selectedCount: Int,
    peers: List<Peer>,
    isWifiAvailable: Boolean,
    timedOutEmpty: Boolean,
    offerStatuses: Map<String, PeerOfferStatus>,
    transferMode: TransferMode = TransferMode.HOTSPOT_5GHZ,
    isWifiOn: Boolean = true,
    isLocationOn: Boolean = true,
    isHotspotOn: Boolean = true,
    qrPayload: String? = null,
    onRefreshConnectivity: () -> Unit = {},
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onPeerSelected: (Peer) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalTsColors.current
    val t = LocalTsType.current
    val context = LocalContext.current

    DisposableEffect(Unit) {
        onRefreshConnectivity()
        onStartDiscovery()
        onDispose { onStopDiscovery() }
    }

    TsScreenFrame {
        TsHeader(
            title = stringResource(R.string.scan_title),
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp)
        ) {
            TsCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TsIconTile(iconRes = R.drawable.ic_ts_file)
                    Column(modifier = Modifier.weight(1f)) {
                        val safeCount = selectedCount.coerceAtLeast(1)
                        Text(
                            text = pluralStringResource(R.plurals.scan_files_ready, safeCount, safeCount),
                            style = t.cardTitleStrong,
                            color = c.on
                        )
                        Text(
                            text = stringResource(R.string.scan_choose_who),
                            style = t.caption,
                            color = c.on2
                        )
                    }
                }
            }

            if (transferMode == TransferMode.HOTSPOT_5GHZ) {
                if (!isHotspotOn) {
                    SystemRequirementCard(
                        title = "Hotspot Disabled",
                        description = "Hotspot mode requires Hotspot enabled. Please turn on Hotspot and set band to 5GHz.",
                        actionLabel = "Open Hotspot Settings",
                        onAction = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
                        },
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                val hint = when {
                    !isWifiAvailable -> null
                    peers.isNotEmpty() -> stringResource(R.string.hint_tap_one_to_send)
                    timedOutEmpty -> stringResource(R.string.hint_no_one_yet)
                    else -> stringResource(R.string.hint_looking_quietly)
                }
                TsSectionHeader(
                    title = stringResource(R.string.section_nearby_devices),
                    hint = hint
                )

                TsList {
                    when {
                        !isWifiAvailable -> {
                            TsRow(
                                iconRes = R.drawable.ic_ts_wifi,
                                title = stringResource(R.string.state_wifi_off_title),
                                subtitle = stringResource(R.string.state_wifi_off_sub),
                                showDivider = false,
                                onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                                },
                                trailing = {
                                    TsIcon(R.drawable.ic_ts_chev, null, size = 18.dp, tint = c.on2)
                                }
                            )
                        }
                        peers.isEmpty() -> {
                            TsSkeletonRow(showDivider = true)
                            TsSkeletonRow(showDivider = true)
                            TsSkeletonRow(showDivider = false)
                        }
                        else -> {
                            peers.forEachIndexed { idx, peer ->
                                val status = offerStatuses[peer.id]
                                val sub = when (status) {
                                    PeerOfferStatus.Waiting -> stringResource(R.string.scan_waiting_accept)
                                    PeerOfferStatus.Declined -> stringResource(R.string.scan_declined)
                                    null -> peerSubtitle(peer)
                                }
                                TsRow(
                                    iconRes = Formatters.iconResForDevice(peer.type),
                                    title = peer.name,
                                    subtitle = sub,
                                    greenIcon = true,
                                    showDivider = idx < peers.lastIndex,
                                    riseIndex = idx,
                                    onClick = { onPeerSelected(peer) },
                                    testTag = "scan_peer_row_$idx",
                                    trailing = {
                                        TsIcon(
                                            resId = R.drawable.ic_ts_chev,
                                            contentDescription = null,
                                            size = 18.dp,
                                            tint = c.on2
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                if (!isWifiOn || !isLocationOn) {
                    val title = if (!isWifiOn) "Wi-Fi Disabled" else "Location Disabled"
                    val desc = if (!isWifiOn) "Wi-Fi Direct requires Wi-Fi enabled." else "Wi-Fi Direct requires Location services enabled."
                    val action = if (!isWifiOn) Settings.ACTION_WIFI_SETTINGS else Settings.ACTION_LOCATION_SOURCE_SETTINGS
                    SystemRequirementCard(
                        title = title,
                        description = desc,
                        actionLabel = "Turn On",
                        onAction = {
                            runCatching { context.startActivity(Intent(action)) }
                        },
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                val payload = qrPayload
                if (!payload.isNullOrBlank()) {
                    TsCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Scan to connect",
                                style = t.cardTitleStrong,
                                color = c.on
                            )
                            Text(
                                text = "Open TurboSend on receiving phone and scan this code to join direct connection.",
                                style = t.caption,
                                color = c.on2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            QrCodeView(
                                content = payload,
                                size = 210.dp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(c.sec)
                                )
                                Text(
                                    text = "Waiting for receiver to connect...",
                                    style = t.caption,
                                    color = c.on
                                )
                            }
                        }
                    }

                    TsCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TsIconTile(iconRes = R.drawable.ic_ts_lock)
                            Text(
                                text = "Connection details are shown only for this session. Keep this screen open until receiver connects.",
                                style = t.caption,
                                color = c.on2,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    TsCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = c.pri,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Creating 5GHz Wi-Fi Direct Connection...",
                                style = t.cardTitleStrong,
                                color = c.on,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Initializing secure high-speed P2P link. The connection QR code will appear automatically.",
                                style = t.caption,
                                color = c.on2,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            TsButton(
                                text = "Retry Connection",
                                kind = TsButtonKind.Outline,
                                compact = true,
                                onClick = {
                                    onRefreshConnectivity()
                                    onStartDiscovery()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
