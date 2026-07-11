package com.resb.agencyonline.print

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import com.resb.agencyonline.model.DocumentTemplate
import com.resb.agencyonline.model.InvoiceData
import com.resb.agencyonline.model.PrintSettings
import java.io.FileOutputStream

class DocumentPrintAdapter(
    private val context: Context,
    private val template: DocumentTemplate,
    private val settings: PrintSettings,
    private val title: String,
    private val initialAttributes: PrintAttributes,
    /** Optional runtime invoice data. When null the adapter renders the template placeholder layout. */
    private val invoiceData: InvoiceData? = null
) : PrintDocumentAdapter() {

    private var currentAttributes: PrintAttributes = initialAttributes

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        currentAttributes = newAttributes
        val info = PrintDocumentInfo.Builder(title)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, oldAttributes != newAttributes)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
        }
        try {
            val pdf = PrintHelper.generatePreviewPdf(context, template, settings, invoiceData)
            val out = FileOutputStream(destination.fileDescriptor)
            pdf.writeTo(out)
            pdf.close()
            out.flush()
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        }
    }
}
