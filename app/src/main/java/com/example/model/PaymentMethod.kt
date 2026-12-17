package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.ui.graphics.vector.ImageVector

enum class PaymentMethod(
  val label: String,
  val icon: ImageVector,
) {
  CARD("Card", Icons.Rounded.CreditCard),
  CASH("Cash", Icons.Rounded.Payments),
  TRANSFER("Transfer", Icons.Rounded.AccountBalance);

  companion object {
    fun fromName(name: String): PaymentMethod =
      entries.firstOrNull { it.name == name } ?: CARD
  }
}
