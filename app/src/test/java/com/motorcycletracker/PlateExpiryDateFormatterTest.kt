package com.motorcycletracker

import com.motorcycletracker.domain.notification.PlateExpiryDateFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlateExpiryDateFormatterTest {
    @Test
    fun convertsMonthYearToLastDayOfMonth() {
        assertEquals("2027-06-30", PlateExpiryDateFormatter.toIsoDate("06.27"))
        assertEquals("2028-02-29", PlateExpiryDateFormatter.toIsoDate("02.28"))
        assertEquals("2099-12-31", PlateExpiryDateFormatter.toIsoDate("12.99"))
    }

    @Test
    fun rejectsInvalidMonthYearAndFormatsStoredIsoDate() {
        assertNull(PlateExpiryDateFormatter.toIsoDate("00.27"))
        assertNull(PlateExpiryDateFormatter.toIsoDate("13.27"))
        assertNull(PlateExpiryDateFormatter.toIsoDate("6.27"))
        assertEquals("06.27", PlateExpiryDateFormatter.toMonthYear("2027-06-30"))
        assertNull(PlateExpiryDateFormatter.toMonthYear("2027-02-29"))
    }

    @Test
    fun suggestsFiveYearRenewalFromExistingExpiryWithoutInventingOne() {
        assertEquals("06.32", PlateExpiryDateFormatter.suggestedRenewalInput("2027-06-30"))
        assertEquals("", PlateExpiryDateFormatter.suggestedRenewalInput(null))
    }
}
