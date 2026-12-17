package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpenseEntity
import com.example.model.DateUtils
import com.example.model.ExpenseCategory
import com.example.model.PaymentMethod
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseEditorSheet(
  existingExpense: ExpenseEntity?,
  initialDateKey: String,
  onDismiss: () -> Unit,
  onSave: (
    id: Long,
    title: String,
    amountCents: Long,
    category: ExpenseCategory,
    paymentMethod: PaymentMethod,
    dateKey: String,
    note: String,
    createdAtMillis: Long,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var amountText by rememberSaveable {
    mutableStateOf(
      if (existingExpense != null) {
        String.format(Locale.US, "%.2f", existingExpense.amountCents / 100.0)
      } else {
        ""
      }
    )
  }
  var titleText by rememberSaveable { mutableStateOf(existingExpense?.title ?: "") }
  var noteText by rememberSaveable { mutableStateOf(existingExpense?.note ?: "") }
  var selectedCategoryName by rememberSaveable {
    mutableStateOf(existingExpense?.category?.name ?: ExpenseCategory.FOOD.name)
  }
  var selectedPaymentName by rememberSaveable {
    mutableStateOf(existingExpense?.paymentMethod?.name ?: PaymentMethod.CARD.name)
  }
  var selectedDateKey by rememberSaveable {
    mutableStateOf(existingExpense?.dateKey ?: initialDateKey)
  }
  var amountError by rememberSaveable { mutableStateOf(false) }
  var titleError by rememberSaveable { mutableStateOf(false) }
  var showDatePicker by rememberSaveable { mutableStateOf(false) }

  val selectedCategory = ExpenseCategory.fromName(selectedCategoryName)
  val selectedPayment = PaymentMethod.fromName(selectedPaymentName)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 24.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            stringResource(
              if (existingExpense == null) R.string.sheet_new_expense else R.string.sheet_edit_expense
            ),
          style = MaterialTheme.typography.headlineSmall,
        )
        IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_expense_sheet")) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.action_cancel),
          )
        }
      }

      // Amount input + quick-increment chips
      OutlinedTextField(
        value = amountText,
        onValueChange = { input ->
          val filtered = filterAmountInput(input)
          amountText = filtered
          amountError = false
        },
        label = { Text(stringResource(R.string.field_amount)) },
        prefix = {
          Text(
            text = "$",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
          )
        },
        placeholder = { Text("0.00") },
        textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
        singleLine = true,
        isError = amountError,
        supportingText =
          if (amountError) {
            { Text(stringResource(R.string.error_invalid_amount)) }
          } else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(5, 10, 20, 50).forEach { bump ->
          Surface(
            onClick = {
              val current = parseDollarsToCents(amountText) ?: 0L
              val updated = current + (bump * 100L)
              amountText = String.format(Locale.US, "%.2f", updated / 100.0)
              amountError = false
            },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.height(48.dp).testTag("quick_add_$bump"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 16.dp),
            ) {
              Text(
                text = "+$$bump",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }

      // Merchant / Title
      OutlinedTextField(
        value = titleText,
        onValueChange = {
          titleText = it
          titleError = false
        },
        label = { Text(stringResource(R.string.field_title)) },
        placeholder = { Text(stringResource(R.string.field_title_placeholder)) },
        singleLine = true,
        isError = titleError,
        supportingText =
          if (titleError) {
            { Text(stringResource(R.string.error_empty_title)) }
          } else null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("expense_title_input"),
      )

      // Category chips
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.field_category),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ExpenseCategory.entries.forEach { category ->
            val isSelected = category == selectedCategory
            Surface(
              onClick = { selectedCategoryName = category.name },
              shape = RoundedCornerShape(14.dp),
              color =
                if (isSelected) category.color.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
              border =
                BorderStroke(
                  width = if (isSelected) 1.5.dp else 1.dp,
                  color =
                    if (isSelected) category.color
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
              modifier = Modifier.height(48.dp).testTag("category_chip_${category.name}"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(24.dp)
                      .clip(CircleShape)
                      .background(category.color.copy(alpha = 0.2f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = category.color,
                    modifier = Modifier.size(14.dp),
                  )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                  text = category.shortLabel,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Date & Payment Method row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.field_date),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("expense_date_button"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = DateUtils.formatFriendlyDate(selectedDateKey),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.field_payment),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PaymentMethod.entries.forEach { method ->
              val selected = method == selectedPayment
              FilterChip(
                selected = selected,
                onClick = { selectedPaymentName = method.name },
                label = { Text(method.label) },
                leadingIcon = {
                  Icon(
                    imageVector = method.icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  ),
                modifier = Modifier.height(48.dp).testTag("payment_${method.name}"),
              )
            }
          }
        }
      }

      // Optional Note
      OutlinedTextField(
        value = noteText,
        onValueChange = { noteText = it },
        label = { Text(stringResource(R.string.field_note)) },
        placeholder = { Text(stringResource(R.string.field_note_placeholder)) },
        maxLines = 2,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("expense_note_input"),
      )

      // Action buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).height(52.dp).testTag("cancel_expense_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Text(stringResource(R.string.action_cancel))
        }
        Button(
          onClick = {
            val cents = parseDollarsToCents(amountText)
            val cleanTitle = titleText.trim()
            if (cents == null || cents <= 0L) {
              amountError = true
              return@Button
            }
            if (cleanTitle.isEmpty()) {
              titleError = true
              return@Button
            }
            onSave(
              existingExpense?.id ?: 0L,
              cleanTitle,
              cents,
              selectedCategory,
              selectedPayment,
              selectedDateKey,
              noteText.trim(),
              existingExpense?.createdAtMillis ?: System.currentTimeMillis(),
            )
          },
          modifier = Modifier.weight(1.4f).height(52.dp).testTag("save_expense_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.action_save))
        }
      }
    }
  }

  if (showDatePicker) {
    val initialUtcMillis = remember(selectedDateKey) { dateKeyToUtcMillis(selectedDateKey) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val picked = datePickerState.selectedDateMillis
            if (picked != null) {
              selectedDateKey = utcMillisToDateKey(picked)
            }
            showDatePicker = false
          }
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

internal fun filterAmountInput(input: String): String {
  val sanitized = input.filter { it.isDigit() || it == '.' }
  val firstDot = sanitized.indexOf('.')
  if (firstDot == -1) return sanitized.take(8)
  val beforeDot = sanitized.substring(0, firstDot).take(7)
  val afterDot = sanitized.substring(firstDot + 1).replace(".", "").take(2)
  return "$beforeDot.$afterDot"
}

internal fun parseDollarsToCents(text: String): Long? {
  val value = text.toDoubleOrNull() ?: return null
  if (value <= 0.0) return null
  return (value * 100.0).roundToLong()
}

private fun dateKeyToUtcMillis(dateKey: String): Long {
  val fmt =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
  return runCatching { fmt.parse(dateKey)?.time }.getOrNull() ?: System.currentTimeMillis()
}

private fun utcMillisToDateKey(millis: Long): String {
  val fmt =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
  return fmt.format(java.util.Date(millis))
}
