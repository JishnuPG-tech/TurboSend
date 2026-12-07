package com.example.feature.webshare

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.network.WebShareState
import com.example.core.ui.components.TsButton
import com.example.core.ui.components.TsButtonKind
import com.example.core.ui.components.TsCard
import com.example.core.ui.components.TsHeader
import com.example.core.ui.components.TsIconTile
import com.example.core.ui.components.TsPill
import com.example.core.ui.components.TsPillKind
import com.example.core.ui.components.TsQr
import com.example.core.ui.components.TsScreenFrame
import com.example.core.ui.theme.LocalTsColors
import com.example.core.ui.theme.LocalTsType
import com.example.core.ui.theme.MochyTokens
import com.example.core.ui.theme.glassBorderBrush
import kotlinx.coroutines.delay

@Composable
fun WebShareScreen(
    state: WebShareState,
    onStartSharing: () -> Unit,
    onApproveClient: (String) -> Unit,
    onStopSharing: () -> Unit
) {
    val c = LocalTsColors.current
    val t = LocalTsType.current
    val clipboard = LocalClipboardManager.current
    var copiedToast by remember { mutableStateOf(false) }

    LaunchedEffect(copiedToast) {
        if (copiedToast) {
            delay(2000)
            copiedToast = false
        }
    }

    DisposableEffect(Unit) {
        onStartSharing()
        onDispose { onStopSharing() }
    }

    BackHandler { onStopSharing() }

    TsScreenFrame {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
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
                TsHeader(
                    title = stringResource(R.string.web_title),
                    onBack = onStopSharing
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val caption = if (state.wifiAvailable && state.url != null) {
                        stringResource(R.string.web_caption)
                    } else {
                        stringResource(R.string.web_no_wifi)
                    }
                    Text(
                        text = caption,
                        style = t.caption,
                        color = c.on2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    if (state.wifiAvailable && !state.url.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        TsQr(content = state.url)
                        Spacer(Modifier.height(14.dp))
                        TsCard {
                            Text(
                                text = state.url,
                                style = t.url,
                                color = c.on,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        TsButton(
                            text = "Copy Link",
                            kind = TsButtonKind.Primary,
                            compact = true,
                            onClick = {
                                clipboard.setText(AnnotatedString(state.url))
                                copiedToast = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        TsPill(
                            text = pluralStringResource(
                                R.plurals.web_browsers_connected,
                                state.connectedCount,
                                state.connectedCount
                            ),
                            kind = TsPillKind.Green
                        )

                        state.pendingClients.forEach { pending ->
                            Spacer(Modifier.height(14.dp))
                            TsCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    TsIconTile(iconRes = R.drawable.ic_ts_globe)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.web_allow_browser_title),
                                            style = t.rowTitle,
                                            color = c.on
                                        )
                                        Text(
                                            text = "${pending.userAgent} · ${pending.remoteAddress}",
                                            style = t.rowSub,
                                            color = c.on2
                                        )
                                    }
                                    TsButton(
                                        text = stringResource(R.string.web_allow_browser_action),
                                        kind = TsButtonKind.Primary,
                                        compact = true,
                                        onClick = { onApproveClient(pending.id) },
                                        testTag = "web_allow_client_${pending.id}"
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp)
                ) {
                    TsButton(
                        text = stringResource(R.string.action_stop_sharing),
                        kind = TsButtonKind.Outline,
                        onClick = onStopSharing,
                        modifier = Modifier.weight(1f),
                        testTag = "web_stop_sharing_button"
                    )
                }
            }
        }

        if (copiedToast) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 12.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1E1E1E),
                    border = androidx.compose.foundation.BorderStroke(1.dp, glassBorderBrush),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = "Link copied to clipboard",
                        style = t.caption,
                        color = c.on,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
