package com.motorcycletracker

import com.motorcycletracker.domain.notification.LicenseExpiryEvaluator
import com.motorcycletracker.domain.notification.LicenseExpiryStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LicenseExpiryEvaluatorTest {

    @Test
    fun evaluatesGoodDueSoonAndExpiredAtThirtyDayBoundary() {
        val today = LocalDate.of(2026, 12, 9)

        assertEquals(
            LicenseExpiryStatus.GOOD,
            LicenseExpiryEvaluator.evaluate("2027-01-09", today).status
        )
        val dueSoon = LicenseExpiryEvaluator.evaluate("2027-01-08", today)
        assertEquals(LicenseExpiryStatus.DUE_SOON, dueSoon.status)
        assertEquals(30L, dueSoon.daysUntilExpiry)
        assertEquals(
            LicenseExpiryStatus.EXPIRED,
            LicenseExpiryEvaluator.evaluate("2026-12-08", today).status
        )
    }

    @Test
    fun invalidDateIsUnknownAndRenewalAddsFiveYearsToExistingDate() {
        assertEquals(
            LicenseExpiryStatus.UNKNOWN,
            LicenseExpiryEvaluator.evaluate("2026-02-31", LocalDate.of(2026, 1, 1)).status
        )
        assertEquals(
            "2031-02-28",
            LicenseExpiryEvaluator.renewalDateFiveYearsLater("2026-02-28")
        )
    }
}
