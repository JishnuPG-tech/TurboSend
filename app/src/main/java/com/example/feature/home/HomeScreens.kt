package com.example.feature.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.domain.DeviceType
import com.example.core.domain.Formatters
import com.example.core.domain.Peer
import com.example.core.ui.components.TsBadge
import com.example.core.ui.components.TsBadgeVariant
import com.example.core.ui.components.TsBottomBar
import com.example.core.ui.components.TsBottomTab
import com.example.core.ui.components.TsButton
import com.example.core.ui.components.TsButtonKind
import com.example.core.ui.components.TsHeader
import com.example.core.ui.components.TsHomeTile
import com.example.core.ui.components.TsIcon
import com.example.core.ui.components.TsIconTile
import com.example.core.ui.components.TsList
import com.example.core.ui.components.TsPill
import com.example.core.ui.components.TsPillKind
import com.example.core.ui.components.TsRow
import com.example.core.ui.components.TsScreenFrame
import com.example.core.ui.components.TsSectionHeader
import com.example.core.ui.components.TsSkeletonRow
import com.example.core.ui.theme.LocalTsColors
import com.example.core.ui.theme.LocalTsType

@Composable
fun HomeScreen(
    displayName: String,
    peers: List<Peer>,
    isWifiAvailable: Boolean,
    transferMode: com.example.core.datastore.TransferMode = com.example.core.datastore.TransferMode.HOTSPOT_5GHZ,
    timedOutEmpty: Boolean,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onRefreshWifi: () -> Unit,
    onSendClick: () -> Unit,
    onReceiveClick: () -> Unit,
    onPeerClick: (Peer) -> Unit,
    onWebShareClick: () -> Unit,
    onSelectTab: (TsBottomTab) -> Unit
) {
    val c = LocalTsColors.current
    val t = LocalTsType.current
    var showSendModeDialog by remember { mutableStateOf(false) }
    var showReceiveWifiDialog by remember { mutableStateOf(false) }
    var showWifiDirectPreflight by remember { mutableStateOf(false) }
    var showWifiDirectQr by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showQrScanner = true
    }
    val context = LocalContext.current
    val directLinkManager = remember(context) { com.example.core.network.DirectLinkManager(context) }
    val directState by directLinkManager.state.collectAsState()

    fun checkNearbyPerm(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.NEARBY_WIFI_DEVICES
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    var nearbyPermGranted by remember { mutableStateOf(checkNearbyPerm()) }
    val nearbyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        nearbyPermGranted = granted || checkNearbyPerm()
        if (nearbyPermGranted) onStartDiscovery()
    }

    DisposableEffect(Unit) {
        onRefreshWifi()
        onStartDiscovery()
        onDispose { onStopDiscovery() }
    }

    TsScreenFrame {
        // Greeting block: padding 14/18/8 (PRD 5.4)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.home_greeting, displayName),
                style = t.greeting,
                color = c.on,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.home_subtitle),
                style = t.caption,
                color = c.on2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp)
        ) {
            // Send & Receive tiles: equal height, gap 10, margins top 12 bottom 18
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 18.dp)
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TsHomeTile(
                    title = stringResource(R.string.home_send_title),
                    subtitle = stringResource(R.string.home_send_sub),
                    iconRes = R.drawable.ic_ts_send,
                    primary = true,
                    onClick = onSendClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    testTag = "home_send_tile"
                )
                TsHomeTile(
                    title = stringResource(R.string.home_receive_title),
                    subtitle = stringResource(R.string.home_receive_sub),
                    iconRes = R.drawable.ic_ts_down,
                    primary = false,
                    onClick = onReceiveClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    testTag = "home_receive_tile"
                )
            }

            val nearbyHint = when {
                !isWifiAvailable || !nearbyPermGranted -> null
                peers.isNotEmpty() -> null
                timedOutEmpty -> stringResource(R.string.hint_no_one_yet)
                else -> stringResource(R.string.hint_looking_quietly)
            }
            TsSectionHeader(
                title = stringResource(R.string.section_nearby),
                hint = nearbyHint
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
                                val intent = Intent(Settings.ACTION_WIFI_SETTINGS)
                                runCatching { context.startActivity(intent) }
                            },
                            testTag = "home_wifi_off_row",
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
                    !nearbyPermGranted -> {
                        TsRow(
                            iconRes = R.drawable.ic_ts_wifi,
                            title = stringResource(R.string.state_nearby_off_title),
                            subtitle = stringResource(R.string.state_nearby_off_sub),
                            showDivider = false,
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    nearbyLauncher.launch(Manifest.permission.NEARBY_WIFI_DEVICES)
                                }
                            },
                            testTag = "home_nearby_perm_row",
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
                    peers.isEmpty() -> {
                        TsSkeletonRow(showDivider = true)
                        TsSkeletonRow(showDivider = false)
                    }
                    else -> {
                        peers.forEachIndexed { idx, peer ->
                            TsRow(
                                iconRes = Formatters.iconResForDevice(peer.type),
                                title = peer.name,
                                subtitle = peerSubtitle(peer),
                                greenIcon = true,
                                showDivider = idx < peers.lastIndex,
                                riseIndex = idx,
                                onClick = { onPeerClick(peer) },
                                testTag = "home_peer_row_$idx",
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

            // Share with a link: extra top 6dp, single card-row with no visible border per PRD 5.4
            TsSectionHeader(
                title = stringResource(R.string.section_share_link),
                modifier = Modifier.padding(top = 6.dp)
            )
            val webShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_web_share_row")
                    .clip(webShape)
                    .background(c.s1)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onWebShareClick
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TsIconTile(iconRes = R.drawable.ic_ts_globe)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_browser_title),
                        style = t.rowTitle,
                        color = c.on,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_browser_sub),
                        style = t.rowSub,
                        color = c.on2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TsIcon(
                    resId = R.drawable.ic_ts_chev,
                    contentDescription = null,
                    size = 18.dp,
                    tint = c.on2
                )
            }

            TsSectionHeader(title = "Share with QR")
            TsList(modifier = Modifier.padding(bottom = 14.dp)) {
                TsRow(
                    iconRes = R.drawable.ic_ts_wifi,
                    title = "Scan to send or receive",
                    subtitle = "Fast 5 GHz direct connection",
                    showDivider = false,
                    onClick = { showSendModeDialog = true }
                )
            }
        }

        TsBottomBar(
            selectedTab = TsBottomTab.Home,
            onSelect = onSelectTab
        )

        if (showSendModeDialog) {
            Dialog(
                onDismissRequest = { showSendModeDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = c.s1,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Share with QR",
                            style = t.appBar,
                            color = c.on
                        )
                        TsList {
                            TsRow(
                                iconRes = R.drawable.ic_ts_send,
                                title = "Send",
                                subtitle = "Show QR code & pick files",
                                showDivider = true,
                                onClick = {
                                    showSendModeDialog = false
                                    val wm = context.applicationContext.getSystemService(android.content.Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                                    val lm = context.applicationContext.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
                                    val wifiOn = wm?.isWifiEnabled == true
                                    val locOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lm?.isLocationEnabled == true else true
                                    if (!wifiOn) {
                                        val panel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS)
                                        runCatching { context.startActivity(panel) }.onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } }
                                    } else if (!locOn) {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                                    } else {
                                        directLinkManager.start5GhzWifiDirectGroup()
                                        showWifiDirectQr = true
                                    }
                                }
                            )
                            TsRow(
                                iconRes = R.drawable.ic_ts_down,
                                title = "Receive",
                                subtitle = "Scan sender's QR code",
                                showDivider = false,
                                onClick = {
                                    showSendModeDialog = false
                                    val wm = context.applicationContext.getSystemService(android.content.Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                                    val lm = context.applicationContext.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
                                    val wifiOn = wm?.isWifiEnabled == true
                                    val locOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lm?.isLocationEnabled == true else true
                                    if (!wifiOn) {
                                        val panel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS)
                                        runCatching { context.startActivity(panel) }.onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } }
                                    } else if (!locOn) {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                                    } else {
                                        val hasCam = androidx.core.content.ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasCam) showQrScanner = true else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showReceiveWifiDialog) {
            Dialog(
                onDismissRequest = { showReceiveWifiDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = c.s1,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Enable Wi-Fi",
                            style = t.appBar,
                            color = c.on
                        )
                        Text(
                            text = "Turn on Wi-Fi and connect to the sender's 5 GHz hotspot to receive files.",
                            style = t.body,
                            color = c.on2
                        )
                        TsButton(
                            text = "Enable Wi-Fi",
                            kind = com.example.core.ui.components.TsButtonKind.Primary,
                            onClick = {
                                showReceiveWifiDialog = false
                                val panel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    Intent(Settings.Panel.ACTION_WIFI)
                                } else {
                                    Intent(Settings.ACTION_WIFI_SETTINGS)
                                }
                                val fallback = Intent(Settings.ACTION_WIFI_SETTINGS)
                                val target = if (panel.resolveActivity(context.packageManager) != null) panel else fallback
                                context.startActivity(target)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (showWifiDirectPreflight) {
            Dialog(
                onDismissRequest = { showWifiDirectPreflight = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = c.s1,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Enable Wi-Fi & Location",
                            style = t.appBar,
                            color = c.on
                        )
                        Text(
                            text = "Wi-Fi Direct requires Wi-Fi and Location to be turned on.",
                            style = t.body,
                            color = c.on2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TsButton(
                                text = "Enable Wi-Fi",
                                kind = com.example.core.ui.components.TsButtonKind.Primary,
                                onClick = {
                                    val panel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        Intent(Settings.Panel.ACTION_WIFI)
                                    } else {
                                        Intent(Settings.ACTION_WIFI_SETTINGS)
                                    }
                                    runCatching { context.startActivity(panel) }
                                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            TsButton(
                                text = "Enable Location",
                                kind = com.example.core.ui.components.TsButtonKind.Tonal,
                                onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (showQrScanner) {
            com.example.core.ui.components.QrScannerDialog(
                onDismiss = { showQrScanner = false },
                onQrScanned = { raw ->
                    showQrScanner = false
                    val ssid = Regex("S:([^;]+)").find(raw)?.groupValues?.getOrNull(1)
                    val pass = Regex("P:([^;]+)").find(raw)?.groupValues?.getOrNull(1)
                    if (!ssid.isNullOrBlank() && !pass.isNullOrBlank()) {
                        directLinkManager.connectTo5GhzGroup(ssid, pass) {
                            onReceiveClick()
                        }
                    } else {
                        onReceiveClick()
                    }
                }
            )
        }

        if (showWifiDirectQr) {
            Dialog(
                onDismissRequest = { showWifiDirectQr = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = c.s1,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "5 GHz Wi-Fi Direct",
                            style = t.appBar,
                            color = c.on
                        )
                        when (val st = directState) {
                            is com.example.core.network.DirectLinkState.Active5GhzGroup -> {
                                val ssid = st.ssid
                                val pass = st.passphrase
                                if (!ssid.isNullOrBlank() && !pass.isNullOrBlank()) {
                                    com.example.core.ui.components.TsQr(
                                        content = "WIFI:T:WPA;S:$ssid;P:$pass;;"
                                    )
                                    Text(
                                        text = "Scan on receiver to connect · $ssid",
                                        style = t.caption,
                                        color = c.on2
                                    )
                                } else {
                                    Text(
                                        text = "Starting 5 GHz Wi-Fi Direct group...",
                                        style = t.body,
                                        color = c.on2
                                    )
                                }
                            }
                            is com.example.core.network.DirectLinkState.Error -> {
                                Text(
                                    text = st.message,
                                    style = t.body,
                                    color = c.pri
                                )
                            }
                            else -> {
                                Text(
                                    text = "Starting 5 GHz Wi-Fi Direct group...",
                                    style = t.body,
                                    color = c.on2
                                )
                            }
                        }
                        TsButton(
                            text = "Select Files",
                            kind = com.example.core.ui.components.TsButtonKind.Primary,
                            onClick = {
                                showWifiDirectQr = false
                                onSendClick()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun peerSubtitle(peer: Peer): String = when {
    peer.type == DeviceType.Pc -> stringResource(R.string.peer_pc_lan)
    peer.fastLink -> stringResource(R.string.peer_android_fast)
    else -> stringResource(R.string.peer_android_lan)
}

@Composable
fun ConnectedScreen(
    peer: Peer,
    onBack: () -> Unit,
    onDisconnect: () -> Unit,
    onSelectFiles: () -> Unit
) {
    val c = LocalTsColors.current
    val t = LocalTsType.current
    var showSendModeDialog by remember { mutableStateOf(false) }
    var showReceiveWifiDialog by remember { mutableStateOf(false) }
    var showWifiDirectPreflight by remember { mutableStateOf(false) }
    var showWifiDirectQr by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showQrScanner = true
    }

    TsScreenFrame {
        TsHeader(
            title = stringResource(R.string.connected_title),
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TsBadge(
                iconRes = Formatters.iconResForDevice(peer.type),
                iconSize = 38.dp,
                variant = TsBadgeVariant.Connected
            )
            Text(
                text = peer.name,
                style = t.titleDevice,
                color = c.on,
                textAlign = TextAlign.Center
            )
            Text(
                text = peerSubtitle(peer),
                style = t.caption,
                color = c.on2,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )
            TsPill(
                text = stringResource(R.string.pill_connected),
                kind = TsPillKind.Green
            )
            Text(
                text = stringResource(R.string.connected_caption),
                style = t.caption,
                color = c.on2,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 244.dp)
                    .padding(top = 22.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TsButton(
                text = stringResource(R.string.action_disconnect),
                kind = TsButtonKind.Outline,
                onClick = onDisconnect,
                modifier = Modifier.weight(1f),
                testTag = "connected_disconnect_button"
            )
            TsButton(
                text = stringResource(R.string.action_select_files),
                kind = TsButtonKind.Primary,
                onClick = onSelectFiles,
                modifier = Modifier.weight(1f),
                testTag = "connected_select_files_button"
            )
        }
    }
}
