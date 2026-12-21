package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val local = Calendar.getInstance()
        return epochDayFromYmd(
            year = local.get(Calendar.YEAR),
            monthZeroBased = local.get(Calendar.MONTH),
            day = local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun epochDayFromYmd(year: Int, monthZeroBased: Int, day: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun ymdFromEpochDay(epochDay: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return Triple(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun millisToEpochDay(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return epochDayFromYmd(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun resolveTargetEpochDay(entity: CountdownEntity, today: Long = todayEpochDay()): Long {
        if (entity.isCountUp || !entity.repeatYearly || entity.targetEpochDay >= today) {
            return entity.targetEpochDay
        }
        val (_, month, day) = ymdFromEpochDay(entity.targetEpochDay)
        val (todayYear, _, _) = ymdFromEpochDay(today)
        val safeDayThisYear = safeDayOfMonth(todayYear, month, day)
        val candidateThisYear = epochDayFromYmd(todayYear, month, safeDayThisYear)
        return if (candidateThisYear >= today) {
            candidateThisYear
        } else {
            val nextYear = todayYear + 1
            val safeDayNextYear = safeDayOfMonth(nextYear, month, day)
            epochDayFromYmd(nextYear, month, safeDayNextYear)
        }
    }

    private fun safeDayOfMonth(year: Int, monthZeroBased: Int, desiredDay: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return desiredDay.coerceAtMost(maxDay)
    }

    /**
     * Positive number of days left (count-down) OR days elapsed since (count-up).
     * For past dates in count-down mode, returns negative.
     */
    fun daysDifference(entity: CountdownEntity, today: Long = todayEpochDay()): Int {
        val resolved = resolveTargetEpochDay(entity, today)
        return if (entity.isCountUp) {
            (today - resolved).toInt()
        } else {
            (resolved - today).toInt()
        }
    }

    fun hoursDifference(
        entity: CountdownEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val resolved = resolveTargetEpochDay(entity)
        val (y, m, d) = ymdFromEpochDay(resolved)
        val hour = entity.targetHour ?: 0
        val minute = entity.targetMinute ?: 0
        val target = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diff = if (entity.isCountUp) {
            nowMillis - target.timeInMillis
        } else {
            target.timeInMillis - nowMillis
        }
        return (diff / 3_600_000L)
    }

    fun formattedValueAndUnit(
        entity: CountdownEntity,
        unit: DisplayUnit,
        today: Long = todayEpochDay(),
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<String, String> {
        val diffDays = daysDifference(entity, today)
        val absDays = abs(diffDays)
        val suffix = when {
            entity.isCountUp && diffDays >= 0 -> "since"
            entity.isCountUp -> "until"
            diffDays == 0 -> "today"
            diffDays > 0 -> "left"
            else -> "ago"
        }

        return when (unit) {
            DisplayUnit.DAYS -> {
                val label = when {
                    diffDays == 0 -> "today"
                    absDays == 1 -> "day $suffix"
                    else -> "days $suffix"
                }
                absDays.toString() to label
            }
            DisplayUnit.WEEKS_DAYS -> {
                val weeks = absDays / 7
                val remDays = absDays % 7
                if (diffDays == 0) {
                    "0d" to "today"
                } else {
                    "${weeks}w ${remDays}d" to suffix
                }
            }
            DisplayUnit.HOURS -> {
                val hrs = abs(hoursDifference(entity, nowMillis))
                val formatted = String.format(Locale.US, "%,d", hrs)
                formatted to if (hrs == 1L) "hr $suffix" else "hrs $suffix"
            }
        }
    }

    fun modeHeadlinePhrase(entity: CountdownEntity): String =
        if (entity.isCountUp) "since ${entity.title}" else "to ${entity.title}"

    private val dateFormatterCache = mutableMapOf<String, ThreadLocal<SimpleDateFormat>>()

    fun formattedDate(epochDay: Long, pattern: String = "EEE, MMM d, yyyy"): String {
        val threadLocal = synchronized(dateFormatterCache) {
            dateFormatterCache.getOrPut(pattern) {
                object : ThreadLocal<SimpleDateFormat>() {
                    override fun initialValue(): SimpleDateFormat =
                        SimpleDateFormat(pattern, Locale.getDefault()).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                }
            }
        }
        return threadLocal.get()!!.format(epochDayToUtcMillis(epochDay))
    }

    private val timeFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("h:mm a", Locale.getDefault())
    }

    fun formattedTime(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        return timeFormatter.get()!!.format(cal.time)
    }

    fun formattedTargetDateTime(entity: CountdownEntity, today: Long = todayEpochDay()): String {
        val resolved = resolveTargetEpochDay(entity, today)
        val datePart = formattedDate(resolved)
        val hour = entity.targetHour
        val minute = entity.targetMinute
        val prefix = if (entity.isCountUp) "Since " else ""
        return if (hour != null && minute != null) {
            "$prefix$datePart · ${formattedTime(hour, minute)}"
        } else {
            "$prefix$datePart"
        }
    }

    fun computeProgress(entity: CountdownEntity, today: Long = todayEpochDay()): Float {
        if (entity.isCountUp) {
            val elapsed = (today - entity.targetEpochDay).coerceAtLeast(0L).toFloat()
            val cycleTarget = when {
                elapsed < 30f -> 30f
                elapsed < 100f -> 100f
                elapsed < 365f -> 365f
                else -> 500f
            }
            return (elapsed / cycleTarget).coerceIn(0.08f, 0.99f)
        }
        val resolved = resolveTargetEpochDay(entity, today)
        val remaining = (resolved - today).toFloat()
        if (remaining <= 0f) return 1f
        return if (entity.repeatYearly) {
            val cycleDays = 365f
            ((cycleDays - remaining) / cycleDays).coerceIn(0.06f, 0.99f)
        } else {
            val totalSpan = (resolved - entity.startEpochDay).coerceAtLeast(1L).toFloat()
            val elapsed = (today - entity.startEpochDay).coerceAtLeast(0L).toFloat()
            if (totalSpan <= remaining) {
                (1f - (remaining / (remaining + 30f))).coerceIn(0.08f, 0.95f)
            } else {
                (elapsed / totalSpan).coerceIn(0.06f, 0.98f)
            }
        }
    }

    fun timeLeftBadge(entity: CountdownEntity, nowMillis: Long = System.currentTimeMillis()): String? {
        val hour = entity.targetHour ?: return null
        val minute = entity.targetMinute ?: return null
        val resolved = resolveTargetEpochDay(entity)
        val (y, m, d) = ymdFromEpochDay(resolved)
        val target = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMillis = target.timeInMillis - nowMillis
        if (diffMillis <= 0L) return null
        val totalMinutes = diffMillis / 60_000L
        val days = totalMinutes / (60 * 24)
        val hours = (totalMinutes / 60) % 24
        val mins = totalMinutes % 60
        return when {
            days == 0L && hours > 0L -> "${hours}h ${mins}m"
            days == 0L -> "${mins}m"
            days < 30L -> "${hours}h ${mins}m"
            else -> formattedTime(hour, minute)
        }
    }

    fun generateWishMessage(entity: CountdownEntity, today: Long = todayEpochDay()): String {
        val diff = daysDifference(entity, today)
        val absDays = abs(diff)
        if (entity.isCountUp) {
            return "${entity.emoji} Can't believe it's been $absDays days since ${entity.title}! Here's to many more memories ahead. ✨"
        }
        return when (entity.parsedCategory) {
            CountdownCategory.BIRTHDAYS -> {
                if (diff == 0) {
                    "🎂 Happy Birthday! Wishing the happiest year ahead for ${entity.title}! 🎉"
                } else {
                    "🎂 Counting down — only $absDays ${if (absDays == 1) "day" else "days"} until ${entity.title}! Can't wait to celebrate! 🎉"
                }
            }
            CountdownCategory.TRIPS -> {
                if (diff == 0) {
                    "✈️ Today's the day! Off to ${entity.title}! Safe travels & amazing memories! 🌴"
                } else {
                    "✈️ Bags almost packed! Only $absDays ${if (absDays == 1) "day" else "days"} left to ${entity.title}! Who's excited? ✨"
                }
            }
            CountdownCategory.EXAMS -> {
                if (diff == 0) {
                    "📚 Good luck with ${entity.title} today! You've got this! ✨"
                } else {
                    "📚 $absDays ${if (absDays == 1) "day" else "days"} to ${entity.title} — steady focus, you've totally got this! 💪"
                }
            }
            CountdownCategory.GENERAL -> {
                if (diff == 0) {
                    "${entity.emoji} ${entity.title} is finally here! Wishing you an unforgettable day! 🎉"
                } else {
                    "${entity.emoji} Just $absDays ${if (absDays == 1) "day" else "days"} until ${entity.title}! Counting down together ✨"
                }
            }
        }
    }
}
