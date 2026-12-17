package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExpenseCategory
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyCapDialog(
  currentCapCents: Long,
  onDismiss: () -> Unit,
  onSave: (Long) -> Unit,
) {
  var amountText by rememberSaveable {
    mutableStateOf(String.format(Locale.US, "%.0f", currentCapCents / 100.0))
  }
  var hasError by rememberSaveable { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.budget_monthly_dialog_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = filterAmountInput(it)
            hasError = false
          },
          label = { Text(stringResource(R.string.budget_amount_label)) },
          prefix = { Text("$", fontFamily = JetBrainsMonoFamily) },
          textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
          isError = hasError,
          supportingText =
            if (hasError) {
              { Text(stringResource(R.string.error_invalid_amount)) }
            } else null,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("monthly_cap_input"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(1000, 1500, 2000, 3000, 4500).forEach { preset ->
            Surface(
              onClick = {
                amountText = preset.toString()
                hasError = false
              },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.height(48.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
              ) {
                Text(
                  text = "$$preset",
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cents = parseDollarsToCents(amountText)
          if (cents == null || cents <= 0L) {
            hasError = true
          } else {
            onSave(cents)
          }
        },
        modifier = Modifier.testTag("save_monthly_cap_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryBudgetDialog(
  category: ExpenseCategory,
  currentLimitCents: Long?,
  onDismiss: () -> Unit,
  onSave: (Long?) -> Unit,
) {
  var amountText by rememberSaveable {
    mutableStateOf(
      if (currentLimitCents != null && currentLimitCents > 0L) {
        String.format(Locale.US, "%.0f", currentLimitCents / 100.0)
      } else {
        ""
      }
    )
  }
  var hasError by rememberSaveable { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.budget_set_limit_title, category.label)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = filterAmountInput(it)
            hasError = false
          },
          label = { Text(stringResource(R.string.budget_amount_label)) },
          prefix = { Text("$", fontFamily = JetBrainsMonoFamily) },
          textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
          isError = hasError,
          supportingText =
            if (hasError) {
              { Text(stringResource(R.string.error_invalid_amount)) }
            } else null,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("category_budget_input"),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(100, 250, 400, 600, 1000).forEach { preset ->
            Surface(
              onClick = {
                amountText = preset.toString()
                hasError = false
              },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.height(48.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
              ) {
                Text(
                  text = "$$preset",
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }
        }
        if (currentLimitCents != null) {
          OutlinedButton(
            onClick = { onSave(null) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("remove_category_budget_button"),
          ) {
            Text(stringResource(R.string.budget_remove_limit))
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cents = parseDollarsToCents(amountText)
          if (cents == null || cents <= 0L) {
            hasError = true
          } else {
            onSave(cents)
          }
        },
        modifier = Modifier.testTag("save_category_budget_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
