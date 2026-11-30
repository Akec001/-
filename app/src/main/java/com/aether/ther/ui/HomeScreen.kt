package com.aether.ther.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aether.ther.ConnectionState
import com.aether.ther.Phase
import com.aether.ther.data.CountryCatalog
import com.aether.ther.data.LogEntry
import com.aether.ther.data.ProxyMode
import com.aether.ther.data.WireProtocol
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: ConnectionState,
    logs: List<LogEntry>,
    protocols: List<WireProtocol>,
    onToggle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNodes: () -> Unit,
    selectedEndpoint: String,
    onOpenLogs: () -> Unit,
    onProtocolChange: (WireProtocol) -> Unit,
    onCopyLogs: () -> Unit,
    onExportLogs: () -> Unit,
) {
    val c = LocalIos.current
    HomeBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("卡卡", style = IosType.largeTitle, color = c.label)
                    Text("移动网络智能连接", style = IosType.footnote, color = c.secondaryLabel)
                }
                val statusColor = when (state.phase) {
                    Phase.Connected -> c.green
                    Phase.Failed -> c.red
                    Phase.Connecting -> c.orange
                    Phase.Idle -> c.secondaryLabel
                }
                Row(
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(statusColor))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when (state.phase) {
                            Phase.Idle -> "未连接"
                            Phase.Connecting -> "连接中"
                            Phase.Connected -> "已连接"
                            Phase.Failed -> "连接失败"
                        },
                        style = IosType.footnote,
                        color = statusColor,
                    )
                }
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.card)
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = c.label, modifier = Modifier.size(19.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            ConnectRing(state = state, onToggle = onToggle)
            Spacer(Modifier.height(10.dp))
            ProtocolPill(current = state.protocol, protocols = protocols, onChange = onProtocolChange)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.card)
                    .clickable { onOpenNodes() }
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("节点选择", style = IosType.headline, color = c.label)
                    Text(
                        if (selectedEndpoint.isBlank()) "当前：自动优选" else "优先节点：$selectedEndpoint",
                        style = IosType.footnote,
                        color = c.secondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text("选择 ›", style = IosType.footnote, color = c.blue)
            }
            Spacer(Modifier.height(16.dp))
            StatusCard(state = state)
            Spacer(Modifier.height(12.dp))
            LogsCard(
                logs = logs,
                onOpenLogs = onOpenLogs,
                onCopy = onCopyLogs,
                onExport = onExportLogs,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 圆形连接按钮：外圈呼吸/进度，内圈是可按的实体按钮。 */
@Composable
private fun ConnectRing(state: ConnectionState, onToggle: () -> Unit) {
    val c = LocalIos.current
    val accent = when (state.phase) {
        Phase.Idle -> c.blue
        Phase.Connecting -> c.orange
        Phase.Connected -> c.green
        Phase.Failed -> c.red
    }
    val transition = rememberInfiniteTransition(label = "ring")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "rotation",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "breathe",
    )

    Box(
        Modifier
            .fillMaxWidth()
            .height(206.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(196.dp)) {
            val r = size.minDimension / 2f
            drawCircle(color = accent.copy(alpha = 0.07f), radius = r)
            drawCircle(color = accent.copy(alpha = 0.12f), radius = r * 0.88f)
            if (state.phase == Phase.Connecting) {
                rotate(rotation) {
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 100f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            if (state.isOn) {
                drawCircle(
                    color = accent.copy(alpha = 0.5f * breathe),
                    radius = r * 0.66f,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }

        Box(
            Modifier
                .size(142.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(accent, accent.copy(alpha = 0.84f))))
                .clickable { onToggle() },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    when (state.phase) {
                        Phase.Idle -> "连接"
                        Phase.Connecting -> "取消"
                        Phase.Connected -> "断开"
                        Phase.Failed -> "重试"
                    },
                    style = IosType.headline,
                    color = Color.White,
                )
                Text(
                    state.protocol.title,
                    style = IosType.footnote,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun ProtocolPill(
    current: WireProtocol,
    protocols: List<WireProtocol>,
    onChange: (WireProtocol) -> Unit,
) {
    val c = LocalIos.current
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(c.card)
                .clickable { open = true }
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(current.title, style = IosType.headline, color = c.label)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ExpandMore, contentDescription = "切换协议", tint = c.secondaryLabel, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            protocols.forEach { p ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(p.title, style = IosType.body, color = c.label)
                            Text(
                                if (p.implemented) p.detail else "${p.detail} · 未接入",
                                style = IosType.footnote,
                                color = c.secondaryLabel,
                            )
                        }
                    },
                    enabled = p.implemented,
                    onClick = {
                        open = false
                        onChange(p)
                    },
                )
            }
        }
    }
}

@Composable
private fun StatusCard(state: ConnectionState) {
    val c = LocalIos.current
    val elapsedMs by produceState(
        initialValue = 0L,
        key1 = state.phase,
        key2 = state.connectStartedElapsedMs,
        key3 = state.connectedElapsedMs,
    ) {
        val startElapsed = when (state.phase) {
            Phase.Connecting -> state.connectStartedElapsedMs
            Phase.Connected -> state.connectedElapsedMs
            Phase.Failed, Phase.Idle -> 0L
        }
        if (startElapsed > 0L) {
            while (true) {
                value = (android.os.SystemClock.elapsedRealtime() - startElapsed).coerceAtLeast(0L)
                delay(1_000)
            }
        } else {
            value = 0L
        }
    }
    val elapsedLabel = formatElapsed(elapsedMs)
    val statusLabel = when (state.phase) {
        Phase.Connecting -> "连接中 · 已耗时 $elapsedLabel"
        Phase.Connected -> "已连接 · 已持续 $elapsedLabel"
        Phase.Failed -> "连接失败"
        Phase.Idle -> "等待连接"
    }
    val statusColor = when (state.phase) {
        Phase.Connecting -> c.orange
        Phase.Connected -> c.green
        Phase.Failed -> c.red
        Phase.Idle -> c.secondaryLabel
    }
    IosCard {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("连接概览", style = IosType.headline, color = c.label)
                Spacer(Modifier.weight(1f))
                Text(
                    statusLabel,
                    style = IosType.footnote,
                    color = statusColor,
                )
            }
            if (state.phase == Phase.Connected && state.connectDurationMs >= 0L) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "本次连接耗时 · ${formatElapsed(state.connectDurationMs)}",
                    style = IosType.footnote,
                    color = c.secondaryLabel,
                )
            }
            if (state.phase == Phase.Connected && state.activeEndpoint.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "实际端点 · ${state.activeEndpoint}",
                    style = IosType.footnote,
                    color = c.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricBlock(
                    title = state.ipLabel,
                    value = state.displayIp.ifBlank { "—" },
                    modifier = Modifier.weight(1.2f),
                )
                MetricBlock(
                    title = "国家 / 地区",
                    value = CountryCatalog.shortLabel(state.shownCountry).ifBlank { "—" },
                    modifier = Modifier.weight(0.9f),
                )
                MetricBlock(
                    title = "延迟",
                    value = if (state.latencyMs >= 0) "${state.latencyMs} ms" else "—",
                    modifier = Modifier.weight(0.75f),
                )
            }
            if (state.phase == Phase.Connected) {
                Spacer(Modifier.height(10.dp))
                if (state.trafficSupported == true) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricBlock(
                            title = "实时下载",
                            value = formatTrafficRate(state.downloadBytesPerSecond),
                            modifier = Modifier.weight(1f),
                        )
                        MetricBlock(
                            title = "实时上传",
                            value = formatTrafficRate(state.uploadBytesPerSecond),
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Text(
                        when {
                            state.mode == ProxyMode.System -> "系统代理模式不统计整机流量"
                            state.trafficSupported == false -> "当前核心暂未提供可验证的流量计数"
                            else -> "正在读取核心流量计数…"
                        },
                        style = IosType.footnote,
                        color = c.secondaryLabel,
                    )
                }
            }
            if (state.message.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            (if (state.phase == Phase.Failed) c.red else c.blue).copy(alpha = 0.08f)
                        )
                        .padding(10.dp)
                ) {
                    Text(
                        state.message,
                        style = IosType.footnote,
                        color = if (state.phase == Phase.Failed) c.red else c.secondaryLabel,
                    )
                }
            }
        }
    }
}

private fun formatElapsed(durationMs: Long): String {
    val totalSeconds = durationMs.coerceAtLeast(0L) / 1_000
    return "%02d:%02d:%02d".format(
        totalSeconds / 3_600,
        (totalSeconds % 3_600) / 60,
        totalSeconds % 60,
    )
}

private fun formatTrafficRate(bytesPerSecond: Long): String {
    if (bytesPerSecond < 0L) return "采样中"
    val units = listOf("B/s", "KB/s", "MB/s", "GB/s")
    var value = bytesPerSecond.toDouble()
    var unit = 0
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return if (unit == 0) bytesPerSecond.toString() + " B/s" else "%.1f %s".format(value, units[unit])
}

@Composable
private fun MetricBlock(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalIos.current
    Column(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(c.fill.copy(alpha = 0.72f))
            .padding(horizontal = 10.dp, vertical = 11.dp)
    ) {
        Text(
            title,
            style = IosType.footnote,
            color = c.secondaryLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            value,
            style = IosType.headline,
            color = c.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LogsCard(
    logs: List<LogEntry>,
    onOpenLogs: () -> Unit,
    onCopy: () -> Unit,
    onExport: () -> Unit,
) {
    val c = LocalIos.current
    IosCard {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = c.secondaryLabel, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("日志", style = IosType.headline, color = c.label, modifier = Modifier.weight(1f))
            IconAction(Icons.Rounded.ContentCopy, "复制") { onCopy() }
            IconAction(Icons.Rounded.FileDownload, "导出") { onExport() }
        }
        IosSeparator()
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clickable { onOpenLogs() }
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (logs.isEmpty()) {
                Text("还没有日志", style = IosType.footnote, color = c.tertiaryLabel)
            } else {
                Text(
                    logs.takeLast(8).joinToString("\n") { it.line() },
                    style = IosType.mono,
                    color = c.secondaryLabel,
                    maxLines = 8,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                "查看全部 ›",
                style = IosType.footnote,
                color = c.blue,
                modifier = Modifier.clickable { onOpenLogs() },
            )
        }
    }
}

@Composable
private fun IconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = LocalIos.current.blue, modifier = Modifier.size(17.dp))
    }
}
