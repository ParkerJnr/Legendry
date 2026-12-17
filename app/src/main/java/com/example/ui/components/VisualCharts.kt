package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DateUtils
import com.example.ui.CategorySpendSlice
import com.example.ui.DailyDaySummary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MoneyAmountStyle
import com.example.ui.theme.OverBudgetCoral
import com.example.ui.theme.PositiveEmerald
import com.example.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun DailySpendingBarChart(
  bars: List<DailyDaySummary>,
  dailyTargetCents: Long,
  modifier: Modifier = Modifier,
) {
  if (bars.isEmpty()) return

  var selectedIndex by remember(bars) {
    mutableIntStateOf(
      bars.indexOfLast { it.totalCents > 0L }.takeIf { it >= 0 } ?: (bars.lastIndex)
    )
  }

  val revealProgress = remember { Animatable(0f) }
  LaunchedEffect(bars) {
    revealProgress.snapTo(0f)
    revealProgress.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
  }

  val maxBarCents = bars.maxOfOrNull { it.totalCents } ?: 0L
  val chartCeilingCents = max(maxBarCents, dailyTargetCents).coerceAtLeast(100L)

  val withinColor = MaterialTheme.colorScheme.primary
  val overColor = OverBudgetCoral
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val targetLineColor = MaterialTheme.colorScheme.tertiary
  val selectedBorderColor = MaterialTheme.colorScheme.onSurface

  val selectedDay = bars.getOrNull(selectedIndex)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Selected day readout pill
    if (selectedDay != null) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = DateUtils.formatFriendlyDate(selectedDay.dateKey),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text =
                if (selectedDay.entryCount == 1) stringResource(R.string.tx_count_single)
                else stringResource(R.string.tx_count_format, selectedDay.entryCount),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = DateUtils.formatCurrency(selectedDay.totalCents),
            style = MoneyAmountStyle,
            color =
              if (dailyTargetCents > 0L && selectedDay.totalCents > dailyTargetCents) overColor
              else withinColor,
          )
        }
      }
    }

    // Canvas bar chart
    Box(modifier = Modifier.fillMaxWidth()) {
      Canvas(
        modifier =
          Modifier.fillMaxWidth()
            .height(180.dp)
            .testTag("daily_bar_chart_canvas")
            .pointerInput(bars) {
              detectTapGestures { offset ->
                if (bars.isEmpty()) return@detectTapGestures
                val slotWidth = size.width.toFloat() / bars.size.toFloat()
                val tapped = (offset.x / slotWidth).toInt().coerceIn(0, bars.lastIndex)
                selectedIndex = tapped
              }
            }
      ) {
        val w = size.width
        val h = size.height
        val topPad = 10.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val chartHeight = (h - topPad - bottomPad).coerceAtLeast(1f)
        val count = bars.size
        val slotWidth = w / count.toFloat()
        val barWidth = (slotWidth * 0.62f).coerceIn(4.dp.toPx(), 28.dp.toPx())

        // Baseline
        drawLine(
          color = trackColor,
          start = Offset(0f, topPad + chartHeight),
          end = Offset(w, topPad + chartHeight),
          strokeWidth = 1.dp.toPx(),
        )

        // Bars
        bars.forEachIndexed { index, item ->
          val left = index * slotWidth + (slotWidth - barWidth) / 2f
          // Background subtle slot track
          drawRoundRect(
            color = trackColor.copy(alpha = 0.45f),
            topLeft = Offset(left, topPad),
            size = Size(barWidth, chartHeight),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
          )

          val ratio = (item.totalCents.toFloat() / chartCeilingCents.toFloat()).coerceIn(0f, 1f)
          val rawHeight = chartHeight * ratio * revealProgress.value
          if (item.totalCents > 0L) {
            val barHeight = rawHeight.coerceAtLeast(4.dp.toPx())
            val barTop = topPad + chartHeight - barHeight
            val barColor =
              if (dailyTargetCents > 0L && item.totalCents > dailyTargetCents) overColor
              else withinColor
            drawRoundRect(
              color = if (index == selectedIndex) barColor else barColor.copy(alpha = 0.78f),
              topLeft = Offset(left, barTop),
              size = Size(barWidth, barHeight),
              cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
            if (index == selectedIndex) {
              drawRoundRect(
                color = selectedBorderColor,
                topLeft = Offset(left, barTop),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                style = Stroke(width = 1.5.dp.toPx()),
              )
            }
          } else if (index == selectedIndex) {
            drawRoundRect(
              color = selectedBorderColor.copy(alpha = 0.4f),
              topLeft = Offset(left, topPad + chartHeight - 4.dp.toPx()),
              size = Size(barWidth, 4.dp.toPx()),
              cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
          }
        }

        // Daily Target dashed horizontal line
        if (dailyTargetCents > 0L) {
          val targetRatio =
            (dailyTargetCents.toFloat() / chartCeilingCents.toFloat()).coerceIn(0f, 1f)
          val targetY = topPad + chartHeight - (chartHeight * targetRatio)
          drawLine(
            color = targetLineColor,
            start = Offset(0f, targetY),
            end = Offset(w, targetY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
          )
        }
      }
    }

    // X-axis edge & middle labels
    val labelIndices =
      when {
        bars.size <= 7 -> bars.indices.toList()
        else -> listOf(0, bars.size / 3, (bars.size * 2) / 3, bars.lastIndex).distinct()
      }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      labelIndices.forEach { idx ->
        Text(
          text =
            if (bars.size <= 7) bars[idx].shortLabel
            else DateUtils.formatMonthDay(bars[idx].dateKey),
          style = MaterialTheme.typography.labelSmall,
          color =
            if (idx == selectedIndex) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Legend row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LegendDot(color = withinColor, label = stringResource(R.string.chart_within_target))
      LegendDot(color = overColor, label = stringResource(R.string.chart_over_target))
      if (dailyTargetCents > 0L) {
        LegendDot(
          color = targetLineColor,
          label =
            "${stringResource(R.string.chart_daily_target_legend)} (${DateUtils.formatCompactCurrency(dailyTargetCents)})",
        )
      }
    }
  }
}

@Composable
fun CategoryDonutChart(
  slices: List<CategorySpendSlice>,
  totalCents: Long,
  modifier: Modifier = Modifier,
) {
  if (slices.isEmpty() || totalCents <= 0L) return

  var selectedIndex by remember(slices) { mutableIntStateOf(0) }
  val sweepProgress = remember { Animatable(0f) }
  LaunchedEffect(slices) {
    sweepProgress.snapTo(0f)
    sweepProgress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
  }

  val selectedSlice = slices.getOrNull(selectedIndex) ?: slices.first()
  val ringTrack = MaterialTheme.colorScheme.surfaceContainerHigh

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Box(
      modifier = Modifier.fillMaxWidth().height(210.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(
        modifier =
          Modifier.size(196.dp)
            .testTag("category_donut_canvas")
            .pointerInput(slices) {
              detectTapGestures { offset ->
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dx = offset.x - cx
                val dy = offset.y - cy
                val radius = hypot(dx, dy)
                val outerR = minOf(size.width, size.height) / 2f
                val innerR = outerR * 0.45f
                if (radius in innerR..outerR) {
                  var angle = (atan2(dy, dx) * 180f / PI.toFloat()) + 90f
                  if (angle < 0f) angle += 360f
                  var running = 0f
                  for (i in slices.indices) {
                    val sweep = slices[i].percentage * 360f
                    if (angle >= running && angle <= running + sweep) {
                      selectedIndex = i
                      break
                    }
                    running += sweep
                  }
                }
              }
            }
      ) {
        val strokeWidth = 26.dp.toPx()
        val inset = strokeWidth / 2f + 4.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        drawArc(
          color = ringTrack,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth),
        )

        var startAngle = -90f
        val gapDegrees = if (slices.size > 1) 2.5f else 0f
        slices.forEachIndexed { index, slice ->
          val fullSweep = slice.percentage * 360f * sweepProgress.value
          val drawSweep = (fullSweep - gapDegrees).coerceAtLeast(1.5f)
          val isSelected = index == selectedIndex
          drawArc(
            color = slice.category.color,
            startAngle = startAngle,
            sweepAngle = drawSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style =
              Stroke(
                width = if (isSelected) strokeWidth + 5.dp.toPx() else strokeWidth,
                cap = StrokeCap.Butt,
              ),
          )
          startAngle += fullSweep
        }
      }

      // Center summary readout
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 24.dp),
      ) {
        Text(
          text = selectedSlice.category.shortLabel,
          style = MaterialTheme.typography.labelLarge,
          color = selectedSlice.category.color,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = DateUtils.formatCurrency(selectedSlice.spentCents),
          style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${(selectedSlice.percentage * 100f).toInt()}% of total",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Interactive category legend rows
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      slices.forEachIndexed { index, slice ->
        val isSelected = index == selectedIndex
        Surface(
          shape = RoundedCornerShape(14.dp),
          color =
            if (isSelected) slice.category.color.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surfaceContainerLow,
          border =
            if (isSelected) BorderStroke(1.dp, slice.category.color.copy(alpha = 0.6f)) else null,
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { selectedIndex = index }
              .testTag("donut_legend_${slice.category.name}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(12.dp).clip(CircleShape).background(slice.category.color)
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = slice.category.label,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${(slice.percentage * 100f).toInt()}%",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Text(
              text = DateUtils.formatCurrency(slice.spentCents),
              style = MoneyAmountStyle,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
fun BudgetVarianceList(
  comparisons: List<CategorySpendSlice>,
  onEditCategoryBudget: (com.example.model.ExpenseCategory) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    comparisons.forEach { item ->
      val limit = item.budgetCents
      val ratio =
        if (limit != null && limit > 0L) (item.spentCents.toFloat() / limit.toFloat()) else 0f
      val statusColor =
        when {
          limit == null -> item.category.color
          ratio >= 1f -> OverBudgetCoral
          ratio >= 0.8f -> WarningAmber
          else -> PositiveEmerald
        }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onEditCategoryBudget(item.category) }
            .testTag("variance_row_${item.category.name}"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = item.category.icon,
                contentDescription = null,
                tint = item.category.color,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = item.category.label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            if (limit != null && limit > 0L) {
              val diff = limit - item.spentCents
              Text(
                text =
                  if (diff >= 0L)
                    stringResource(
                      R.string.budget_left_label,
                      DateUtils.formatCurrency(diff, false),
                    )
                  else
                    stringResource(
                      R.string.budget_over_label,
                      DateUtils.formatCurrency(-diff, false),
                    ),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = statusColor,
                fontWeight = FontWeight.SemiBold,
              )
            } else {
              Text(
                text = stringResource(R.string.budget_no_limit),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (limit != null && limit > 0L) {
            LinearProgressIndicator(
              progress = { ratio.coerceIn(0f, 1f) },
              color = statusColor,
              trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              strokeCap = StrokeCap.Round,
              modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${DateUtils.formatCurrency(item.spentCents)} spent",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  "${(ratio * 100f).toInt()}% of ${DateUtils.formatCurrency(limit, false)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            Text(
              text = "${DateUtils.formatCurrency(item.spentCents)} spent • Tap to set limit",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
