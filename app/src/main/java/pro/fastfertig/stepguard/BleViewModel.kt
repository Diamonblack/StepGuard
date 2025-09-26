package pro.fastfertig.stepguard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import java.util.LinkedList
import kotlin.math.sqrt
import java.lang.Math

class BleViewModel : ViewModel() {

    // --- App State
    var connectionStatus by mutableStateOf(ConnectionStatus.DISCONNECTED)
    var batteryLevel by mutableStateOf<Int?>(null)
    var alarmThresholdKg by mutableStateOf(20.0f)
    var stepCount by mutableStateOf(0)
    var impactAlarmState by mutableStateOf(false)

    // --- Gait Analysis Constants
    private val STEP_THRESHOLD_G = 1.2f // Min acceleration to be considered a step
    val impactThresholdG = 1.5f      // Min acceleration to trigger an impact alarm

    // --- Data Properties
    var rawSensorData by mutableStateOf<SensorData?>(null)
    var smoothedSensorData by mutableStateOf<SensorData?>(null)
    val smoothedSensorDataHistory = LinkedList<SensorData>()

    // --- Algorithm Internals
    private val smoothingWindowSize = 10
    private val ballenReadings = LinkedList<Int>()
    private val ferseReadings = LinkedList<Int>()
    private val accelXReadings = LinkedList<Float>()
    private val accelYReadings = LinkedList<Float>()
    private val accelZReadings = LinkedList<Float>()
    private var lastAccelMagnitude = 0f

    // --- Conversion Constants
    private val ADC_MIN_BALLEN = 2957f
    private val ADC_MAX_BALLEN = 3550f
    private val ADC_MIN_FERSE = 3000f
    private val ADC_MAX_FERSE = 3540f
    private val KALIBRIERUNGS_GEWICHT_G = 20000f

    // --- Public Functions ---

    fun updateBallen(value: Int) {
        updateValue(ballenReadings, value)
        processData(ballen = value)
    }

    fun updateFerse(value: Int) {
        updateValue(ferseReadings, value)
        processData(ferse = value)
    }

    fun updateAccel(x: Float, y: Float, z: Float) {
        updateValue(accelXReadings, x)
        updateValue(accelYReadings, y)
        updateValue(accelZReadings, z)
        processData(accelX = x, accelY = y, accelZ = z)
    }

    fun updateBattery(voltage: Float) {
        batteryLevel = Math.round(map(voltage * 100, 320f, 420f, 0f, 100f)).toInt().coerceIn(0, 100)
    }

    fun resetImpactAlarm() {
        impactAlarmState = false
    }

    // --- Private Helper Functions ---

    private fun <T> updateValue(list: LinkedList<T>, value: T) {
        list.add(value)
        if (list.size > smoothingWindowSize) {
            list.removeFirst()
        }
    }

    private fun processData(ballen: Int? = null, ferse: Int? = null, accelX: Float? = null, accelY: Float? = null, accelZ: Float? = null) {
        // 1. Update Raw Data
        val lastRaw = rawSensorData
        val newRawBallenKg = if (ballen != null) mapToKg(ballen.toFloat(), ADC_MIN_BALLEN, ADC_MAX_BALLEN) else lastRaw?.ballPressure ?: 0f
        val newRawFerseKg = if (ferse != null) mapToKg(ferse.toFloat(), ADC_MIN_FERSE, ADC_MAX_FERSE) else lastRaw?.heelPressure ?: 0f
        val newRawAccel = if (accelX != null && accelY != null && accelZ != null) sqrt(accelX*accelX + accelY*accelY + accelZ*accelZ) else lastRaw?.acceleration ?: 0f
        rawSensorData = SensorData(newRawFerseKg, newRawBallenKg, newRawAccel)

        // 2. Gait Analysis on Raw Data
        // Simple rising-edge step detection
        if (lastAccelMagnitude < STEP_THRESHOLD_G && newRawAccel >= STEP_THRESHOLD_G) {
            stepCount++
        }
        // Impact alarm
        if (newRawAccel > impactThresholdG) {
            impactAlarmState = true
        }
        lastAccelMagnitude = newRawAccel

        // 3. Calculate Smoothed Data for UI
        if (ballenReadings.isNotEmpty() && ferseReadings.isNotEmpty() && accelXReadings.isNotEmpty()) {
            val avgBallen = ballenReadings.average().toFloat()
            val avgFerse = ferseReadings.average().toFloat()
            val avgAccel = sqrt(accelXReadings.average().toFloat().sqr() + accelYReadings.average().toFloat().sqr() + accelZReadings.average().toFloat().sqr())

            val smoothedBallenKg = mapToKg(avgBallen, ADC_MIN_BALLEN, ADC_MAX_BALLEN)
            val smoothedFerseKg = mapToKg(avgFerse, ADC_MIN_FERSE, ADC_MAX_FERSE)

            val newSmoothedData = SensorData(smoothedFerseKg, smoothedBallenKg, avgAccel)
            smoothedSensorData = newSmoothedData

            smoothedSensorDataHistory.add(newSmoothedData)
            if (smoothedSensorDataHistory.size > 200) {
                smoothedSensorDataHistory.removeFirst()
            }
        }
    }

    private fun mapToKg(value: Float, minAdc: Float, maxAdc: Float): Float {
        return map(value, minAdc, maxAdc, 0f, KALIBRIERUNGS_GEWICHT_G) / 1000f
    }

    private fun map(value: Float, fromLow: Float, fromHigh: Float, toLow: Float, toHigh: Float): Float {
        return (value - fromLow) * (toHigh - toLow) / (fromHigh - fromLow) + toLow
    }

    private fun Float.sqr(): Float = this * this
}