package africa.fundaza.customer.core.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant

/** Today where the phone is. */
fun today(clock: Clock = Clock.System): LocalDate = clock.todayIn(TimeZone.currentSystemDefault())

fun currentHour(clock: Clock = Clock.System): Int =
    clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour

fun LocalDate.isBefore(other: LocalDate): Boolean = this < other
fun LocalDate.isAfter(other: LocalDate): Boolean = this > other
fun Instant.isBefore(other: Instant): Boolean = this < other

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "12 Dec 2026". */
fun LocalDate.formatMedium(): String = "$day ${MONTHS[month.number - 1]} $year"

/** "12 Dec 2026, 14:05", in the phone's time zone. */
fun Instant.formatMediumDateTime(zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val local: LocalDateTime = toLocalDateTime(zone)
    return "${local.date.formatMedium()}, ${local.hour.twoDigits()}:${local.minute.twoDigits()}"
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')

/** Midnight UTC on this date, as the Material date picker counts days. */
fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

fun Long.utcMillisToLocalDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
