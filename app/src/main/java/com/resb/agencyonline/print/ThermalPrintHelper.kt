package com.resb.agencyonline.print

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.resb.agencyonline.model.DocumentTemplate
import com.resb.agencyonline.model.PrintSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Sends a plain-text (ESC/POS friendly) rendering of a [DocumentTemplate] to a
 * paired thermal printer over a classic Bluetooth SPP connection.
 */
object ThermalPrintHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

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
}
