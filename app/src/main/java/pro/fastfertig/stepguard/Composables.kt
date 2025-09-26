package pro.fastfertig.stepguard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun AppContent(viewModel: BleViewModel, onConnect: () -> Unit) {
    var currentScreen by remember { mutableStateOf(Screen.DASHBOARD) }

    Scaffold(
        bottomBar = {
            BottomAppBar {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Home, contentDescription = "Dashboard") },
                        label = { Text("Dashboard") },
                        selected = currentScreen == Screen.DASHBOARD,
                        onClick = { currentScreen = Screen.DASHBOARD }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.History, contentDescription = "History") },
                        label = { Text("History") },
                        selected = currentScreen == Screen.HISTORY,
                        onClick = { currentScreen = Screen.HISTORY }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Timeline, contentDescription = "Progress") },
                        label = { Text("Progress") },
                        selected = currentScreen == Screen.PROGRESS,
                        onClick = { currentScreen = Screen.PROGRESS }
                    )
                }
            }
        }
    ) {
        Box(modifier = Modifier.padding(it)) {
            when (currentScreen) {
                Screen.DASHBOARD -> DashboardScreen(viewModel, onConnect)
                Screen.HISTORY -> HistoryScreen(viewModel)
                Screen.PROGRESS -> ProgressScreen(viewModel)
                else -> DashboardScreen(viewModel, onConnect)
            }
        }
    }
}

@Composable
fun DashboardScreen(viewModel: BleViewModel, onConnect: () -> Unit) {
    val connectionStatus = viewModel.connectionStatus

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (connectionStatus) {
            ConnectionStatus.DISCONNECTED -> {
                Button(onClick = onConnect) {
                    Text("Connect to Sensor")
                }
            }
            ConnectionStatus.SCANNING -> {
                CircularProgressIndicator()
                Text("Scanning for sensor...")
            }
            ConnectionStatus.CONNECTING -> {
                CircularProgressIndicator()
                Text("Connecting...")
            }
            ConnectionStatus.CONNECTED -> {
                SensorDashboard(viewModel)
            }
        }
    }
}

@Composable
fun SensorDashboard(viewModel: BleViewModel) {
    val sensorData = viewModel.smoothedSensorData

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Live Sensor Data", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (sensorData != null) {
            PressureBalanceIndicator(heel = sensorData.heelPressure, ball = sensorData.ballPressure)
            Spacer(modifier = Modifier.height(16.dp))
            DataChart(viewModel.smoothedSensorDataHistory)
        } else {
            Text("Waiting for data...")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Text("Steps: ${viewModel.stepCount}")
            viewModel.batteryLevel?.let {
                Text("Battery: $it%")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AlarmSlider(viewModel)
    }
}

@Composable
fun AlarmSlider(viewModel: BleViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Alarm Threshold: ${String.format("%.1f", viewModel.alarmThresholdKg)} kg")
        Slider(
            value = viewModel.alarmThresholdKg,
            onValueChange = { viewModel.alarmThresholdKg = it },
            valueRange = 1f..50f,
            steps = 48 // (50-1) / 1, for 1kg increments
        )
    }
}

@Composable
fun PressureBalanceIndicator(heel: Float, ball: Float) {
    val total = heel + ball
    val heelRatio = if (total > 0) heel / total else 0.5f

    Box(modifier = Modifier.fillMaxWidth().height(20.dp).background(Color.Gray)) {
        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(heelRatio).background(Color.Blue))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(String.format("Heel: %.2f kg", heel))
        Text(String.format("Ball: %.2f kg", ball))
    }
}

@Composable
fun DataChart(history: List<SensorData>) {
    val maxPressure = history.maxOfOrNull { it.heelPressure.coerceAtLeast(it.ballPressure) } ?: 1f

    Canvas(modifier = Modifier.fillMaxWidth().height(200.dp).background(Color.LightGray)) {
        if (history.isEmpty()) return@Canvas

        val pathHeel = Path()
        val pathBall = Path()

        history.forEachIndexed { index, data ->
            val x = size.width * index / history.size.toFloat()
            val yHeel = size.height * (1 - data.heelPressure / maxPressure)
            val yBall = size.height * (1 - data.ballPressure / maxPressure)

            if (index == 0) {
                pathHeel.moveTo(x, yHeel)
                pathBall.moveTo(x, yBall)
            } else {
                pathHeel.lineTo(x, yHeel)
                pathBall.lineTo(x, yBall)
            }
        }
        drawPath(pathHeel, Color.Blue, style = Stroke(2.dp.toPx()))
        drawPath(pathBall, Color.Red, style = Stroke(2.dp.toPx()))
    }
}

@Composable
fun HistoryScreen(viewModel: BleViewModel) {
    // Dummy implementation for now
    Text("History Screen")
}

@Composable
fun ProgressScreen(viewModel: BleViewModel) {
    // Dummy implementation for now
    Text("Progress Screen")
}
