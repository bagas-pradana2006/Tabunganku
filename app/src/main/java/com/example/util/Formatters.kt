package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*

object Formatters {
    private val indonesianLocale = Locale("id", "ID")

    fun formatRupiah(amount: Long, withPrefix: Boolean = true): String {
        val symbols = DecimalFormatSymbols(indonesianLocale).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val formatter = DecimalFormat("#,###", symbols)
        val formatted = formatter.format(amount)
        return if (withPrefix) "Rp$formatted" else formatted
    }

    fun parseAmount(input: String): Long {
        val digitsOnly = input.replace(Regex("[^0-9]"), "")
        return digitsOnly.toLongOrNull() ?: 0L
    }

    fun getTodayDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun getCurrentTime(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        return sdf.format(Date())
    }

    fun getCurrentYearMonth(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date())
    }

    fun formatIndoDate(dateStr: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = inputFormat.parse(dateStr) ?: return dateStr
            val outputFormat = SimpleDateFormat("d MMMM yyyy", indonesianLocale)
            outputFormat.format(date)
        } catch (e: Exception) {
            dateStr
        }
    }

    fun formatIndoShortDate(dateStr: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = inputFormat.parse(dateStr) ?: return dateStr
            val outputFormat = SimpleDateFormat("dd/MM/yyyy", indonesianLocale)
            outputFormat.format(date)
        } catch (e: Exception) {
            dateStr
        }
    }

    fun formatIndoMonthYear(yearMonth: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM", Locale.US)
            val date = inputFormat.parse(yearMonth) ?: return yearMonth
            val outputFormat = SimpleDateFormat("MMMM yyyy", indonesianLocale)
            outputFormat.format(date)
        } catch (e: Exception) {
            yearMonth
        }
    }

    fun getRelativeDateLabel(dateStr: String): String {
        val today = getTodayDate()
        if (dateStr == today) return "Hari Ini"
        
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterday = sdf.format(cal.time)
            if (dateStr == yesterday) return "Kemarin"
        } catch (e: Exception) {
            // ignore
        }
        return formatIndoDate(dateStr)
    }

    fun getPreviousMonth(yearMonth: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
            val date = sdf.parse(yearMonth) ?: return yearMonth
            val cal = Calendar.getInstance().apply { time = date }
            cal.add(Calendar.MONTH, -1)
            sdf.format(cal.time)
        } catch (e: Exception) {
            yearMonth
        }
    }

    fun getNextMonth(yearMonth: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
            val date = sdf.parse(yearMonth) ?: return yearMonth
            val cal = Calendar.getInstance().apply { time = date }
            cal.add(Calendar.MONTH, 1)
            sdf.format(cal.time)
        } catch (e: Exception) {
            yearMonth
        }
    }

    fun getCurrentWeekStart(): String {
        return getWeekStartForDate(getTodayDate())
    }

    fun getCurrentWeekEnd(): String {
        return getWeekEndForDate(getTodayDate())
    }

    fun getWeekStartForDate(dateStr: String): String {
        return try {
            val date = LocalDate.parse(dateStr)
            val daysSinceSunday = if (date.dayOfWeek == java.time.DayOfWeek.SUNDAY) 0L else date.dayOfWeek.value.toLong()
            date.minusDays(daysSinceSunday).toString()
        } catch (e: Exception) {
            dateStr
        }
    }

    fun getWeekEndForDate(dateStr: String): String {
        return try {
            val date = LocalDate.parse(dateStr)
            val daysSinceSunday = if (date.dayOfWeek == java.time.DayOfWeek.SUNDAY) 0L else date.dayOfWeek.value.toLong()
            val weekStart = date.minusDays(daysSinceSunday)
            weekStart.plusDays(6).toString()
        } catch (e: Exception) {
            dateStr
        }
    }

    fun formatWeekLabel(dateStr: String): String {
        return try {
            val startStr = getWeekStartForDate(dateStr)
            val endStr = getWeekEndForDate(dateStr)
            val startDate = LocalDate.parse(startStr)
            val endDate = LocalDate.parse(endStr)
            
            val startDay = startDate.dayOfMonth
            val startMonth = SimpleDateFormat("MMM", indonesianLocale).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(startStr) ?: Date())
            val endDay = endDate.dayOfMonth
            val endMonth = SimpleDateFormat("MMM yyyy", indonesianLocale).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(endStr) ?: Date())
            
            if (startDate.monthValue == endDate.monthValue && startDate.year == endDate.year) {
                "Minggu, $startDay - $endDay $endMonth"
            } else {
                "Minggu, $startDay $startMonth - $endDay $endMonth"
            }
        } catch (e: Exception) {
            dateStr
        }
    }

    fun formatTimestampToIndo(timestamp: Long): String {
        return try {
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", indonesianLocale)
            sdf.format(Date(timestamp))
        } catch (e: Exception) {
            "-"
        }
    }

    fun formatTimestampToIso(timestamp: Long): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.format(Date(timestamp))
        } catch (e: Exception) {
            ""
        }
    }

    fun parseTimestampFromIsoOrMillis(value: Any?): Long {
        if (value == null) return System.currentTimeMillis()
        if (value is Number) return value.toLong()
        val str = value.toString().trim()
        str.toLongOrNull()?.let { return it }
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            sdf.parse(str.replace("Z", ""))?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }

    fun isValidDate(dateStr: String): Boolean {
        if (dateStr.length != 10 || dateStr[4] != '-' || dateStr[7] != '-') return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            sdf.parse(dateStr) != null
        } catch (e: Exception) {
            false
        }
    }

    fun isValidTime(timeStr: String): Boolean {
        if (timeStr.length != 5 || timeStr[2] != ':') return false
        return try {
            val parts = timeStr.split(":")
            val h = parts[0].toIntOrNull() ?: return false
            val m = parts[1].toIntOrNull() ?: return false
            h in 0..23 && m in 0..59
        } catch (e: Exception) {
            false
        }
    }
}
