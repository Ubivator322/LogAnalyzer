package loganalyzer.filter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import loganalyzer.model.FilterSpec;
import loganalyzer.model.Level;
import loganalyzer.model.LogRecord;

class LogFilterTest {
    private static LogRecord record(String hour, Level level, String source) {
        return new LogRecord(
                Instant.parse("2026-09-01T" + hour + ":00:00Z"),
                level,
                source,
                "CODE",
                "message"
        );
    }

    @Test
    void noFiltersMatches() {
        assertTrue(LogFilter.matches(record("10", Level.INFO, "api"), FilterSpec.empty()));
    }

    @Test
    void fromIsInclusive() {
        FilterSpec spec = new FilterSpec(Instant.parse("2026-09-01T10:00:00Z"), null, null, null);
        assertTrue(LogFilter.matches(record("10", Level.INFO, "api"), spec));
        assertFalse(LogFilter.matches(record("09", Level.INFO, "api"), spec));
    }

    @Test
    void toIsExclusive() {
        FilterSpec spec = new FilterSpec(null, Instant.parse("2026-09-01T10:00:00Z"), null, null);
        assertTrue(LogFilter.matches(record("09", Level.INFO, "api"), spec));
        assertFalse(LogFilter.matches(record("10", Level.INFO, "api"), spec));
    }

    @Test
    void levelAndSourceAreCombinedWithAnd() {
        FilterSpec spec = new FilterSpec(null, null, Level.ERROR, "payment");
        assertTrue(LogFilter.matches(record("10", Level.ERROR, "payment"), spec));
        assertFalse(LogFilter.matches(record("10", Level.ERROR, "auth"), spec));
        assertFalse(LogFilter.matches(record("10", Level.INFO, "payment"), spec));
    }

    @Test
    void allFiltersTogether() {
        FilterSpec spec = new FilterSpec(
                Instant.parse("2026-09-01T10:00:00Z"),
                Instant.parse("2026-09-01T12:00:00Z"),
                Level.ERROR,
                "payment"
        );
        assertTrue(LogFilter.matches(record("10", Level.ERROR, "payment"), spec));
        assertTrue(LogFilter.matches(record("11", Level.ERROR, "payment"), spec));
        assertFalse(LogFilter.matches(record("09", Level.ERROR, "payment"), spec));
        assertFalse(LogFilter.matches(record("12", Level.ERROR, "payment"), spec));
    }
}
