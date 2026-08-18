package com.resb.agencyonline.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resb.agencyonline.model.InvTransactionSettingsResponse
import com.resb.agencyonline.ui.theme.PrimaryGreen

/**
 * Shared transaction-settings editor used by purchase, sales, and return forms.
 *
 * The card intentionally only renders settings supplied by the screen's
 * ViewModel. Reserved calculated rows (PURCHASE, SALES, TAX, GST splits, etc.)
 * remain transaction-detail rows and are not made editable here.
 */
@Composable
fun TransactionSettingsCard(
    settings: List<InvTransactionSettingsResponse>,
    values: Map<Long, String>,
    onValueChange: (Long, String) -> Unit,
    title: String = "Transaction Settings"
) {
    if (settings.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = PrimaryGreen
            )
            HorizontalDivider()
            settings.forEach { setting ->
                val settingId = setting.id ?: return@forEach
                val value = values[settingId] ?: setting.defaultValue ?: "0.0"
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { newValue ->
                            if (
                                newValue.isEmpty() ||
                                newValue.matches(Regex("^\\d*\\.?\\d*$"))
                            ) {
                                onValueChange(settingId, newValue)
                            }
                        },
                        label = {
                            Text(
                                setting.displayName ?: setting.name ?: "Value",
                                fontSize = 11.sp
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        suffix = {
                            if (!setting.accounts.isNullOrBlank()) {
                                Text(setting.accounts.orEmpty(), fontSize = 10.sp)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGreen,
                            focusedLabelColor = PrimaryGreen
                        )
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}