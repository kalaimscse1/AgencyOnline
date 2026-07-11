package com.resb.agencyonline.print

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import com.resb.agencyonline.model.DocumentTemplate
import com.resb.agencyonline.model.PrintSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

/**
 * Sends a plain-text (ESC/POS friendly) rendering of a [DocumentTemplate] to a
 * paired thermal printer over a classic Bluetooth SPP connection.
 */
object ThermalPrintHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val bluetoothMutex = Mutex()
    lateinit var context: Context

    @SuppressLint("MissingPermission")
    suspend fun printViaBluetoothAsync(
        context: Context,
        address: String,
        template: DocumentTemplate,
        settings: PrintSettings
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return@withContext Result.failure(SecurityException("Bluetooth permission not granted"))
            }

            val adapter = BluetoothAdapter.getDefaultAdapter()
                ?: return@withContext Result.failure(IllegalStateException("Bluetooth is not available on this device"))
            if (!adapter.isEnabled) {
                return@withContext Result.failure(IllegalStateException("Bluetooth is turned off"))
            }

            val device = (if (address.isNotBlank()) {
                adapter.bondedDevices.firstOrNull { it.address == address }
            } else {
                adapter.bondedDevices.firstOrNull()
            }) ?: return@withContext Result.failure(IllegalStateException("No paired thermal printer found"))

            var socket: BluetoothSocket? = null
            try {
                socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                adapter.cancelDiscovery()
                socket.connect()
                socket.outputStream.use { out -> out.write(buildReceiptBytes(template, settings)) }
                Result.success(Unit)
            } finally {
                runCatching { socket?.close() }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildReceiptBytes(template: DocumentTemplate, settings: PrintSettings): ByteArray {
        val width = if (settings.thermalPrinterWidthMm <= 58) 32 else 48
        val esc = 0x1B.toChar()
        val sb = StringBuilder()
        sb.append(esc).append('@') // ESC @ : initialize printer
        sb.append(centered(template.businessName.ifBlank { "Your Business" }, width)).append('\n')
        if (template.businessAddress.isNotBlank()) sb.append(centered(template.businessAddress, width)).append('\n')
        if (template.businessPhone.isNotBlank()) sb.append(centered(template.businessPhone, width)).append('\n')
        sb.append("-".repeat(width)).append('\n')
        sb.append(centered(template.headerText.ifBlank { template.templateType.displayName }, width)).append('\n')
        sb.append("-".repeat(width)).append('\n')
        if (template.termsAndConditions.isNotBlank()) sb.append(template.termsAndConditions).append('\n')
        if (template.footerText.isNotBlank()) {
            sb.append("-".repeat(width)).append('\n')
            sb.append(centered(template.footerText, width)).append('\n')
        }
        sb.append("\n\n\n")
        return sb.toString().toByteArray(Charsets.US_ASCII)
    }

    private fun centered(text: String, width: Int): String {
        if (text.length >= width) return text.take(width)
        val pad = (width - text.length) / 2
        return " ".repeat(pad) + text
    }

    @androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    private suspend fun sendDataToPrinter(target: String, mac: String?, ipAddress: String?, data: ByteArray): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                when (target.uppercase()) {
                    "BT", "BLUETOOTH" -> {
                        if (mac != null) {
                            var success = false
                            printViaBluetoothMacSync(mac, data) { s, _ -> success = s }
                            success
                        } else false
                    }
                    "TCP" -> {
                        if (ipAddress != null) {
                            printViaTcpSync(ipAddress, 9100, data)
                        } else false
                    }
                    "USB" -> {
                        printViaUsbSync(context, data)
                    }
                    "INBUILT", "POS" -> {
                        printViaInBuilt(data)
                    }
                    else -> false
                }
            } catch (e: Exception) {
                false
            }
        }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    suspend fun printViaBluetoothMacSync(macAddress: String, data: ByteArray, onResult: (success: Boolean, message: String) -> Unit) {
        bluetoothMutex.withLock {
            withContext(Dispatchers.IO) {
                var socket: BluetoothSocket? = null
                try {
                    val adapter = BluetoothAdapter.getDefaultAdapter()
                    if (adapter == null || !adapter.isEnabled) {
                        withContext(Dispatchers.Main) { onResult(false, "❌ Bluetooth not available or disabled") }
                        return@withContext
                    }

                    val device: BluetoothDevice? = adapter.getRemoteDevice(macAddress)
                    if (device == null) {
                        withContext(Dispatchers.Main) { onResult(false, "❌ Device not found for MAC: $macAddress") }
                        return@withContext
                    }

                    if (adapter.isDiscovering) adapter.cancelDiscovery()

                    val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
                    socket = device.createRfcommSocketToServiceRecord(uuid)

                    try {
                        socket.connect()
                    } catch (e: IOException) {
                        try {
                            val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                            socket = m.invoke(device, 1) as BluetoothSocket
                            socket.connect()
                        } catch (fallback: Exception) {
                            withContext(Dispatchers.Main) { onResult(false, "❌ Connection failed: ${fallback.message}") }
                            return@withContext
                        }
                    }

                    val out = socket.outputStream
                    out.write(data)
                    out.flush()

                    delay(800)

                    withContext(Dispatchers.Main) {
                        onResult(true, "✅ Print successful on ${device.name} (${device.address})")
                    }
                } catch (e: SecurityException) {
                    withContext(Dispatchers.Main) { onResult(false, "❌ Permission denied: ${e.message}") }
                } catch (e: IOException) {
                    withContext(Dispatchers.Main) { onResult(false, "❌ I/O error: ${e.message}") }
                } finally {
                    try { socket?.close() } catch (_: IOException) {}
                    delay(300)
                }
            }
        }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun printViaBluetoothMac(macAddress: String, data: ByteArray, onResult: (success: Boolean, message: String) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            printViaBluetoothMacSync(macAddress, data, onResult)
        }
    }

    fun printViaTcp(
        ip: String,
        port: Int = 9100,
        data: ByteArray,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        Thread {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(ip, port), 3000)
                val out: OutputStream = socket.getOutputStream()
                out.write(data)
                out.flush()
                out.close()
                socket.close()

                Handler(Looper.getMainLooper()).post {
                    onResult(true, "✅ Print sent to printer at $ip:$port")
                }
            } catch (e: IOException) {
                e.printStackTrace()
                Handler(Looper.getMainLooper()).post {
                    onResult(false, "❌ Print failed: ${e.message}")
                }
            }
        }.start()
    }

    private fun printViaTcpSync(
        ip: String,
        port: Int = 9100,
        data: ByteArray
    ): Boolean {
        return try {
            val socket = Socket()
            socket.connect(InetSocketAddress(ip, port), 3000)
            val out: OutputStream = socket.getOutputStream()
            out.write(data)
            out.flush()
            out.close()
            socket.close()
            true
        } catch (e: IOException) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Print to a specific USB device (existing API — scans for correct bulk-OUT endpoint).
     */
    @SuppressLint("ServiceCast")
    fun printViaUsb(context: Context, usbDevice: UsbDevice, data: ByteArray) {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        if (!usbManager.hasPermission(usbDevice)) {
            requestUsbPermissionsIfNeeded(context)
            return
        }
        for (i in 0 until usbDevice.interfaceCount) {
            val usbInterface = usbDevice.getInterface(i)
            for (j in 0 until usbInterface.endpointCount) {
                val ep = usbInterface.getEndpoint(j)
                if (ep.type == android.hardware.usb.UsbConstants.USB_ENDPOINT_XFER_BULK &&
                    ep.direction == android.hardware.usb.UsbConstants.USB_DIR_OUT
                ) {
                    val connection = usbManager.openDevice(usbDevice) ?: return
                    var claimed = false
                    try {
                        connection.claimInterface(usbInterface, true)
                        claimed = true
                        connection.bulkTransfer(ep, data, data.size, 3000)
                    } catch (_: Exception) {
                    } finally {
                        if (claimed) try { connection.releaseInterface(usbInterface) } catch (_: Exception) {}
                        connection.close()
                    }
                    return
                }
            }
        }
    }

    /**
     * Auto-detect the first connected USB printer and send data.
     * Called by repositories with (context, bytes) — no UsbDevice required.
     * Returns true if data was sent successfully.
     */
    @SuppressLint("ServiceCast")
    fun printViaUsb(context: Context, data: ByteArray): Boolean {
        return printViaUsbSync(context, data)
    }

    /**
     * Blocking USB auto-detect print. Finds the first device that has a bulk-OUT
     * endpoint (standard for ESC/POS thermal printers) and sends the data.
     * If a printer-like device is found but has no permission, requests it automatically.
     */
    @SuppressLint("ServiceCast")
    private fun printViaUsbSync(context: Context, data: ByteArray): Boolean {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val deviceList = usbManager.deviceList

        if (deviceList.isEmpty()) return false

        var foundPrinterWithoutPermission = false
        for ((_, device) in deviceList) {
            for (i in 0 until device.interfaceCount) {
                val usbInterface = device.getInterface(i)
                for (j in 0 until usbInterface.endpointCount) {
                    val ep = usbInterface.getEndpoint(j)
                    if (ep.type == android.hardware.usb.UsbConstants.USB_ENDPOINT_XFER_BULK &&
                        ep.direction == android.hardware.usb.UsbConstants.USB_DIR_OUT
                    ) {
                        if (!usbManager.hasPermission(device)) {
                            foundPrinterWithoutPermission = true
                            continue
                        }
                        val connection = usbManager.openDevice(device) ?: continue
                        var claimed = false
                        return try {
                            connection.claimInterface(usbInterface, true)
                            claimed = true
                            val transferred = connection.bulkTransfer(ep, data, data.size, 3000)
                            transferred >= 0
                        } catch (_: Exception) {
                            false
                        } finally {
                            if (claimed) try { connection.releaseInterface(usbInterface) } catch (_: Exception) {}
                            connection.close()
                        }
                    }
                }
            }
        }

        if (foundPrinterWithoutPermission) {
            requestUsbPermissionsIfNeeded(context)
        }
        return false
    }

    /**
     * Request USB permission for all connected devices that look like printers.
     * Call this from the UI layer on startup or from the settings screen.
     */
    @SuppressLint("ServiceCast")
    fun requestUsbPermissionsIfNeeded(context: Context) {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val intent = android.app.PendingIntent.getBroadcast(
            context,
            0,
            Intent("com.warriortech.resb.USB_PERMISSION"),
            android.app.PendingIntent.FLAG_IMMUTABLE
        )
        for ((_, device) in usbManager.deviceList) {
            if (!usbManager.hasPermission(device)) {
                usbManager.requestPermission(device, intent)
            }
        }
    }

    fun printViaInBuilt(data: ByteArray): Boolean {
        return try {
            SrPrinter.getInstance(context).printEpson(data)
            true
        } catch (e: Exception) {
            false
        }
    }
}
