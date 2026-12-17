package com.fivestar.app.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

object DateUtils {
    private val iso = DateTimeFormatter.ISO_LOCAL_DATE
    private val pretty = DateTimeFormatter.ofPattern("d. MMM yyyy.", Locale.forLanguageTag("sr-Latn"))

    val dayNames = listOf("Ponedeljak", "Utorak", "Sreda", "Četvrtak", "Petak", "Subota", "Nedelja")
    val dayShort = listOf("P", "U", "S", "Č", "P", "S", "N")

    fun today(): LocalDate = LocalDate.now()
    fun todayKey(): String = today().format(iso)
    fun key(date: LocalDate): String = date.format(iso)
    fun parse(key: String): LocalDate? = runCatching { LocalDate.parse(key, iso) }.getOrNull()
    fun pretty(key: String): String = parse(key)?.format(pretty) ?: key

    fun weekStart(date: LocalDate = today()): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    fun currentWeekKey(): String = key(weekStart())
    fun nextWeekKey(): String = key(weekStart().plusWeeks(1))

    /** 1 = ponedeljak ... 7 = nedelja */
    fun todayDayOfWeek(): Int = today().dayOfWeek.value

    fun lastDays(n: Int): List<LocalDate> = (n - 1 downTo 0).map { today().minusDays(it.toLong()) }
}
