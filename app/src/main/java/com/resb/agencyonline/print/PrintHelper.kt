package com.resb.agencyonline.print

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.resb.agencyonline.model.DocumentTemplate
import com.resb.agencyonline.model.Orientation
import com.resb.agencyonline.model.PrintSettings

/**
 * Renders a [DocumentTemplate] as a simple HTML document and hands it to
 * Android's standard print framework, so it works with any printer already
 * registered on the device (Wi-Fi/USB printers, "Save as PDF", etc.).
 */
object PrintHelper {

    fun printDocument(context: Context, template: DocumentTemplate, settings: PrintSettings) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                val jobName = template.name.ifBlank { "Document" }
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val printAdapter = view.createPrintDocumentAdapter(jobName)
                val mediaSize = if (settings.orientation == Orientation.LANDSCAPE) {
                    PrintAttributes.MediaSize.ISO_A4.asLandscape()
                } else {
                    PrintAttributes.MediaSize.ISO_A4
                }
                val attributes = PrintAttributes.Builder()
                    .setMediaSize(mediaSize)
                    .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(jobName, printAdapter, attributes)
            }
        }
        webView.loadDataWithBaseURL(null, buildHtml(template), "text/html", "UTF-8", null)
    }

    private fun buildHtml(t: DocumentTemplate): String {
        val bankBlock = if (t.showBankDetails && t.bankName.isNotBlank()) {
            """<p><b>Bank:</b> ${t.bankName}${if (t.bankAccountNo.isNotBlank()) " &middot; A/C ${t.bankAccountNo}" else ""}${if (t.bankIfsc.isNotBlank()) " &middot; IFSC ${t.bankIfsc}" else ""}</p>"""
        } else ""

        val signatureBlock = if (t.showSignature) {
            val align = t.signaturePosition.name.lowercase()
            """<div style="margin-top:48px;text-align:$align">
                <div style="border-top:1px solid #333;width:160px;display:inline-block">&nbsp;</div>
                <p>${t.signatureLabel}</p>
               </div>"""
        } else ""

        val gstinBlock = if (t.showGstin && t.businessGstin.isNotBlank()) "<p>GSTIN: ${t.businessGstin}</p>" else ""

        return """
            <html>
            <head><meta charset="utf-8"></head>
            <body style="font-family:sans-serif;color:#212121;">
                <h2 style="color:${t.primaryColor}">${t.headerText.ifBlank { t.templateType.displayName }}</h2>
                <h3>${t.businessName}</h3>
                <p>${t.businessAddress}<br/>${t.businessPhone} ${t.businessEmail}</p>
                $gstinBlock
                <hr/>
                <p>${t.termsAndConditions}</p>
                $bankBlock
                $signatureBlock
                <p style="text-align:center;color:#888">${t.footerText}</p>
            </body>
            </html>
        """.trimIndent()
    }
}
