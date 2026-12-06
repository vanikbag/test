package com.example.batteryinfo.ui.screen

<<<<<<< HEAD
import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.batteryinfo.data.BatteryInfo

class BatteryScreen(context: Context) {

    val rootView: View

    private val levelView: TextView
    private val statusView: TextView
    private val sourceView: TextView
    private val temperatureView: TextView
    private val voltageView: TextView
    private val healthView: TextView

    init {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 48, 48, 48)
        }

        levelView = createTextView(context, textSizeSp = 32f, bottomPadding = 24)
        statusView = createTextView(context)
        sourceView = createTextView(context)
        temperatureView = createTextView(context)
        voltageView = createTextView(context)
        healthView = createTextView(context)

        content.addView(levelView)
        content.addView(statusView)
        content.addView(sourceView)
        content.addView(temperatureView)
        content.addView(voltageView)
        content.addView(healthView)

        rootView = ScrollView(context).apply {
            isFillViewport = true
            addView(content)
        }
    }

    fun updateBatteryInfo(info: BatteryInfo) {
        levelView.text = "Заряд: ${info.level}%"
        statusView.text = "Статус: ${if (info.isCharging) "Заряжается" else "Разряжается"}"
        sourceView.text = "Источник: ${info.chargingSource}"
        temperatureView.text = "Температура: ${info.temperature} °C"
        voltageView.text = "Напряжение: ${info.voltage} мВ"
        healthView.text = "Состояние: ${info.health}"
    }

    private fun createTextView(
        context: Context,
        textSizeSp: Float = 18f,
        bottomPadding: Int = 8
    ): TextView = TextView(context).apply {
        textSize = textSizeSp
        setPadding(0, 8, 0, bottomPadding)
=======
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.batteryinfo.data.BatteryInfo
import com.example.batteryinfo.data.getBatteryFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryScreen(
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit
) {
    val context = LocalContext.current
    val batteryInfo by getBatteryFlow(context).collectAsState(initial = BatteryInfo())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Информация о батарее") },
                actions = {
                    IconButton(onClick = onThemeToggle) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Сменить тему"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val animatedProgress by animateFloatAsState(
                targetValue = batteryInfo.level / 100f,
                label = "BatteryProgress"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(200.dp)
            ) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 16.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${batteryInfo.level}%",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (batteryInfo.isCharging) "Заряжается" else "Разряжается",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BatteryDetailRow(label = "Источник питания", value = batteryInfo.chargingSource)
                    BatteryDetailRow(label = "Температура", value = "${batteryInfo.temperature} °C")
                    BatteryDetailRow(label = "Напряжение", value = "${batteryInfo.voltage} мВ")
                    BatteryDetailRow(label = "Состояние", value = batteryInfo.health)
                }
            }
        }
    }
}

@Composable
fun BatteryDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontWeight = FontWeight.SemiBold
        )
>>>>>>> 6510bc7b5ad871cbb553a4bc531818dbbf2dec62
    }
}
