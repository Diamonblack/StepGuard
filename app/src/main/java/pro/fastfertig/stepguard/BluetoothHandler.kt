package pro.fastfertig.stepguard

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

@SuppressLint("MissingPermission")
class BluetoothHandler(private val viewModel: BleViewModel) {

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                viewModel.connectionStatus = ConnectionStatus.CONNECTED
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                viewModel.connectionStatus = ConnectionStatus.DISCONNECTED
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                enableCharacteristicNotifications(gatt, BALLEN_CHAR_UUID)
                enableCharacteristicNotifications(gatt, FERSE_CHAR_UUID)
                enableCharacteristicNotifications(gatt, ACCEL_CHAR_UUID)
                enableCharacteristicNotifications(gatt, BATT_CHAR_UUID)
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            when (characteristic.uuid) {
                BALLEN_CHAR_UUID -> {
                    val value = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT16, 0)
                    viewModel.updateBallen(value)
                }
                FERSE_CHAR_UUID -> {
                    val value = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_UINT16, 0)
                    viewModel.updateFerse(value)
                }
                ACCEL_CHAR_UUID -> {
                    val bytes = characteristic.value
                    if (bytes.size >= 12) {
                        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                        val x = buffer.float
                        val y = buffer.float
                        val z = buffer.float
                        viewModel.updateAccel(x, y, z)
                    }
                }
                BATT_CHAR_UUID -> {
                    val bytes = characteristic.value
                    if (bytes.size >= 4) {
                        val voltage = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).float
                        viewModel.updateBattery(voltage)
                    }
                }
            }
        }
    }

    private fun enableCharacteristicNotifications(gatt: BluetoothGatt, uuid: UUID) {
        val characteristic = gatt.getService(SERVICE_UUID)?.getCharacteristic(uuid)
        if (characteristic != null) {
            gatt.setCharacteristicNotification(characteristic, true)
            val descriptor = characteristic.getDescriptor(CCCD_UUID)
            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            gatt.writeDescriptor(descriptor)
        }
    }

    // Public functions to be called from MainActivity
    fun getGattCallback(): BluetoothGattCallback {
        return gattCallback
    }
}
