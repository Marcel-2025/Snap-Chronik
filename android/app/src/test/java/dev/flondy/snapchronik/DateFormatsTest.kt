package dev.flondy.snapchronik

import dev.flondy.snapchronik.i18n.DateFormats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.util.Locale

class DateFormatsTest {
    @Test fun englishMonthsHaveNoGermanLabels() {
        assertEquals(listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
            (1..12).map { DateFormats.month(it, "en", short = true) })
    }

    @Test fun germanMonthsKeepTheirLanguage() {
        assertEquals("März", DateFormats.month(3, "de"))
        assertEquals("Okt", DateFormats.month(10, "de", short = true))
        assertEquals("Dez", DateFormats.month(12, "de", short = true))
    }

    @Test fun selectedLanguageOverridesDeviceLanguage() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("Sunday, November 22, 2026", DateFormats.day("2026-11-22", "en"))
            Locale.setDefault(Locale.US)
            assertEquals("Sonntag, 22. November 2026", DateFormats.day("2026-11-22", "de"))
        } finally { Locale.setDefault(before) }
    }

    @Test fun compactDateKeepsTheYearAndHasNoWeekday() {
        assertEquals("22.11.2026", DateFormats.day("2026-11-22", "de", compact = true))
        assertEquals("Nov 22, 2026", DateFormats.day("2026-11-22", "en", compact = true))
        assertFalse(DateFormats.day("2026-11-22", "en", compact = true).contains("Sunday"))
        assertEquals("Feb 29, 2024", DateFormats.day("2024-02-29", "en", compact = true))
    }

    @Test fun damagedDateCanStillBeDisplayed() {
        assertEquals("unknown", DateFormats.day("unknown", "en"))
        assertEquals("2026-02-30", DateFormats.day("2026-02-30", "de"))
    }
}
