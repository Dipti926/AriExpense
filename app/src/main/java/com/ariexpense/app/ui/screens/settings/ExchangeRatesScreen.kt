package com.ariexpense.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.settings.CurrencyOption
import com.ariexpense.app.data.settings.SupportedCurrencies
import com.ariexpense.app.ui.components.SettingsScreenHeader
import com.ariexpense.app.ui.state.MainUiState
import com.ariexpense.app.ui.theme.AmberPrimary
import com.ariexpense.app.ui.theme.ExpressiveRadii
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.util.DateUtils
import java.util.Locale

@Composable
fun ExchangeRatesScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onUpdateRate: (String, Double) -> Unit,
    onRefreshOnline: () -> Unit
) {
    val settings = LocalAppSettings.current
    val base = settings.primaryCurrency
    var editingCurrency by remember { mutableStateOf<CurrencyOption?>(null) }

    editingCurrency?.let { curr ->
        val currentRate = settings.exchangeRates[curr.code] ?: 1.0
        var rateInput by remember(curr.code) {
            mutableStateOf(String.format(Locale.US, "%.4f", currentRate))
        }
        AlertDialog(
            onDismissRequest = { editingCurrency = null },
            title = { Text("Edit Rate: ${curr.code}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1 ${base.code} (${base.symbol}) = ? ${curr.code} (${curr.symbol})")
                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = { if (it.matches(Regex("^\\d*\\.?\\d{0,6}$"))) rateInput = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    rateInput.toDoubleOrNull()?.takeIf { it > 0.0 }?.let {
                        onUpdateRate(curr.code, it)
                    }
                    editingCurrency = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingCurrency = null }) { Text("Cancel") }
            }
        )
    }

    val targets = remember(base.code) {
        val priority = listOf("USD", "EUR", "GBP", "AED", "SGD", "JPY", "AUD", "CAD", "CHF", "BDT")
        val allOthers = SupportedCurrencies.all.filter { it.code != base.code }
        allOthers.sortedBy { opt ->
            val idx = priority.indexOf(opt.code)
            if (idx >= 0) idx else 100
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SettingsScreenHeader(
                title = "Exchange Rates",
                subtitle = "Base currency: ${base.code} (${base.symbol})",
                onBack = onBack
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.Card),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Base: ${base.name} (${base.code} ${base.symbol})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberPrimary
                    )
                    Text(
                        text = "Last updated: ${DateUtils.formatSyncTimestamp(settings.ratesLastUpdatedAt)} • Tap any row to manually override rate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onRefreshOnline,
                        enabled = !state.isRefreshingRates,
                        shape = RoundedCornerShape(ExpressiveRadii.Button),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isRefreshingRates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.isRefreshingRates) "Refreshing…" else "Refresh Live Rates", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        items(targets, key = { it.code }) { curr ->
            val rate = settings.exchangeRates[curr.code] ?: 1.0
            Surface(
                shape = RoundedCornerShape(ExpressiveRadii.GridTile),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ExpressiveRadii.GridTile))
                    .clickable { editingCurrency = curr }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = curr.symbol,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(curr.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(curr.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = String.format(Locale.US, "%.4f", rate),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "per 1 ${base.code}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
