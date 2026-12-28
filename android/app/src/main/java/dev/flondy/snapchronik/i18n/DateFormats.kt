package dev.flondy.snapchronik.i18n

import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** Display dates follow the selected app language, independently of the device. */
object DateFormats {
    private fun locale(lang: String): Locale = if (lang == I18n.lang) I18n.locale else Locale.forLanguageTag(lang)

    fun month(month: Int, lang: String, short: Boolean = false): String =
        Month.of(month).getDisplayName(if (short) TextStyle.SHORT else TextStyle.FULL, locale(lang))
            .let { if (short) it.trimEnd('.').take(3) else it }

    /** Langes Datum je Sprache (CLDR-Monatsform passend zum Tag, z. B. polnischer Genitiv). */
    fun longPattern(lang: String) = when (lang) {
        "de" -> "EEEE, d. MMMM yyyy"; "en" -> if (I18n.country == "US" || I18n.country == "CA") "EEEE, MMMM d, yyyy" else "EEEE, d MMMM yyyy"
        "es", "pt" -> "EEEE, d 'de' MMMM 'de' yyyy"; "pl" -> "EEEE, d MMMM yyyy"; else -> "EEEE d MMMM yyyy"
    }
    /** Tag + Monat ohne Jahr („14. Juli“, „July 14“, „14 de julio“ …). */
    fun dayMonth(month: Int, dayOfMonth: Int, lang: String = I18n.lang): String {
        val p = when (lang) { "de" -> "d. MMMM"; "en" -> if (I18n.country == "US" || I18n.country == "CA") "MMMM d" else "d MMMM"; "es", "pt" -> "d 'de' MMMM"; else -> "d MMMM" }
        return LocalDate.of(2024, month, dayOfMonth).format(DateTimeFormatter.ofPattern(p, locale(lang)))
    }
    /** Kurze Wochentage ab Montag. */
    fun weekdaysShort(lang: String = I18n.lang): List<String> = java.time.DayOfWeek.entries.map { it.getDisplayName(TextStyle.SHORT, locale(lang)).trimEnd('.').replaceFirstChar { c -> c.titlecase(locale(lang)) }.take(3) }
    fun day(value: String, lang: String, compact: Boolean = false): String {
        val date = runCatching { LocalDate.parse(value) }.getOrNull() ?: return value
        val formatter = if (compact) DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            else DateTimeFormatter.ofPattern(longPattern(lang))
        return date.format(formatter.withLocale(locale(lang)))
    }
}
