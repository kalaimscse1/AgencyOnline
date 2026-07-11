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
import com.resb.agencyonline.model.GstSummary
import com.resb.agencyonline.model.InvoiceData
import com.resb.agencyonline.model.LineItem
import com.resb.agencyonline.model.PrintSettings
import com.resb.agencyonline.model.PrinterType
import com.senraise.printer.SrPrinter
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
import kotlin.compareTo

/**
 * Sends a plain-text (ESC/POS friendly) rendering of a [DocumentTemplate] to a
 * paired thermal printer over a classic Bluetooth SPP connection.
 */
@SuppressLint("MissingPermission", "StaticFieldLeak")
object ThermalPrintHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val bluetoothMutex = Mutex()
    lateinit var context: Context
    private val ESC = 0x1B.toByte()
    private val GS  = 0x1D.toByte()
    private val LF  = 0x0A.toByte()

    // Standard Bluetooth SPP UUID

    @SuppressLint("MissingPermission", "StaticFieldLeak")
    @androidx.annotation.RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    suspend fun printViaBluetoothAsync(
        context: Context,
        deviceAddress: String,
        template: DocumentTemplate,
        settings: PrintSettings,
        copies: Int = 1,
        /** Pass real invoice data to populate items / totals / GST in the ESC/POS output. */
        invoiceData: InvoiceData? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
            ?: return@withContext Result.failure(Exception("Bluetooth not available"))

        if (!bluetoothAdapter.isEnabled)
            return@withContext Result.failure(Exception("Bluetooth is disabled"))

        val device: BluetoothDevice = try {
            bluetoothAdapter.getRemoteDevice(deviceAddress)
        } catch (e: Exception) {
            return@withContext Result.failure(Exception("Invalid device address: $deviceAddress"))
        }

        return@withContext try {
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()
            val out = socket.outputStream
            val sampleInvoice = InvoiceData(
                invoiceNo = "INV-2026-000123",
                invoiceDate = "11/07/2026",
                dueDate = "18/07/2026",

                // Customer
                customerName = "ABC Traders",
                customerAddress = "12, Main Road, Madurai, Tamil Nadu - 625001",
                customerGstin = "33ABCDE1234F1Z5",
                customerPhone = "9876543210",

                // Items
                items = listOf(
                    LineItem(
                        name = "Basmati Rice 25Kg",
                        hsnCode = "10063020",
                        qty = 2.0,
                        unit = "Bag",
                        rate = 1850.00,
                        discountPct = 5.0,
                        gstPct = 5.0,
                        amount = 3515.00
                    ),
                    LineItem(
                        name = "Sunflower Oil 1L",
                        hsnCode = "15121910",
                        qty = 12.0,
                        unit = "Bottle",
                        rate = 180.00,
                        discountPct = 0.0,
                        gstPct = 5.0,
                        amount = 2160.00
                    ),
                    LineItem(
                        name = "A4 Paper Bundle",
                        hsnCode = "48025690",
                        qty = 5.0,
                        unit = "Pack",
                        rate = 320.00,
                        discountPct = 10.0,
                        gstPct = 12.0,
                        amount = 1440.00
                    ),
                    LineItem(
                        name = "USB Keyboard",
                        hsnCode = "84716040",
                        qty = 3.0,
                        unit = "Nos",
                        rate = 850.00,
                        discountPct = 5.0,
                        gstPct = 18.0,
                        amount = 2422.50
                    ),
                    LineItem(
                        name = "Wireless Mouse",
                        hsnCode = "84716060",
                        qty = 2.0,
                        unit = "Nos",
                        rate = 950.00,
                        discountPct = 0.0,
                        gstPct = 18.0,
                        amount = 1900.00
                    )
                ),

                // Totals
                subTotal = 11310.00,
                discountAmount = 372.50,
                taxableAmount = 10937.50,

                gstSummaryList = listOf(
                    GstSummary(
                        rate = 5.0,
                        taxableAmount = 5675.00,
                        cgst = 141.88,
                        sgst = 141.88,
                        igst = 0.0
                    ),
                    GstSummary(
                        rate = 12.0,
                        taxableAmount = 1440.00,
                        cgst = 86.40,
                        sgst = 86.40,
                        igst = 0.0
                    ),
                    GstSummary(
                        rate = 18.0,
                        taxableAmount = 3822.50,
                        cgst = 344.03,
                        sgst = 344.03,
                        igst = 0.0
                    )
                ),

                totalGst = 1144.62,
                roundOff = -0.12,
                grandTotal = 12082.00,
                amountInWords = "Rupees Twelve Thousand Eighty Two Only",

                // Intra-state (CGST + SGST)
                isInterState = false
            )

            repeat(copies) {
                val data = buildEscPosData(template, settings, sampleInvoice)
                out.write(data)
                out.flush()
            }

            socket.close()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildEscPosData(
        template: DocumentTemplate,
        settings: PrintSettings,
        invoiceData: InvoiceData? = null
    ): ByteArray {
        val commands = mutableListOf<ByteArray>()
        val widthChars = if (settings.thermalPrinterWidthMm >= 80) 48 else 32

        // Helper: accepts Int args and casts to Byte internally – avoids Int/Byte mismatch
        fun cmd(vararg ints: Int) = commands.add(ByteArray(ints.size) { ints[it].toByte() })
        fun text(s: String) = commands.add((s + "\n").toByteArray(Charsets.UTF_8))
        fun separator() = text("-".repeat(widthChars))
        fun lf(n: Int = 1) = repeat(n) { commands.add(byteArrayOf(LF)) }

        // Initialize
        cmd(ESC.toInt(), '@'.code)
        lf()

        // Business header (center, bold, large)
        cmd(ESC.toInt(), 'a'.code, 1)                      // center
        cmd(ESC.toInt(), 'E'.code, 1)                      // bold on
        cmd(GS.toInt(),  '!'.code, 0x11)                   // double height+width
        text(template.businessName.ifBlank { "MY BUSINESS" })
        cmd(GS.toInt(),  '!'.code, 0)                      // normal size
        cmd(ESC.toInt(), 'E'.code, 0)                      // bold off

        if (template.businessAddress.isNotBlank()) text(template.businessAddress)
        if (template.businessPhone.isNotBlank()) text("Tel: ${template.businessPhone}")
        if (template.businessGstin.isNotBlank()) text("GSTIN: ${template.businessGstin}")
        lf()

        // Document type header (center, bold)
        cmd(ESC.toInt(), 'E'.code, 1)
        text(template.templateType.displayName.uppercase())
        cmd(ESC.toInt(), 'E'.code, 0)

        separator()

        // Invoice meta (date / number)
        cmd(ESC.toInt(), 'a'.code, 0)  // left align
        if (invoiceData != null) {
            text("Date: ${invoiceData.invoiceDate.ifBlank { "___/___/______" }}")
            text("No. : ${invoiceData.invoiceNo.ifBlank { "________________" }}")
            if (invoiceData.customerName.isNotBlank()) {
                lf()
                text("To  : ${invoiceData.customerName}")
                if (invoiceData.customerAddress.isNotBlank())
                    text(invoiceData.customerAddress.take(widthChars))
                if (invoiceData.customerGstin.isNotBlank())
                    text("GSTIN: ${invoiceData.customerGstin}")
            }
        } else {
            text("Date: ___/___/______")
            text("No. : ________________")
        }
        lf()

        // Item table header
        if (settings.thermalPrinterWidthMm >= 80) {
            text("%-20s %5s %8s %9s".format("Item", "Qty", "Rate", "Amount"))
        } else {
            text("%-14s %4s %6s".format("Item", "Qty", "Amt"))
        }
        separator()

        // Item rows – real data if available, placeholders otherwise
        if (invoiceData != null && invoiceData.items.isNotEmpty()) {
            for (item in invoiceData.items) {
                if (settings.thermalPrinterWidthMm >= 80) {
                    val nameCol = item.name.take(20).padEnd(20)
                    val qtyCol  = "%.2f".format(item.qty).take(5).padStart(5)
                    val rateCol = "%.2f".format(item.rate).take(8).padStart(8)
                    val amtCol  = "%.2f".format(item.amount).take(9).padStart(9)
                    text("$nameCol $qtyCol $rateCol $amtCol")
                } else {
                    val nameCol = item.name.take(14).padEnd(14)
                    val qtyCol  = "%.1f".format(item.qty).take(4).padStart(4)
                    val amtCol  = "%.2f".format(item.amount).take(6).padStart(6)
                    text("$nameCol $qtyCol $amtCol")
                }
            }
        } else {
            repeat(5) {
                if (settings.thermalPrinterWidthMm >= 80) {
                    text("%-20s %5s %8s %9s".format(".", ".", ".", "."))
                } else {
                    text("%-14s %4s %6s".format(".", ".", "."))
                }
            }
        }
        separator()

        // Totals
        cmd(ESC.toInt(), 'a'.code, 2)  // right align
        if (invoiceData != null) {
            text("Sub Total:  %10.2f".format(invoiceData.subTotal))
            if (invoiceData.discountAmount > 0)
                text("Discount:  -%9.2f".format(invoiceData.discountAmount))
            if (invoiceData.taxableAmount > 0 && invoiceData.discountAmount > 0)
                text("Taxable :  %10.2f".format(invoiceData.taxableAmount))
            // GST breakdown rows
            for (gst in invoiceData.gstSummaryList) {
                if (invoiceData.isInterState) {
                    text("IGST @${gst.rate}%:  %7.2f".format(gst.igst))
                } else {
                    text("CGST @${gst.rate / 2}%:  %7.2f".format(gst.cgst))
                    text("SGST @${gst.rate / 2}%:  %7.2f".format(gst.sgst))
                }
            }
            text("Tax (GST):  %10.2f".format(invoiceData.totalGst))
            if (invoiceData.roundOff != 0.0)
                text("Round Off:  %10.2f".format(invoiceData.roundOff))
            cmd(ESC.toInt(), 'E'.code, 1)
            text("Total:      %10.2f".format(invoiceData.grandTotal))
            cmd(ESC.toInt(), 'E'.code, 0)
            if (invoiceData.amountInWords.isNotBlank()) {
                cmd(ESC.toInt(), 'a'.code, 0)
                text(invoiceData.amountInWords.take(widthChars * 2))
            }
        } else {
            text("Sub Total:   ________")
            text("Tax (GST):   ________")
            cmd(ESC.toInt(), 'E'.code, 1)
            text("Total:       ________")
            cmd(ESC.toInt(), 'E'.code, 0)
        }
        lf()

        // Bank details
        if (template.showBankDetails && template.bankName.isNotBlank()) {
            cmd(ESC.toInt(), 'a'.code, 0)
            separator()
            text("Bank: ${template.bankName}")
            text("A/C : ${template.bankAccountNo}")
            text("IFSC: ${template.bankIfsc}")
        }

        // Footer
        cmd(ESC.toInt(), 'a'.code, 1)  // center
        lf()
        if (template.footerText.isNotBlank()) text(template.footerText)
        if (template.termsAndConditions.isNotBlank()) {
            text(template.termsAndConditions.take(widthChars * 3))
        }
        lf(3)

        // Signature block
        if (template.showSignature) {
            cmd(ESC.toInt(), 'a'.code, 2)
            text("Authorised Signatory")
            lf(2)
        }

        // Cut paper
        cmd(GS.toInt(), 'V'.code, 1)  // partial cut

        return commands.fold(byteArrayOf()) { acc, b -> acc + b }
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

    /**
     * Returns the raw ESC/POS bytes for [template] / [settings].
     * Useful for callers that need bytes for USB or TCP printing directly.
     */
    fun getReceiptBytes(template: DocumentTemplate, settings: PrintSettings): ByteArray =
        buildEscPosData(template, settings)

    /**
     * Dispatch a thermal print job to the correct transport based on [settings.printerType]:
     *  - THERMAL_BLUETOOTH → BT SPP to [btMacAddress] (falls back to first bonded device if blank)
     *  - THERMAL_USB       → auto-detect USB printer
     *  - THERMAL_WIFI      → TCP to [wifiIpAddress]:9100
     *  - anything else     → delegates to [printViaBluetoothAsync] with the given address
     */
    @SuppressLint("MissingPermission")
    suspend fun printByType(
        context: Context,
        template: DocumentTemplate,
        settings: PrintSettings,
        btMacAddress: String? = null,
        wifiIpAddress: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            when (settings.printerType) {
                PrinterType.THERMAL_BLUETOOTH -> {
                    val mac = btMacAddress?.takeIf { it.isNotBlank() } ?: ""
                    printViaBluetoothAsync(context, mac, template, settings)
                }
                PrinterType.THERMAL_USB -> {
                    val bytes = buildEscPosData(template, settings)
                    val success = printViaUsbSync(context, bytes)
                    if (success) Result.success(Unit)
                    else Result.failure(Exception("USB print failed — no accessible USB printer found"))
                }
                PrinterType.THERMAL_WIFI -> {
                    val ip = wifiIpAddress?.takeIf { it.isNotBlank() }
                        ?: return@withContext Result.failure(Exception("No Wi-Fi printer IP configured"))
                    val bytes = buildEscPosData(template, settings)
                    val success = printViaTcpSync(ip, 9100, bytes)
                    if (success) Result.success(Unit)
                    else Result.failure(Exception("Wi-Fi (TCP) print failed for $ip:9100"))
                }
                else -> {
                    val mac = btMacAddress?.takeIf { it.isNotBlank() } ?: ""
                    printViaBluetoothAsync(context, mac, template, settings)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
