package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DateUtils
import com.example.model.ExpenseCategory
import com.example.ui.LedgerlyUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MoneyAmountStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.OverBudgetCoral
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun BudgetsScreen(
  uiState: LedgerlyUiState,
  onEditMonthlyCap: () -> Unit,
  onEditCategoryBudget: (ExpenseCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cap = uiState.monthlyCapCents.coerceAtLeast(1L)
  val capRatio = (uiState.monthSpentCents.toFloat() / cap.toFloat()).coerceIn(0f, 1f)
  val capStatusColor =
    when {
      uiState.monthSpentCents > uiState.monthlyCapCents -> OverBudgetCoral
      capRatio >= 0.85f -> WarningAmber
      else -> PositiveEmerald
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "budgets_header") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.budgets_title),
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = stringResource(R.string.budgets_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "monthly_cap_card") {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("monthly_cap_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = stringResource(R.string.budget_monthly_cap),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = DateUtils.formatCurrency(uiState.monthlyCapCents, false),
                  style = MoneyHeroStyle,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }

              FilledTonalButton(
                onClick = onEditMonthlyCap,
                modifier = Modifier.height(48.dp).testTag("edit_monthly_cap_button"),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.budget_edit_cap))
              }
            }

            LinearProgressIndicator(
              progress = { capRatio },
              color = capStatusColor,
              trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              strokeCap = StrokeCap.Round,
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  "${DateUtils.formatCurrency(uiState.monthSpentCents)} spent in ${DateUtils.formatShortMonthTitle(uiState.activeMonthKey)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${(capRatio * 100f).toInt()}%",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = capStatusColor,
                fontWeight = FontWeight.Bold,
              )
            }

            Text(
              text =
                stringResource(
                  R.string.budget_allocated_summary,
                  DateUtils.formatCurrency(uiState.totalAllocatedCategoryBudgetsCents, false),
                  DateUtils.formatCurrency(uiState.monthlyCapCents, false),
                ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      item(key = "category_limits_header") {
        Text(
          text = stringResource(R.string.budget_category_limits_title),
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      items(ExpenseCategory.entries, key = { it.name }) { category ->
        val spentCents = uiState.monthCategorySpendMap[category] ?: 0L
        val limitCents = uiState.categoryBudgets[category]
        CategoryBudgetRow(
          category = category,
          spentCents = spentCents,
          limitCents = limitCents,
          onClick = { onEditCategoryBudget(category) },
        )
      }
    }
  }
}

@Composable
private fun CategoryBudgetRow(
  category: ExpenseCategory,
  spentCents: Long,
  limitCents: Long?,
  onClick: () -> Unit,
) {
  val ratio =
    if (limitCents != null && limitCents > 0L) (spentCents.toFloat() / limitCents.toFloat()) else 0f
  val statusColor =
    when {
      limitCents == null -> MaterialTheme.colorScheme.onSurfaceVariant
      ratio >= 1f -> OverBudgetCoral
      ratio >= 0.8f -> WarningAmber
      else -> PositiveEmerald
    }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("budget_category_${category.name}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(category.color.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = category.icon,
            contentDescription = category.label,
            tint = category.color,
            modifier = Modifier.size(20.dp),
          )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(text = category.label, style = MaterialTheme.typography.titleMedium)
          Text(
            text = "${DateUtils.formatCurrency(spentCents)} spent this month",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Text(
          text =
            if (limitCents != null && limitCents > 0L)
              DateUtils.formatCurrency(limitCents, false)
            else stringResource(R.string.budget_no_limit),
          style =
            if (limitCents != null) MoneyAmountStyle
            else MaterialTheme.typography.labelMedium,
          color = statusColor,
        )
      }

      if (limitCents != null && limitCents > 0L) {
        LinearProgressIndicator(
          progress = { ratio.coerceIn(0f, 1f) },
          color = statusColor,
          trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          strokeCap = StrokeCap.Round,
          modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
        )
      }
    }
  }
}
