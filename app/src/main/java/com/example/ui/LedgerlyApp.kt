package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.ExpenseEntity
import com.example.model.ExpenseCategory
import com.example.ui.components.CategoryBudgetDialog
import com.example.ui.components.ExpenseEditorSheet
import com.example.ui.components.MonthlyCapDialog
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.DailyScreen
import com.example.ui.screens.ReportsScreen

@Composable
fun LedgerlyApp(
  viewModel: LedgerlyViewModel = viewModel(factory = LedgerlyViewModel.Factory),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current

  var currentTabName by rememberSaveable { mutableStateOf(AppTab.DAILY.name) }
  val currentTab = AppTab.valueOf(currentTabName)

  var showExpenseSheet by rememberSaveable { mutableStateOf(false) }
  var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
  var showMonthlyCapDialog by rememberSaveable { mutableStateOf(false) }
  var editingCategoryBudget by remember { mutableStateOf<ExpenseCategory?>(null) }

  // Handle back press on secondary tabs by returning to Daily tab
  BackHandler(enabled = currentTab != AppTab.DAILY) {
    currentTabName = AppTab.DAILY.name
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is UiEvent.ExpenseDeleted -> {
          val result =
            snackbarHostState.showSnackbar(
              message = context.getString(R.string.expense_deleted_msg),
              actionLabel = context.getString(R.string.action_undo),
              duration = SnackbarDuration.Short,
            )
          if (result == SnackbarResult.ActionPerformed) {
            viewModel.restoreExpense(event.expense)
          }
        }
      }
    }
  }

  val navItems =
    listOf(
      Triple(
        AppTab.DAILY,
        stringResource(R.string.nav_daily),
        Pair(Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
      ),
      Triple(
        AppTab.REPORTS,
        stringResource(R.string.nav_reports),
        Pair(Icons.Rounded.DonutLarge, Icons.Outlined.DonutLarge),
      ),
      Triple(
        AppTab.BUDGETS,
        stringResource(R.string.nav_budgets),
        Pair(Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
      ),
    )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      floatingActionButton = {
        if (currentTab != AppTab.BUDGETS) {
          ExtendedFloatingActionButton(
            onClick = {
              editingExpense = null
              showExpenseSheet = true
            },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.action_add_expense)) },
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.testTag("add_expense_fab"),
          )
        } else {
          FloatingActionButton(
            onClick = {
              editingExpense = null
              showExpenseSheet = true
            },
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.testTag("add_expense_fab_compact"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = stringResource(R.string.action_add_expense),
            )
          }
        }
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            navItems.forEach { (tab, label, icons) ->
              val selected = tab == currentTab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTabName = tab.name },
                icon = {
                  Icon(
                    imageVector = if (selected) icons.first else icons.second,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("nav_${tab.name}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            navItems.forEach { (tab, label, icons) ->
              val selected = tab == currentTab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTabName = tab.name },
                icon = {
                  Icon(
                    imageVector = if (selected) icons.first else icons.second,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("rail_${tab.name}"),
              )
            }
          }
        }

        when (currentTab) {
          AppTab.DAILY ->
            DailyScreen(
              uiState = uiState,
              onAddExpense = {
                editingExpense = null
                showExpenseSheet = true
              },
              onEditExpense = { expense ->
                editingExpense = expense
                showExpenseSheet = true
              },
              onDeleteExpense = { expense -> viewModel.deleteExpense(expense) },
              onSelectDate = viewModel::selectDate,
              onChangeFilterMode = viewModel::setDailyFilterMode,
              onShiftMonth = viewModel::shiftMonth,
              onSearchQueryChange = viewModel::updateSearchQuery,
              modifier = Modifier.weight(1f),
            )

          AppTab.REPORTS ->
            ReportsScreen(
              uiState = uiState,
              onSelectPeriod = viewModel::setReportPeriod,
              onShiftMonth = viewModel::shiftMonth,
              onEditCategoryBudget = { category -> editingCategoryBudget = category },
              onAddExpense = {
                editingExpense = null
                showExpenseSheet = true
              },
              modifier = Modifier.weight(1f),
            )

          AppTab.BUDGETS ->
            BudgetsScreen(
              uiState = uiState,
              onEditMonthlyCap = { showMonthlyCapDialog = true },
              onEditCategoryBudget = { category -> editingCategoryBudget = category },
              modifier = Modifier.weight(1f),
            )
        }
      }
    }
  }

  if (showExpenseSheet) {
    ExpenseEditorSheet(
      existingExpense = editingExpense,
      initialDateKey = uiState.selectedDateKey,
      onDismiss = {
        showExpenseSheet = false
        editingExpense = null
      },
      onSave = { id, title, amountCents, category, paymentMethod, dateKey, note, createdAtMillis ->
        viewModel.saveExpense(
          id = id,
          title = title,
          amountCents = amountCents,
          category = category,
          paymentMethod = paymentMethod,
          dateKey = dateKey,
          note = note,
          createdAtMillis = createdAtMillis,
        )
        showExpenseSheet = false
        editingExpense = null
      },
    )
  }

  if (showMonthlyCapDialog) {
    MonthlyCapDialog(
      currentCapCents = uiState.monthlyCapCents,
      onDismiss = { showMonthlyCapDialog = false },
      onSave = { newCap ->
        viewModel.updateMonthlyCap(newCap)
        showMonthlyCapDialog = false
      },
    )
  }

  val catToEdit = editingCategoryBudget
  if (catToEdit != null) {
    CategoryBudgetDialog(
      category = catToEdit,
      currentLimitCents = uiState.categoryBudgets[catToEdit],
      onDismiss = { editingCategoryBudget = null },
      onSave = { newLimit ->
        viewModel.updateCategoryBudget(catToEdit, newLimit)
        editingCategoryBudget = null
      },
    )
  }
}
