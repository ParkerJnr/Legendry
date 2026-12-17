package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpenseEntity
import com.example.model.DateUtils
import com.example.ui.DailyDaySummary
import com.example.ui.DailyFilterMode
import com.example.ui.DayExpenseGroup
import com.example.ui.LedgerlyUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MoneyAmountStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.OverBudgetCoral

@Composable
fun DailyScreen(
  uiState: LedgerlyUiState,
  onAddExpense: () -> Unit,
  onEditExpense: (ExpenseEntity) -> Unit,
  onDeleteExpense: (ExpenseEntity) -> Unit,
  onSelectDate: (String) -> Unit,
  onChangeFilterMode: (DailyFilterMode) -> Unit,
  onShiftMonth: (Int) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchVisible by rememberSaveable { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top header with Month Stepper & Search toggle
      item(key = "header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = stringResource(R.string.daily_local_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onShiftMonth(-1) },
              modifier = Modifier.testTag("prev_month_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.action_prev_month),
              )
            }
            Text(
              text = DateUtils.formatShortMonthTitle(uiState.activeMonthKey),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            IconButton(
              onClick = { onShiftMonth(1) },
              modifier = Modifier.testTag("next_month_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.action_next_month),
              )
            }
            IconButton(
              onClick = {
                if (searchVisible) {
                  onSearchQueryChange("")
                }
                searchVisible = !searchVisible
              },
              modifier = Modifier.testTag("toggle_search_button"),
            ) {
              Icon(
                imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription =
                  stringResource(
                    if (searchVisible) R.string.action_close_search else R.string.action_search
                  ),
              )
            }
          }
        }
      }

      // Expandable Search Bar
      item(key = "search_bar") {
        AnimatedVisibility(visible = searchVisible) {
          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(stringResource(R.string.daily_search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (uiState.searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_clear),
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("daily_search_input"),
          )
        }
      }

      // Hero Today / Month Pace Card
      item(key = "hero_card") { DailyHeroCard(uiState = uiState) }

      // 7-day quick strip
      item(key = "day_strip") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = uiState.dailyFilterMode == DailyFilterMode.ALL_MONTH,
              onClick = { onChangeFilterMode(DailyFilterMode.ALL_MONTH) },
              label = { Text(stringResource(R.string.daily_filter_all_month)) },
              modifier = Modifier.height(48.dp).testTag("filter_all_month"),
            )
            FilterChip(
              selected = uiState.dailyFilterMode == DailyFilterMode.SELECTED_DAY,
              onClick = { onChangeFilterMode(DailyFilterMode.SELECTED_DAY) },
              label = {
                Text(
                  text = DateUtils.formatFriendlyDate(uiState.selectedDateKey),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.height(48.dp).testTag("filter_selected_day"),
            )
          }

          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            items(uiState.recentDayStrip, key = { it.dateKey }) { daySummary ->
              DayStripPill(
                summary = daySummary,
                isSelected =
                  uiState.dailyFilterMode == DailyFilterMode.SELECTED_DAY &&
                    daySummary.dateKey == uiState.selectedDateKey,
                dailyTargetCents = uiState.dailyAllowanceCents,
                onClick = { onSelectDate(daySummary.dateKey) },
              )
            }
          }
        }
      }

      // Empty state or Grouped daily expenses
      if (uiState.groupedDailyExpenses.isEmpty()) {
        item(key = "empty_state") {
          DailyEmptyStateCard(
            isDayFiltered = uiState.dailyFilterMode == DailyFilterMode.SELECTED_DAY,
            onAddExpense = onAddExpense,
          )
        }
      } else {
        uiState.groupedDailyExpenses.forEach { group ->
          item(key = "group_header_${group.dateKey}") { DayGroupHeader(group = group) }
          items(group.expenses, key = { it.id }) { expense ->
            ExpenseRowCard(
              expense = expense,
              onClick = { onEditExpense(expense) },
              onDelete = { onDeleteExpense(expense) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DailyHeroCard(uiState: LedgerlyUiState) {
  val monthCap = uiState.monthlyCapCents.coerceAtLeast(1L)
  val monthRatio = (uiState.monthSpentCents.toFloat() / monthCap.toFloat()).coerceIn(0f, 1f)
  val isOverMonth = uiState.monthSpentCents > uiState.monthlyCapCents
  val remainingCents = uiState.monthlyCapCents - uiState.monthSpentCents

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("daily_hero_card"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors =
                listOf(
                  MaterialTheme.colorScheme.primary,
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.86f),
                )
            )
          )
          .padding(20.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.daily_today_spent),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
            )
            Text(
              text = DateUtils.formatCurrency(uiState.todaySpentCents),
              style = MoneyHeroStyle,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.End,
            ) {
              Text(
                text = stringResource(R.string.daily_allowance_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
              )
              Text(
                text = "${DateUtils.formatCurrency(uiState.dailyAllowanceCents, false)}/day",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onPrimary,
              )
            }
          }
        }

        LinearProgressIndicator(
          progress = { monthRatio },
          color =
            if (isOverMonth) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.onPrimary,
          trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
          strokeCap = StrokeCap.Round,
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.daily_month_spent),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
            )
            Text(
              text =
                "${DateUtils.formatCurrency(uiState.monthSpentCents)} / ${DateUtils.formatCurrency(uiState.monthlyCapCents, false)}",
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
              color = MaterialTheme.colorScheme.onPrimary,
            )
          }

          Column(horizontalAlignment = Alignment.End) {
            Text(
              text =
                stringResource(
                  if (isOverMonth) R.string.daily_over_month else R.string.daily_remaining_month
                ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
            )
            Text(
              text = DateUtils.formatCurrency(kotlin.math.abs(remainingCents)),
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
              color =
                if (isOverMonth) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.onPrimary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DayStripPill(
  summary: DailyDaySummary,
  isSelected: Boolean,
  dailyTargetCents: Long,
  onClick: () -> Unit,
) {
  val isOverDay = dailyTargetCents > 0L && summary.totalCents > dailyTargetCents
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color =
      if (isSelected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.width(64.dp).height(76.dp).testTag("day_pill_${summary.dateKey}"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = summary.shortLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = summary.dayNumber,
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
        color =
          if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text =
          if (summary.totalCents > 0L) DateUtils.formatCompactCurrency(summary.totalCents)
          else "—",
        style = MaterialTheme.typography.labelSmall,
        color =
          when {
            summary.totalCents == 0L -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            isOverDay -> OverBudgetCoral
            else -> MaterialTheme.colorScheme.primary
          },
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun DayGroupHeader(group: DayExpenseGroup) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = group.friendlyDate,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text =
          if (group.expenses.size == 1) stringResource(R.string.tx_count_single)
          else stringResource(R.string.tx_count_format, group.expenses.size),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = DateUtils.formatCurrency(group.totalCents),
      style = MoneyAmountStyle,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun ExpenseRowCard(
  expense: ExpenseEntity,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  val category = expense.category
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("expense_card_${expense.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(category.color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = category.icon,
          contentDescription = category.label,
          tint = category.color,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = expense.title,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = category.shortLabel,
            style = MaterialTheme.typography.bodySmall,
            color = category.color,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "• ${expense.paymentMethod.label}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (expense.note.isNotBlank()) {
            Text(
              text = "• ${expense.note}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Spacer(Modifier.width(8.dp))

      Text(
        text = "-${DateUtils.formatCurrency(expense.amountCents)}",
        style = MoneyAmountStyle,
        color = MaterialTheme.colorScheme.onSurface,
      )

      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("delete_expense_${expense.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.action_delete),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun DailyEmptyStateCard(
  isDayFiltered: Boolean,
  onAddExpense: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("daily_empty_state"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_ledger),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(18.dp)),
      )
      Text(
        text =
          stringResource(
            if (isDayFiltered) R.string.daily_empty_day_title else R.string.daily_empty_title
          ),
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text =
          stringResource(
            if (isDayFiltered) R.string.daily_empty_day_body else R.string.daily_empty_body
          ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(
        onClick = onAddExpense,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("empty_add_expense_button"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.action_add_expense))
      }
    }
  }
}
