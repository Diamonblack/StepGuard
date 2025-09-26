package pro.fastfertig.stepguard

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import pro.fastfertig.stepguard.ui.theme.StepGuardTheme

@SuppressLint("MissingPermission")
class MainActivity : ComponentActivity() {

    private val viewModel: BleViewModel by viewModels()
    private lateinit var bluetoothHandler: BluetoothHandler

    private val bluetoothAdapter: BluetoothAdapter by lazy {
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothManager.adapter
    }

    private val bleScanner by lazy {
        bluetoothAdapter.bluetoothLeScanner
    }

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private var isScanning = false
    private val handler = Handler(Looper.getMainLooper())

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            super.onScanResult(callbackType, result)
            if (viewModel.connectionStatus == ConnectionStatus.SCANNING) {
                connectToDevice(result.device)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            viewModel.connectionStatus = ConnectionStatus.DISCONNECTED
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        bluetoothHandler = BluetoothHandler(viewModel)

        createNotificationChannel()
        requestPermissions()

        setContent {
            StepGuardTheme {
                // Effect to handle real-time alarms based on raw data
                LaunchedEffect(viewModel.rawSensorData) {
                    val rawData = viewModel.rawSensorData
                    if (rawData != null) {
                        if (rawData.heelPressure > viewModel.alarmThresholdKg || rawData.ballPressure > viewModel.alarmThresholdKg) {
                            triggerVibration()
                        }
                    }
                }

                AppContent(viewModel = viewModel, onConnect = { startScan() })

                // Effect to handle real-time impact alarms
                LaunchedEffect(viewModel.impactAlarmState) {
                    if (viewModel.impactAlarmState) {
                        triggerVibration() // Or a different vibration pattern
                        viewModel.resetImpactAlarm()
                    }
                }
            }
        }
    }

    private fun triggerVibration() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(200)
        }
    }

    private fun startScan() {
        if (isScanning) return

        val scanFilter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()

        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        bleScanner.startScan(listOf(scanFilter), scanSettings, scanCallback)
        viewModel.connectionStatus = ConnectionStatus.SCANNING
        isScanning = true
        handler.postDelayed({ stopScan() }, 10000) // Stop scan after 10 seconds
    }

    private fun stopScan() {
        if (isScanning) {
            bleScanner.stopScan(scanCallback)
            isScanning = false
            if (viewModel.connectionStatus == ConnectionStatus.SCANNING) {
                viewModel.connectionStatus = ConnectionStatus.DISCONNECTED
            }
        }
    }

    private fun connectToDevice(device: BluetoothDevice) {
        stopScan()
        viewModel.connectionStatus = ConnectionStatus.CONNECTING
        device.connectGatt(this, false, bluetoothHandler.getGattCallback())
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "StepGuard Alarms"
            val descriptionText = "Notifications for StepGuard pressure alarms"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel("STEPGUARD_ALARM_CHANNEL", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun requestPermissions() {
        val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.POST_NOTIFICATIONS,
                Manifest.permission.VIBRATE
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION, // Required for BLE scanning pre-Android 12
                Manifest.permission.VIBRATE
            )
        }

        val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            // Handle permission results if needed
        }
        requestPermissionLauncher.launch(requiredPermissions)
    }
}
