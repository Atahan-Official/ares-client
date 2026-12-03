package com.ares.client.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ares.client.auth.MinecraftAccount
import com.ares.client.download.DownloadTaskState
import com.ares.client.performance.DeviceMemorySnapshot
import com.ares.client.ui.theme.AresColors

@Composable
fun AresHomeScreen(
    selectedVersion: String,
    selectedLoader: String,
    account: MinecraftAccount?,
    memory: DeviceMemorySnapshot,
    allocatedRamMb: Int,
    activeDownloads: List<DownloadTaskState>,
    onPlayClick: () -> Unit,
    onSelectVersionClick: () -> Unit,
    onAuthClick: () -> Unit,
    onModsClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onPerformanceClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AresColors.BackgroundMain)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Bar: Logo + Account + Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AresColors.BackgroundCard)
                        .border(1.5.dp, AresColors.NeonGreen, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("A", color = AresColors.NeonGreen, fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
                Column {
                    Text("ARES CLIENT", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Minecraft: Java Edition", color = AresColors.TextMuted, fontSize = 11.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAuthClick,
                    colors = ButtonDefaults.buttonColors(containerColor = AresColors.BackgroundCard),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = account?.username ?: "Sign In (Microsoft)",
                        color = if (account != null) AresColors.NeonGreen else Color.White,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }
            }
        }

        // Center Telemetry & Version Cards
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                onClick = onSelectVersionClick,
                colors = CardDefaults.cardColors(containerColor = AresColors.BackgroundCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SELECTED VERSION", color = AresColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("$selectedVersion • $selectedLoader", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("CHANGE", color = AresColors.NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    title = "RAM ALLOCATION",
                    value = "$allocatedRamMb MB",
                    subtitle = "${memory.availableRamMb} MB free / ${memory.totalRamMb} MB",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "ACCOUNT STATUS",
                    value = if (account?.ownsMinecraft == true) "Licensed" else "Not Signed In",
                    subtitle = if (account != null) "Xbox Live Verified" else "Microsoft OAuth2",
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeDownloads.isNotEmpty()) {
                val top = activeDownloads.first()
                val progress by animateFloatAsState(targetValue = top.progress, label = "dl_progress")
                Card(
                    colors = CardDefaults.cardColors(containerColor = AresColors.BackgroundCard),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Downloading: ${top.label}", color = Color.White, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = AresColors.NeonGreen,
                            trackColor = Color(0xFF1F2A22),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Bottom Action Bar + PLAY Button
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickNavButton("Mods", Icons.Default.Extension, onModsClick, Modifier.weight(1f))
                QuickNavButton("Downloads", Icons.Default.Download, onDownloadsClick, Modifier.weight(1f))
                QuickNavButton("Performance", Icons.Default.Speed, onPerformanceClick, Modifier.weight(1f))
            }

            Button(
                onClick = onPlayClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AresColors.NeonGreen,
                    contentColor = Color(0xFF041008)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(58.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                Spacer(Modifier.size(8.dp))
                Text("PLAY MINECRAFT", fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AresColors.BackgroundCard),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = AresColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(value, color = AresColors.NeonGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = AresColors.TextMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun QuickNavButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = AresColors.BackgroundCard),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(46.dp)
    ) {
        Icon(icon, contentDescription = label, tint = AresColors.NeonGreen, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
