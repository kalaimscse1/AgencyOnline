package com.resb.agencyonline.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.resb.agencyonline.util.ReportExport
import com.resb.agencyonline.util.ReportExportData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ReportExportActions(
    data: ReportExportData,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun runExport(action: suspend (ReportExportData) -> Unit) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { action(data) }
            } catch (error: Exception) {
                Toast.makeText(context, error.message ?: "Unable to export report", Toast.LENGTH_LONG).show()
            }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        IconButton(onClick = {
            runExport { report -> ReportExport.createPdf(context, report).also { file ->
                withContext(Dispatchers.Main) { ReportExport.share(context, file, "application/pdf") }
            } }
        }) {
            Icon(Icons.Default.PictureAsPdf, "Export PDF", tint = MaterialTheme.colorScheme.onSurface)
        }
        IconButton(onClick = {
            runExport { report -> ReportExport.createExcel(context, report).also { file ->
                withContext(Dispatchers.Main) {
                    ReportExport.share(context, file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                }
            } }
        }) {
            Icon(Icons.Default.TableChart, "Export Excel", tint = MaterialTheme.colorScheme.onSurface)
        }
        IconButton(onClick = {
            runExport { report -> ReportExport.createPdf(context, report).also { file ->
                withContext(Dispatchers.Main) { ReportExport.open(context, file, "application/pdf") }
            } }
        }) {
            Icon(Icons.Default.Visibility, "View report", tint = MaterialTheme.colorScheme.onSurface)
        }
        IconButton(onClick = {
            runExport { report -> ReportExport.createPdf(context, report).also { file ->
                withContext(Dispatchers.Main) { ReportExport.share(context, file, "application/pdf") }
            } }
        }) {
            Icon(Icons.Default.Share, "Share report", tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}