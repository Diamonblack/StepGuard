package pro.fastfertig.stepguard

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class BleViewModelTest {

    private lateinit var viewModel: BleViewModel

    @Before
    fun setup() {
        viewModel = BleViewModel()
    }

    @Test
    fun `initial state is disconnected and data is null`() {
        assertEquals(ConnectionStatus.DISCONNECTED, viewModel.connectionStatus)
        assertNull(viewModel.rawSensorData)
        assertNull(viewModel.smoothedSensorData)
        assertNull(viewModel.batteryLevel)
    }

    @Test
    fun `updateBallen updates rawSensorData immediately`() {
        // ADC value 3278 should map to approx. 10.9kg based on constants
        val adcValue = 3278
        val expectedKg = ( (adcValue - 2957f) * 20000f / (3550f - 2957f) ) / 1000f

        viewModel.updateBallen(adcValue)

        assertNotNull(viewModel.rawSensorData)
        assertEquals(expectedKg, viewModel.rawSensorData!!.ballPressure, 0.1f)
        assertEquals(0f, viewModel.rawSensorData!!.heelPressure, 0.0f)
    }

    @Test
    fun `updateFerse updates rawSensorData immediately`() {
        // ADC value 3270 should map to approx. 10.1kg based on constants
        val adcValue = 3270
        val expectedKg = ( (adcValue - 3000f) * 20000f / (3540f - 3000f) ) / 1000f

        viewModel.updateFerse(adcValue)

        assertNotNull(viewModel.rawSensorData)
        assertEquals(expectedKg, viewModel.rawSensorData!!.heelPressure, 0.1f)
        assertEquals(0f, viewModel.rawSensorData!!.ballPressure, 0.0f)
    }

    @Test
    fun `smoothedSensorData is calculated after window is full`() {
        // Fill the smoothing window with 10 identical values
        val adcValue = 3200
        for (i in 1..10) {
            viewModel.updateBallen(adcValue)
            viewModel.updateFerse(adcValue)
            viewModel.updateAccel(1f, 1f, 1f) // Also update accel to trigger smoothing block
        }

        val expectedBallenKg = ( (adcValue - 2957f) * 20000f / (3550f - 2957f) ) / 1000f
        val expectedFerseKg = ( (adcValue - 3000f) * 20000f / (3540f - 3000f) ) / 1000f

        assertNotNull("Smoothed data should not be null after filling the window", viewModel.smoothedSensorData)
        assertEquals(expectedBallenKg, viewModel.smoothedSensorData!!.ballPressure, 0.1f)
        assertEquals(expectedFerseKg, viewModel.smoothedSensorData!!.heelPressure, 0.1f)

        // Now add one different value
        viewModel.updateBallen(0)
        val newExpectedAverageAdc = (3200 * 9 + 0) / 10f
        val newExpectedKg = ( (newExpectedAverageAdc - 2957f) * 20000f / (3550f - 2957f) ) / 1000f

        assertEquals(newExpectedKg, viewModel.smoothedSensorData!!.ballPressure, 0.1f)
    }

    @Test
    fun `raw data meets alarm threshold condition`() {
        // This ADC value should correspond to > 20kg
        val highAdcValue = 3600

        viewModel.updateBallen(highAdcValue)

        assertNotNull(viewModel.rawSensorData)
        assertTrue(
            "Raw data pressure should be above the alarm threshold",
            viewModel.rawSensorData!!.ballPressure > viewModel.alarmThresholdKg
        )
    }

    @Test
    fun `battery level at 3,7V is 50 percent`() {
        viewModel.updateBattery(3.7f)
        assertEquals(50, viewModel.batteryLevel)
    }

    @Test
    fun `battery level at 4,2V is 100 percent`() {
        viewModel.updateBattery(4.2f)
        assertEquals(100, viewModel.batteryLevel)
    }

    @Test
    fun `battery level at 3,2V is 0 percent`() {
        viewModel.updateBattery(3.2f)
        assertEquals(0, viewModel.batteryLevel)
    }

    @Test
    fun `battery level clamps at 100 percent`() {
        viewModel.updateBattery(5.0f)
        assertEquals(100, viewModel.batteryLevel)
    }

    @Test
    fun `battery level clamps at 0 percent`() {
        viewModel.updateBattery(2.0f)
        assertEquals(0, viewModel.batteryLevel)
    }
}
