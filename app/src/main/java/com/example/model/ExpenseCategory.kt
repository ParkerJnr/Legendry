package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ExpenseCategory(
  val label: String,
  val shortLabel: String,
  val icon: ImageVector,
  val color: Color,
  val containerTint: Color,
) {
  FOOD(
    label = "Food & Dining",
    shortLabel = "Dining",
    icon = Icons.Rounded.Restaurant,
    color = Color(0xFFD96B38),
    containerTint = Color(0xFFFBE7DC),
  ),
  GROCERIES(
    label = "Groceries",
    shortLabel = "Groceries",
    icon = Icons.Rounded.ShoppingCart,
    color = Color(0xFF0F5C4D),
    containerTint = Color(0xFFDDF0EB),
  ),
  COFFEE(
    label = "Coffee & Snacks",
    shortLabel = "Coffee",
    icon = Icons.Rounded.LocalCafe,
    color = Color(0xFF8C583A),
    containerTint = Color(0xFFF2E5DC),
  ),
  TRANSPORT(
    label = "Transport",
    shortLabel = "Transit",
    icon = Icons.Rounded.DirectionsCar,
    color = Color(0xFF2B6CB0),
    containerTint = Color(0xFFDDEBF8),
  ),
  BILLS(
    label = "Housing & Bills",
    shortLabel = "Bills",
    icon = Icons.Rounded.Home,
    color = Color(0xFF5B4B8A),
    containerTint = Color(0xFFE9E4F5),
  ),
  SHOPPING(
    label = "Shopping",
    shortLabel = "Shopping",
    icon = Icons.Rounded.ShoppingBag,
    color = Color(0xFFC44D6D),
    containerTint = Color(0xFFF9E1E8),
  ),
  HEALTH(
    label = "Health & Wellness",
    shortLabel = "Health",
    icon = Icons.Rounded.MedicalServices,
    color = Color(0xFF1F8A70),
    containerTint = Color(0xFFDDF3EC),
  ),
  LEISURE(
    label = "Entertainment",
    shortLabel = "Leisure",
    icon = Icons.Rounded.Theaters,
    color = Color(0xFFB7791F),
    containerTint = Color(0xFFF7ECD9),
  ),
  OTHER(
    label = "Other",
    shortLabel = "Other",
    icon = Icons.Rounded.MoreHoriz,
    color = Color(0xFF5A6562),
    containerTint = Color(0xFFE7EAE8),
  );

  companion object {
    fun fromName(name: String): ExpenseCategory =
      entries.firstOrNull { it.name == name } ?: OTHER
  }
}
