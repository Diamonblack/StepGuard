package pro.fastfertig.stepguard

import java.util.Date
import java.util.UUID

// UUIDs matching the Arduino code
val SERVICE_UUID: UUID = UUID.fromString("19B10000-E8F2-537E-4F6C-D104768A1214")
val BALLEN_CHAR_UUID: UUID = UUID.fromString("19B10001-E8F2-537E-4F6C-D104768A1214")
val FERSE_CHAR_UUID: UUID = UUID.fromString("19B10002-E8F2-537E-4F6C-D104768A1214")
val ACCEL_CHAR_UUID: UUID = UUID.fromString("19B10003-E8F2-537E-4F6C-D104768A1214")
val BATT_CHAR_UUID: UUID = UUID.fromString("19B10004-E8F2-537E-4F6C-D104768A1214")
val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

// Data classes and Enums
data class SensorData(val heelPressure: Float, val ballPressure: Float, val acceleration: Float)

data class TrainingSession(
    val id: UUID = UUID.randomUUID(),
    val timestamp: Date = Date(),
    val durationInSeconds: Long,
    val rawData: List<SensorData>,
    val alarmThresholdAtTime: Float
) {
    val maxHeelPressure: Float get() = rawData.maxOfOrNull { it.heelPressure } ?: 0f
    val maxBallPressure: Float get() = rawData.maxOfOrNull { it.ballPressure } ?: 0f
    val averageImpact: Float get() = rawData.map { it.acceleration }.average().toFloat()
    val alarmCount: Int get() = rawData.count { it.heelPressure > alarmThresholdAtTime || it.ballPressure > alarmThresholdAtTime }
}

enum class Screen { DASHBOARD, HISTORY, PROGRESS, GOALS, THERAPIST }

enum class ConnectionStatus { DISCONNECTED, SCANNING, CONNECTING, CONNECTED }

enum class CalibrationStep { IDLE, START, CALIBRATE_ZERO, CALIBRATE_MAX, FINISHED }
