package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Attractions
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Train
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object FormatUtils {

    val STANDARD_CATEGORIES = listOf(
        "Transportation",
        "Train tickets",
        "Bus tickets",
        "Flights",
        "Taxi and local transport",
        "Fuel",
        "Hotel and accommodation",
        "Food and restaurants",
        "Snacks and beverages",
        "Shopping",
        "Sightseeing and activities",
        "Entry tickets",
        "Guide charges",
        "Medical expenses",
        "Miscellaneous"
    )

    fun formatCurrency(
        amount: Double,
        symbol: String = "₹",
        useIndianFormat: Boolean = true
    ): String {
        val isNegative = amount < 0
        val absVal = abs(amount)

        val formattedNumber = if (useIndianFormat && symbol == "₹") {
            formatIndianNumber(absVal)
        } else {
            val df = DecimalFormat("#,##0.##")
            df.format(absVal)
        }

        return if (isNegative) "-$symbol$formattedNumber" else "$symbol$formattedNumber"
    }

    private fun formatIndianNumber(amount: Double): String {
        val wholePart = amount.toLong()
        val frac = ((amount - wholePart) * 100).roundToLong()

        val wholeStr = wholePart.toString()
        val result = if (wholeStr.length <= 3) {
            wholeStr
        } else {
            val lastThree = wholeStr.substring(wholeStr.length - 3)
            val rest = wholeStr.substring(0, wholeStr.length - 3)
            val sb = StringBuilder()
            var count = 0
            for (i in rest.length - 1 downTo 0) {
                sb.append(rest[i])
                count++
                if (count == 2 && i != 0) {
                    sb.append(',')
                    count = 0
                }
            }
            sb.reverse().append(',').append(lastThree).toString()
        }

        return if (frac > 0) {
            val fracStr = if (frac < 10) "0$frac" else "$frac"
            "$result.$fracStr"
        } else {
            result
        }
    }

    fun formatDate(epochMillis: Long, pattern: String = "dd MMM yyyy"): String {
        return try {
            val sdf = SimpleDateFormat(pattern, Locale.getDefault())
            sdf.format(Date(epochMillis))
        } catch (e: Exception) {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(epochMillis))
        }
    }

    fun formatRelativeDate(epochMillis: Long): String {
        val cal = Calendar.getInstance()
        val now = cal.timeInMillis

        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis

        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayStart = cal.timeInMillis

        return when {
            epochMillis >= todayStart && epochMillis < todayStart + 86400000 -> "Today"
            epochMillis >= yesterdayStart && epochMillis < todayStart -> "Yesterday"
            else -> formatDate(epochMillis, "dd MMM yyyy")
        }
    }

    fun getCategoryColor(category: String): Color {
        return when (category.lowercase()) {
            "transportation", "train tickets", "bus tickets", "flights" -> Color(0xFF2563EB)
            "taxi and local transport" -> Color(0xFF0284C7)
            "fuel" -> Color(0xFFD97706)
            "hotel and accommodation" -> Color(0xFF7C3AED)
            "food and restaurants" -> Color(0xFFEA580C)
            "snacks and beverages" -> Color(0xFFDB2777)
            "shopping" -> Color(0xFFE11D48)
            "sightseeing and activities", "activities" -> Color(0xFF0D9488)
            "entry tickets" -> Color(0xFF059669)
            "guide charges" -> Color(0xFF4F46E5)
            "medical expenses" -> Color(0xFFDC2626)
            else -> Color(0xFF64748B)
        }
    }

    fun getCategoryIcon(category: String): ImageVector {
        return when (category.lowercase()) {
            "transportation" -> Icons.Default.DirectionsCar
            "train tickets" -> Icons.Default.Train
            "bus tickets" -> Icons.Default.DirectionsBus
            "flights" -> Icons.Default.Flight
            "taxi and local transport" -> Icons.Default.LocalTaxi
            "fuel" -> Icons.Default.LocalGasStation
            "hotel and accommodation", "accommodation" -> Icons.Default.Hotel
            "food and restaurants", "food" -> Icons.Default.Restaurant
            "snacks and beverages" -> Icons.Default.LocalCafe
            "shopping" -> Icons.Default.ShoppingBag
            "sightseeing and activities", "activities" -> Icons.Default.Attractions
            "entry tickets" -> Icons.Default.ConfirmationNumber
            "guide charges" -> Icons.Default.PersonSearch
            "medical expenses" -> Icons.Default.MedicalServices
            "miscellaneous" -> Icons.Default.MoreHoriz
            else -> Icons.Default.Category
        }
    }
}
