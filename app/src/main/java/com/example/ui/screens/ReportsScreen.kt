package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DateUtils
import com.example.model.ExpenseCategory
import com.example.ui.LedgerlyUiState
import com.example.ui.ReportPeriod
import com.example.ui.components.BudgetVarianceList
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DailySpendingBarChart
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun ReportsScreen(
  uiState: LedgerlyUiState,
  onSelectPeriod: (ReportPeriod) -> Unit,
  onShiftMonth: (Int) -> Unit,
  onEditCategoryBudget: (ExpenseCategory) -> Unit,
  onAddExpense: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item(key = "reports_header") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.reports_title),
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = stringResource(R.string.reports_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "period_selector") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          val periods =
            listOf(
              ReportPeriod.SEVEN_DAYS to stringResource(R.string.period_week),
              ReportPeriod.MONTH to stringResource(R.string.period_month),
              ReportPeriod.THIRTY_DAYS to stringResource(R.string.period_30_days),
            )
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            periods.forEachIndexed { index, (period, label) ->
              SegmentedButton(
                selected = uiState.reportPeriod == period,
                onClick = { onSelectPeriod(period) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = periods.size),
                modifier = Modifier.testTag("report_period_${period.name}"),
              ) {
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }

          if (uiState.reportPeriod == ReportPeriod.MONTH) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(onClick = { onShiftMonth(-1) }) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.action_prev_month),
                  )
                }
                Text(
                  text = DateUtils.formatMonthTitle(uiState.activeMonthKey),
                  style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = { onShiftMonth(1) }) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.action_next_month),
                  )
                }
              }
            }
          }
        }
      }

      if (uiState.reportTotalCents == 0L && uiState.reportBudgetComparisons.isEmpty()) {
        item(key = "reports_empty") { ReportsEmptyCard(onAddExpense = onAddExpense) }
      } else {
        // KPI Insight Cards 2x2
        item(key = "kpi_grid") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              KpiMetricTile(
                label = stringResource(R.string.insight_avg_daily),
                value = DateUtils.formatCurrency(uiState.reportAvgDailyCents),
                subtitle = "Total: ${DateUtils.formatCurrency(uiState.reportTotalCents)}",
                modifier = Modifier.weight(1f),
              )
              val peak = uiState.reportPeakDay
              KpiMetricTile(
                label = stringResource(R.string.insight_peak_day),
                value = if (peak != null) DateUtils.formatCurrency(peak.totalCents) else "—",
                subtitle =
                  if (peak != null) DateUtils.formatFriendlyDate(peak.dateKey) else "No entries",
                modifier = Modifier.weight(1f),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              val topCat = uiState.reportCategorySlices.firstOrNull()
              KpiMetricTile(
                label = stringResource(R.string.insight_top_category),
                value = topCat?.category?.shortLabel ?: "—",
                subtitle =
                  if (topCat != null)
                    "${DateUtils.formatCurrency(topCat.spentCents)} (${(topCat.percentage * 100f).toInt()}%)"
                  else "No entries",
                modifier = Modifier.weight(1f),
              )
              KpiMetricTile(
                label = stringResource(R.string.insight_runway),
                value = DateUtils.formatCurrency(uiState.safePerDayRemainingCents, false),
                subtitle = "Monthly cap: ${DateUtils.formatCurrency(uiState.monthlyCapCents, false)}",
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // Daily Spending Bar Chart Card
        item(key = "daily_trend_chart") {
          ReportChartCard(
            title = stringResource(R.string.chart_daily_trend_title),
            subtitle = stringResource(R.string.chart_tap_bar_hint),
          ) {
            DailySpendingBarChart(
              bars = uiState.reportDailyBars,
              dailyTargetCents = uiState.reportDailyTargetCents,
            )
          }
        }

        // Category Donut Chart Card
        if (uiState.reportCategorySlices.isNotEmpty()) {
          item(key = "category_donut_chart") {
            ReportChartCard(
              title = stringResource(R.string.chart_category_mix_title),
              subtitle = stringResource(R.string.chart_category_tap_hint),
            ) {
              CategoryDonutChart(
                slices = uiState.reportCategorySlices,
                totalCents = uiState.reportTotalCents,
              )
            }
          }
        }

        // Budget vs. Actual Card
        if (uiState.reportBudgetComparisons.isNotEmpty()) {
          item(key = "budget_vs_actual") {
            ReportChartCard(
              title = stringResource(R.string.chart_budget_vs_actual_title),
              subtitle = DateUtils.formatMonthTitle(uiState.activeMonthKey),
            ) {
              BudgetVarianceList(
                comparisons = uiState.reportBudgetComparisons,
                onEditCategoryBudget = onEditCategoryBudget,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun KpiMetricTile(
  label: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ReportChartCard(
  title: String,
  subtitle: String,
  content: @Composable () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      content()
    }
  }
}

@Composable
private fun ReportsEmptyCard(onAddExpense: () -> Unit) {
  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("reports_empty_state"),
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
        text = stringResource(R.string.reports_empty_title),
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text = stringResource(R.string.reports_empty_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(
        onClick = onAddExpense,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.action_add_expense))
      }
    }
  }
}
