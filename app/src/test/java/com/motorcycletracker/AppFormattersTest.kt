package com.motorcycletracker

import com.motorcycletracker.domain.format.AppFormatters
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class AppFormattersTest {
    @Test
    fun rupiahAndTimestampUseSharedFormatters() {
        assertEquals("Rp 1.234.567", AppFormatters.formatRupiah(1_234_567L))
        val epochMillis = Instant.parse("2026-12-15T07:30:00Z").toEpochMilli()
        assertEquals("2026-12-15 14:30", AppFormatters.formatDateTime(
            epochMillis,
            ZoneId.of("Asia/Jakarta")
        ))
    }
}
