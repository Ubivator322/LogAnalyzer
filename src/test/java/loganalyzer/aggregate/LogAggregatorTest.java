package loganalyzer.aggregate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import loganalyzer.model.ErrorCodeCount;
import loganalyzer.model.FilterSpec;
import loganalyzer.model.Level;
import loganalyzer.model.LogRecord;
import loganalyzer.model.Summary;

class LogAggregatorTest {
    private static LogRecord record(Level level, String source, String code) {
        return new LogRecord(Instant.parse("2026-09-01T00:00:00Z"), level, source, code, "message");
    }

    @Test
    void countsLevelsSourcesAndErrors() {
        LogAggregator aggregator = new LogAggregator();
        aggregator.add(record(Level.ERROR, "b", "B"));
        aggregator.add(record(Level.ERROR, "a", "A"));
        aggregator.add(record(Level.ERROR, "a", "A"));
        aggregator.add(record(Level.INFO, "b", "IGNORED"));

        Summary summary = aggregator.build("data/test.log", FilterSpec.empty(), 5, List.of(2, 3), 2);

        assertEquals(5, summary.validLines());
        assertEquals(List.of(2, 3), summary.invalidLines());
        assertEquals(7, summary.totalLines());
        assertEquals(4, summary.matchedEvents());
        assertEquals(0L, summary.byLevel().get(Level.TRACE));
        assertEquals(1L, summary.byLevel().get(Level.INFO));
        assertEquals(3L, summary.byLevel().get(Level.ERROR));
        assertEquals(2L, summary.bySource().get("a"));
        assertEquals(2L, summary.bySource().get("b"));
        assertEquals(List.of(new ErrorCodeCount("A", 2L), new ErrorCodeCount("B", 1L)),
                summary.topErrorCodes());
    }

    @Test
    void topIsLimitedAndTiesAreSortedByCode() {
        LogAggregator aggregator = new LogAggregator();
        aggregator.add(record(Level.ERROR, "api", "B"));
        aggregator.add(record(Level.ERROR, "api", "A"));
        aggregator.add(record(Level.ERROR, "api", "A"));
        aggregator.add(record(Level.ERROR, "api", "B"));
        aggregator.add(record(Level.ERROR, "api", "C"));

        Summary summary = aggregator.build("log", FilterSpec.empty(), 5, List.of(), 2);

        assertEquals(List.of(new ErrorCodeCount("A", 2L), new ErrorCodeCount("B", 2L)),
                summary.topErrorCodes());
    }

    @Test
    void noEventsGivesZeroSummary() {
        Summary summary = new LogAggregator().build("log", FilterSpec.empty(), 0, List.of(1, 2), 10);

        assertEquals(0, summary.matchedEvents());
        assertTrue(summary.bySource().isEmpty());
        assertTrue(summary.topErrorCodes().isEmpty());
        assertEquals(0L, summary.byLevel().get(Level.ERROR));
    }

    @Test
    void negativeTopIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new LogAggregator().build("log", FilterSpec.empty(), 0, List.of(), -1));
    }
}
