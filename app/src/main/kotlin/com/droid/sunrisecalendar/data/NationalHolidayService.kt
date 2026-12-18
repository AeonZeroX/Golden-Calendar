package com.droid.sunrisecalendar.data

import com.droid.sunrisecalendar.model.CalendarEvent
import com.droid.sunrisecalendar.model.CreationEntryType
import com.droid.sunrisecalendar.model.EventAvailability
import com.droid.sunrisecalendar.model.EventColor
import com.droid.sunrisecalendar.model.IntegrationPlatform
import com.droid.sunrisecalendar.model.RecurrenceRule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** A supported country for national holidays. */
enum class HolidayCountry(val code: String, val displayName: String, val flag: String) {
    US("US", "United States", "🇺🇸"),
    CA("CA", "Canada", "🇨🇦"),
    GB("GB", "United Kingdom", "🇬🇧"),
    AU("AU", "Australia", "🇦🇺"),
    IE("IE", "Ireland", "🇮🇪"),
    NZ("NZ", "New Zealand", "🇳🇿"),
    MX("MX", "Mexico", "🇲🇽"),
    DE("DE", "Germany", "🇩🇪"),
    FR("FR", "France", "🇫🇷"),
    IN("IN", "India", "🇮🇳");

    companion object {
        fun fromCode(code: String?): HolidayCountry =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: US
    }
}

data class NationalHoliday(val date: LocalDate, val name: String, val key: String)

/**
 * Offline, rule-based national / public holiday engine (no API key or network needed).
 * Computes fixed-date, nth-weekday, last-weekday and Easter-relative holidays per country and year,
 * then turns them into all-day [IntegrationPlatform.HOLIDAYS] calendar events colour-coded green.
 */
object NationalHolidayService {

    const val ID_PREFIX = "holiday-"

    fun defaultCountryCode(locale: Locale = Locale.getDefault()): String =
        HolidayCountry.entries.firstOrNull { it.code.equals(locale.country, ignoreCase = true) }?.code ?: "US"

    /** Anonymous Gregorian algorithm (Meeus/Jones/Butcher) for Western Easter Sunday. */
    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    private fun nth(year: Int, month: Month, dow: DayOfWeek, n: Int): LocalDate =
        LocalDate.of(year, month, 1).with(TemporalAdjusters.dayOfWeekInMonth(n, dow))

    private fun last(year: Int, month: Month, dow: DayOfWeek): LocalDate =
        LocalDate.of(year, month, 1).with(TemporalAdjusters.lastInMonth(dow))

    private fun fixed(year: Int, month: Month, day: Int): LocalDate = LocalDate.of(year, month, day)

    /** Monday on or before May 24 (Victoria Day, Canada). */
    private fun mondayOnOrBefore(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun holidaysFor(country: HolidayCountry, year: Int): List<NationalHoliday> {
        val easter = easterSunday(year)
        fun h(date: LocalDate, name: String) =
            NationalHoliday(date, name, name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-'))

        val list = when (country) {
            HolidayCountry.US -> listOf(
                h(fixed(year, Month.JANUARY, 1), "New Year's Day"),
                h(nth(year, Month.JANUARY, DayOfWeek.MONDAY, 3), "Martin Luther King Jr. Day"),
                h(nth(year, Month.FEBRUARY, DayOfWeek.MONDAY, 3), "Presidents' Day"),
                h(last(year, Month.MAY, DayOfWeek.MONDAY), "Memorial Day"),
                h(fixed(year, Month.JUNE, 19), "Juneteenth"),
                h(fixed(year, Month.JULY, 4), "Independence Day"),
                h(nth(year, Month.SEPTEMBER, DayOfWeek.MONDAY, 1), "Labor Day"),
                h(nth(year, Month.OCTOBER, DayOfWeek.MONDAY, 2), "Columbus Day / Indigenous Peoples' Day"),
                h(fixed(year, Month.NOVEMBER, 11), "Veterans Day"),
                h(nth(year, Month.NOVEMBER, DayOfWeek.THURSDAY, 4), "Thanksgiving Day"),
                h(fixed(year, Month.DECEMBER, 25), "Christmas Day")
            )
            HolidayCountry.CA -> listOf(
                h(fixed(year, Month.JANUARY, 1), "New Year's Day"),
                h(easter.minusDays(2), "Good Friday"),
                h(mondayOnOrBefore(fixed(year, Month.MAY, 24)), "Victoria Day"),
                h(fixed(year, Month.JULY, 1), "Canada Day"),
                h(nth(year, Month.SEPTEMBER, DayOfWeek.MONDAY, 1), "Labour Day"),
                h(fixed(year, Month.SEPTEMBER, 30), "National Day for Truth and Reconciliation"),
                h(nth(year, Month.OCTOBER, DayOfWeek.MONDAY, 2), "Thanksgiving Day"),
                h(fixed(year, Month.NOVEMBER, 11), "Remembrance Day"),
                h(fixed(year, Month.DECEMBER, 25), "Christmas Day"),
                h(fixed(year, Month.DECEMBER, 26), "Boxing Day")
            )
            HolidayCountry.GB -> listOf(
                h(fixed(year, Month.JANUARY, 1), "New Year's Day"),
                h(easter.minusDays(2), "Good Friday"),
                h(easter.plusDays(1), "Easter Monday"),
                h(nth(year, Month.MAY, DayOfWeek.MONDAY, 1), "Early May Bank Holiday"),
                h(last(year, Month.MAY, DayOfWeek.MONDAY), "Spring Bank Holiday"),
                h(last(year, Month.AUGUST, DayOfWeek.MONDAY), "Summer Bank Holiday"),
                h(fixed(year, Month.DECEMBER, 25), "Christmas Day"),
                h(fixed(year, Month.DECEMBER, 26), "Boxing Day")
            )
            HolidayCountry.AU -> listOf(
                h(fixed(year, Month.JANUARY, 1), "New Year's Day"),
                h(fixed(year, Month.JANUARY, 26), "Australia Day"),
                h(easter.minusDays(2), "Good Friday"),
                h(easter.minusDays(1), "Easter Saturday"),
                h(easter.plusDays(1), "Easter Monday"),
                h(fixed(year, Month.APRIL, 25), "Anzac Day"),
                h(nth(year, Month.JUNE, DayOfWeek.MONDAY, 2), "King's Birthday"),
                h(fixed(year, Month.DECEMBER, 25), "Christmas Day"),
                h(fixed(year, Month.DECEMBER, 26), "Boxing Day")
            )
            HolidayCountry.IE -> listOf(
                h(fixed(year, Month.JANUARY, 1), "New Year's Day"),
                h(nth(year, Month.FEBRUARY, DayOfWeek.MONDAY, 1), "St. Brigid's Day"),
                h(fixed(year, Month.MARCH, 17), "St. Patrick's Day"),
                h(easter.plusDays(1), "Easter Monday"),
                h(nth(year, Month.MAY, DayOfWeek.MONDAY, 1), "May Bank Holiday"),
                h(nth(year, Month.JUNE, DayOfWeek.MONDAY, 1), "June Bank Holiday"),
                h(nth(year, Month.AUGUST, DayOfWeek.MONDAY, 1), "August Bank Holiday"),
                h(last(year, Month.OCTOBER, DayOfWeek.MONDAY), "October Bank Holiday"),
                h(fixed(year, Month.DECEMBER, 25), "Christmas Day"),
                h(fixed(year, Month.DECEMBER, 26), "St. Stephen's Day")
            )
            HolidayCountry.NZ -> listOf(
                h(fixed(year, Month.JANUARY, 1), "New Year's Day"),
                h(fixed(year, Month.JANUARY, 2), "Day after New Year's Day"),
                h(fixed(year, Month.FEBRUARY, 6), "Waitangi Day"),
                h(easter.minusDays(2), "Good Friday"),
                h(easter.plusDays(1), "Easter Monday"),
                h(fixed(year, Month.APRIL, 25), "Anzac Day"),
                h(nth(year, Month.JUNE, DayOfWeek.MONDAY, 1), "King's Birthday"),
                h(nth(year, Month.OCTOBER, DayOfWeek.MONDAY, 4), "Labour Day"),
                h(fixed(year, Month.DECEMBER, 25), "Christmas Day"),
                h(fixed(year, Month.DECEMBER, 26), "Boxing Day")
            )
            HolidayCountry.MX -> listOf(
                h(fixed(year, Month.JANUARY, 1), "Año Nuevo"),
                h(nth(year, Month.FEBRUARY, DayOfWeek.MONDAY, 1), "Día de la Constitución"),
                h(nth(year, Month.MARCH, DayOfWeek.MONDAY, 3), "Natalicio de Benito Juárez"),
                h(fixed(year, Month.MAY, 1), "Día del Trabajo"),
                h(fixed(year, Month.SEPTEMBER, 16), "Día de la Independencia"),
                h(nth(year, Month.NOVEMBER, DayOfWeek.MONDAY, 3), "Día de la Revolución"),
                h(fixed(year, Month.DECEMBER, 25), "Navidad")
            )
            HolidayCountry.DE -> listOf(
                h(fixed(year, Month.JANUARY, 1), "Neujahr"),
                h(easter.minusDays(2), "Karfreitag"),
                h(easter.plusDays(1), "Ostermontag"),
                h(fixed(year, Month.MAY, 1), "Tag der Arbeit"),
                h(easter.plusDays(39), "Christi Himmelfahrt"),
                h(easter.plusDays(50), "Pfingstmontag"),
                h(fixed(year, Month.OCTOBER, 3), "Tag der Deutschen Einheit"),
                h(fixed(year, Month.DECEMBER, 25), "1. Weihnachtstag"),
                h(fixed(year, Month.DECEMBER, 26), "2. Weihnachtstag")
            )
            HolidayCountry.FR -> listOf(
                h(fixed(year, Month.JANUARY, 1), "Jour de l'An"),
                h(easter.plusDays(1), "Lundi de Pâques"),
                h(fixed(year, Month.MAY, 1), "Fête du Travail"),
                h(fixed(year, Month.MAY, 8), "Victoire 1945"),
                h(easter.plusDays(39), "Ascension"),
                h(easter.plusDays(50), "Lundi de Pentecôte"),
                h(fixed(year, Month.JULY, 14), "Fête Nationale"),
                h(fixed(year, Month.AUGUST, 15), "Assomption"),
                h(fixed(year, Month.NOVEMBER, 1), "Toussaint"),
                h(fixed(year, Month.NOVEMBER, 11), "Armistice 1918"),
                h(fixed(year, Month.DECEMBER, 25), "Noël")
            )
            HolidayCountry.IN -> listOf(
                h(fixed(year, Month.JANUARY, 26), "Republic Day"),
                h(fixed(year, Month.AUGUST, 15), "Independence Day"),
                h(fixed(year, Month.OCTOBER, 2), "Gandhi Jayanti")
            )
        }
        return list.sortedBy { it.date }
    }

    /** Builds all-day, green, colour-coded National Holiday events for [years]. */
    fun buildHolidayEvents(countryCode: String, years: IntRange): List<CalendarEvent> {
        val country = HolidayCountry.fromCode(countryCode)
        return years.flatMap { year -> holidaysFor(country, year) }.map { holiday ->
            CalendarEvent(
                id = "$ID_PREFIX${country.code.lowercase(Locale.US)}-${holiday.date.year}-${holiday.key}",
                title = "${country.flag} ${holiday.name}",
                description = "National holiday · ${country.displayName}",
                date = holiday.date,
                startTime = LocalTime.MIDNIGHT,
                endTime = LocalTime.of(23, 59),
                isAllDay = true,
                platform = IntegrationPlatform.HOLIDAYS,
                color = EventColor.HOLIDAY_GREEN,
                recurrence = RecurrenceRule.NONE,
                entryType = CreationEntryType.EVENT,
                socialHandle = country.displayName,
                reminderMinutes = -1,
                availability = EventAvailability.FREE,
                tags = listOf("#holiday", "#${country.code.lowercase(Locale.US)}-holidays")
            )
        }
    }

    /** Default horizon: last year through two years ahead. */
    fun defaultYears(anchor: LocalDate): IntRange = (anchor.year - 1)..(anchor.year + 2)
}
