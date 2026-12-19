package com.voltage.vlauncher.settings.update

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class UpdateState {
    IDLE,
    CHECKING,
    UP_TO_DATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VLauncherUpdateScreen(
    launcherVersion: String = "1.0.0",
    vmodEngineVersion: String = "1.0",
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val specs = remember(context) { DeviceSpecsProvider.collect(context) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var updateState by remember { mutableStateOf(UpdateState.IDLE) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Обновление") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            VoltHeroBanner(
                version = launcherVersion,
                updateState = updateState,
                onCheckUpdates = {
                    if (updateState != UpdateState.CHECKING) {
                        updateState = UpdateState.CHECKING
                        scope.launch {
                            delay(1200)
                            updateState = UpdateState.UP_TO_DATE
                        }
                    }
                }
            )

            Text(
                text = "Об устройстве",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SpecRow(
                        icon = Icons.Rounded.PhoneAndroid,
                        label = "Название устройства",
                        value = specs.deviceName
                    )
                    SpecDivider()
                    SpecRow(
                        icon = Icons.Rounded.DeveloperBoard,
                        label = "Процессор",
                        value = specs.chipset
                    )
                    SpecDivider()
                    SpecRow(
                        icon = Icons.Rounded.Memory,
                        label = "Оперативная память",
                        value = "${specs.ramTotalGb} (доступно ${specs.ramAvailableGb})"
                    )
                    SpecDivider()
                    SpecRow(
                        icon = Icons.Rounded.Storage,
                        label = "Накопитель",
                        value = "${specs.storageTotalGb} (свободно ${specs.storageAvailableGb})"
                    )
                    SpecDivider()
                    SpecRow(
                        icon = Icons.Rounded.Smartphone,
                        label = "Экран",
                        value = "${specs.screenResolution} • ${specs.refreshRateHz}"
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SpecRow(
                        icon = Icons.Rounded.Android,
                        label = "Версия Android",
                        value = "Android ${specs.androidVersion} (API ${specs.sdkInt})"
                    )
                    SpecDivider()
                    SpecRow(
                        icon = Icons.Rounded.Security,
                        label = "Обновление безопасности",
                        value = specs.securityPatch
                    )
                    SpecDivider()
                    SpecRow(
                        icon = Icons.Rounded.SystemUpdate,
                        label = "Движок модов (.vmod)",
                        value = "VOLTAGE Mod Engine v$vmodEngineVersion"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VoltHeroBanner(
    version: String,
    updateState: UpdateState,
    onCheckUpdates: () -> Unit
) {
    val bgBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0F172A),
            Color(0xFF1E293B),
            Color(0xFF0B3B5B)
        )
    )
    val accentBlue = Color(0xFF38BDF8)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(bgBrush)
            .padding(vertical = 28.dp, horizontal = 20.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = accentBlue.copy(alpha = 0.12f),
                radius = size.minDimension * 0.65f,
                center = Offset(size.width * 0.85f, size.height * 0.2f)
            )
            val bolt = Path().apply {
                val cx = size.width * 0.5f
                moveTo(cx + 12f, 8f)
                lineTo(cx - 26f, size.height * 0.52f)
                lineTo(cx + 2f, size.height * 0.52f)
                lineTo(cx - 12f, size.height - 8f)
                lineTo(cx + 26f, size.height * 0.48f)
                lineTo(cx - 2f, size.height * 0.48f)
                close()
            }
            drawPath(bolt, color = accentBlue.copy(alpha = 0.08f))
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "VOLT",
                fontSize = 44.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 6.sp,
                color = Color.White
            )
            Text(
                text = "Launcher",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                color = accentBlue
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "Версия $version",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onCheckUpdates,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentBlue,
                    contentColor = Color(0xFF0F172A)
                )
            ) {
                AnimatedContent(
                    targetState = updateState,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "update_btn_state"
                ) { state ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        when (state) {
                            UpdateState.IDLE -> {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Проверить обновления", fontWeight = FontWeight.SemiBold)
                            }
                            UpdateState.CHECKING -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Проверка...", fontWeight = FontWeight.SemiBold)
                            }
                            UpdateState.UP_TO_DATE -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Актуальная версия", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SpecDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}
