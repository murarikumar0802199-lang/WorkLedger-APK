package com.example.data

/**
 * Single centralized configuration slot for currency defaults and optional future monetization.
 */
object AppConfig {
  const val APP_NAME = "WorkLedger"
  const val BACKUP_SCHEMA_VERSION = 1

  // Default currency — easily changed in one place
  const val DEFAULT_CURRENCY_CODE = "INR"
  const val DEFAULT_CURRENCY_SYMBOL = "₹"
  const val DEFAULT_WORK_HOURS_PER_DAY = 8.0

  // Future Ad Slot configuration (disabled by default during testing)
  const val AD_SLOT_ENABLED = false
  const val ADMOB_BANNER_UNIT_ID = "YOUR_ADMOB_BANNER_UNIT_ID"

  data class CurrencyOption(val code: String, val symbol: String, val label: String)

  val SUPPORTED_CURRENCIES = listOf(
    CurrencyOption("INR", "₹", "Indian Rupee (INR)"),
    CurrencyOption("USD", "$", "US Dollar (USD)"),
    CurrencyOption("EUR", "€", "Euro (EUR)"),
    CurrencyOption("GBP", "£", "British Pound (GBP)"),
    CurrencyOption("AED", "د.إ", "UAE Dirham (AED)"),
    CurrencyOption("SAR", "﷼", "Saudi Riyal (SAR)"),
    CurrencyOption("CAD", "C$", "Canadian Dollar (CAD)"),
    CurrencyOption("AUD", "A$", "Australian Dollar (AUD)"),
  )

  val INCOME_CATEGORIES = listOf(
    "Salary",
    "Freelance",
    "Bonus",
    "Overtime Pay",
    "Refund",
    "Business",
    "Other",
  )

  val EXPENSE_CATEGORIES = listOf(
    "Food",
    "Travel",
    "Bills",
    "Rent",
    "Shopping",
    "Health",
    "Family",
    "Recharge",
    "Other",
  )
}
