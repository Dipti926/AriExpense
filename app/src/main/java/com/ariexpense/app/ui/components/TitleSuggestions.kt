package com.ariexpense.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ariexpense.app.data.local.CategoryEntity
import com.ariexpense.app.data.local.TransactionEntity
import com.ariexpense.app.data.model.TransactionType
import com.ariexpense.app.ui.state.TitleSuggestion
import com.ariexpense.app.ui.state.suggestTitles
import com.ariexpense.app.ui.theme.LocalAppSettings
import com.ariexpense.app.ui.theme.LocalAriHaptics
import com.ariexpense.app.util.CurrencyFormatConfig
import com.ariexpense.app.util.CurrencyFormatter
import com.ariexpense.app.util.DateUtils

/**
 * Title / merchant input that lists matching earlier entries as the user types. Picking one fills the
 * title; [onPick] receives the whole suggestion so the caller can reuse its category.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TitleFieldWithSuggestions(
    title: String,
    onTitleChange: (String) -> Unit,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    type: TransactionType,
    onPick: (TitleSuggestion) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    excludeTransactionId: String? = null,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    // Only true while the user is typing, so opening an entry to edit it doesn't pop the list open.
    var isTyping by remember { mutableStateOf(false) }
    val bringIntoView = remember { BringIntoViewRequester() }
    val suggestions = remember(isTyping, title, transactions, type, excludeTransactionId) {
        if (isTyping) suggestTitles(title, transactions, type, excludeTransactionId) else emptyList()
    }

    LaunchedEffect(suggestions.size) {
        if (suggestions.isNotEmpty()) {
            withFrameNanos { }
            bringIntoView.bringIntoView()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoView),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = {
                isTyping = true
                onTitleChange(it)
            },
            label = label,
            placeholder = placeholder,
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = fieldModifier
                .fillMaxWidth()
                .onFocusChanged { if (!it.isFocused) isTyping = false }
        )
        if (suggestions.isNotEmpty()) {
            SuggestionList(
                suggestions = suggestions,
                categories = categories,
                onPick = {
                    isTyping = false
                    onPick(it)
                }
            )
        }
    }
}

@Composable
private fun SuggestionList(
    suggestions: List<TitleSuggestion>,
    categories: List<CategoryEntity>,
    onPick: (TitleSuggestion) -> Unit
) {
    val settings = LocalAppSettings.current
    val haptics = LocalAriHaptics.current
    val currCfg = CurrencyFormatConfig(settings.primaryCurrencyCode, settings.numberFormatStyle)

    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            suggestions.forEachIndexed { index, suggestion ->
                val category = categories.firstOrNull { it.id == suggestion.categoryId }
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(start = 58.dp, end = 14.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            onPick(suggestion)
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconBadge(
                        iconKey = category?.iconKey ?: "payments",
                        tint = Color(category?.colorHex ?: 0xFF8EC18B),
                        size = 32.dp,
                        iconSize = 16.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = suggestion.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                category?.name,
                                DateUtils.formatDayMonth(suggestion.lastTimestamp),
                                if (suggestion.useCount > 1) "${suggestion.useCount} entries" else null
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = CurrencyFormatter.formatAmountAuto(suggestion.lastAmount, currCfg),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
