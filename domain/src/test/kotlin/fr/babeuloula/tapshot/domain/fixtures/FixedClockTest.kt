package fr.babeuloula.tapshot.domain.fixtures

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

class FixedClockTest {
    @Test
    fun `stays still until the test moves it`() {
        val clock = FixedClock(Instant.parse("2026-12-04T10:00:00Z"))

        assertEquals(Instant.parse("2026-12-04T10:00:00Z"), clock.instant())
        clock.advanceBy(Duration.ofMinutes(5))
        assertEquals(Instant.parse("2026-12-04T10:05:00Z"), clock.instant())
        clock.setTo(Instant.parse("2027-01-01T00:00:00Z"))
        assertEquals(Instant.parse("2027-01-01T00:00:00Z"), clock.instant())
    }
}
