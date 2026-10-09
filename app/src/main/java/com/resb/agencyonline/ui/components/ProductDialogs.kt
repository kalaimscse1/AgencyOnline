package com.resb.agencyonline.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.util.CustomDialog
import com.resb.agencyonline.model.InvProductDetailsResponse
import com.resb.agencyonline.model.ProductEntry
import com.resb.agencyonline.ui.theme.PrimaryGreen

@Composable
fun ProductEntryDialogs(
    itemName: String,
    count: Int,
    initialEntries: List<ProductEntry> = emptyList(),
    existingProductDetails: List<InvProductDetailsResponse> = emptyList(),
    onDeleteExisting: (InvProductDetailsResponse) -> Unit = {},
    onConfirm: (List<ProductEntry>) -> Unit,
    onDismiss: () -> Unit
) {
    val imeis = remember(count, initialEntries) { 
        List(count) { i -> mutableStateOf(initialEntries.getOrNull(i)?.imeiOrSerial ?: "") } 
    }
    val models = remember(count, initialEntries) { 
        List(count) { i -> mutableStateOf(initialEntries.getOrNull(i)?.model ?: "") } 
    }
    val descriptions = remember(count, initialEntries) { 
        List(count) { i -> mutableStateOf(initialEntries.getOrNull(i)?.description ?: "") } 
    }
    var hasError by remember { mutableStateOf(false) }

    CustomDialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryGreen)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Product Details",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            "$itemName  ·  $count unit${if (count > 1) "s" else ""}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                if (hasError) {
                    Text(
                        "IMEI / Serial No is required for every entry",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // One card per unit
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (existingProductDetails.isNotEmpty()) {
                        item {
                            Text(
                                "Existing Product Entries",
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryGreen,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        itemsIndexed(
                            existingProductDetails.distinctBy {
                                it.productMaster.product_master_id
                            },
                            key = { _, detail -> detail.productMaster.product_master_id }
                        ) { _, detail ->
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                elevation = CardDefaults.cardElevation(1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            detail.productMaster.product_no,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            listOf(
                                                detail.productMaster.model,
                                                detail.productMaster.description
                                            ).filter { it.isNotBlank() }.joinToString(" · "),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteExisting(detail) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete product entry",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                "Edit or add entries for the selected quantity",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    itemsIndexed(imeis) { index, imei ->
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "Entry ${index + 1} of $count",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = PrimaryGreen
                                )
                                OutlinedTextField(
                                    value = imei.value,
                                    onValueChange = { imei.value = it },
                                    label = { Text("IMEI / Serial No *", fontSize = 10.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 13.sp),
                                    isError = hasError && imei.value.isBlank(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PrimaryGreen,
                                        focusedLabelColor = PrimaryGreen
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = models[index].value,
                                        onValueChange = { models[index].value = it },
                                        label = { Text("Model", fontSize = 10.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 13.sp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            focusedLabelColor = PrimaryGreen
                                        )
                                    )
                                    OutlinedTextField(
                                        value = descriptions[index].value,
                                        onValueChange = { descriptions[index].value = it },
                                        label = { Text("Description", fontSize = 10.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 13.sp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = PrimaryGreen,
                                            focusedLabelColor = PrimaryGreen
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (imeis.any { it.value.isBlank() }) {
                                hasError = true
                            } else {
                                onConfirm(
                                    List(count) { i ->
                                        ProductEntry(
                                            imeiOrSerial = imeis[i].value.trim(),
                                            model = models[i].value.trim(),
                                            description = descriptions[i].value.trim()
                                        )
                                    }
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) { Text("Save") }
                }
            }
        }
    }
}
