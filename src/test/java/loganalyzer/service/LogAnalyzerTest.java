package loganalyzer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import loganalyzer.model.FilterSpec;
import loganalyzer.model.Level;
import loganalyzer.model.Summary;

class LogAnalyzerTest {
    private static final Path SAMPLE = Path.of("data", "logs_events_sample.log");

    @Test
    void analyzesSampleLog() throws IOException {
        Summary summary = new LogAnalyzer().analyze(SAMPLE, FilterSpec.empty(), 10);

        assertEquals(1200, summary.validLines());
        assertEquals(9, summary.invalidLines().size());
        assertEquals(List.of(36, 161, 281, 411, 551, 691, 831, 971, 1111), summary.invalidLines());
        assertEquals(1209, summary.totalLines());
        assertEquals(1200, summary.matchedEvents());
        assertEquals(0L, summary.byLevel().get(Level.TRACE));
        assertEquals(139L, summary.byLevel().get(Level.DEBUG));
        assertEquals(437L, summary.byLevel().get(Level.INFO));
        assertEquals(149L, summary.byLevel().get(Level.WARN));
        assertEquals(475L, summary.byLevel().get(Level.ERROR));
        assertEquals(251L, summary.bySource().get("auth-api"));
        assertEquals(97L, summary.topErrorCodes().get(0).count());
        assertEquals("PAYMENT_TIMEOUT", summary.topErrorCodes().get(0).code());
    }

    @Test
    void filtersAreCombined(@TempDir Path tempDir) throws IOException {
        Path log = tempDir.resolve("filter.log");
        Files.writeString(log, String.join("\n", List.of(
                "2026-09-01T05:00:00Z | INFO | a | X | before",
                "2026-09-01T06:00:00Z | ERROR | a | X | from is inclusive",
                "2026-09-01T12:00:00Z | ERROR | a | X | inside",
                "2026-09-02T00:00:00Z | ERROR | a | X | to is exclusive",
                "2026-09-01T12:00:00Z | ERROR | b | Y | wrong source",
                "bad line"
        )) + "\n");

        Summary summary = new LogAnalyzer().analyze(
                log,
                new FilterSpec(
                        Instant.parse("2026-09-01T06:00:00Z"),
                        Instant.parse("2026-09-02T00:00:00Z"),
                        Level.ERROR,
                        "a"
                ),
                5
        );

        assertEquals(5, summary.validLines());
        assertEquals(List.of(6), summary.invalidLines());
        assertEquals(2, summary.matchedEvents());
        assertEquals(2L, summary.byLevel().get(Level.ERROR));
        assertEquals(2L, summary.bySource().get("a"));
        assertEquals("X", summary.topErrorCodes().get(0).code());
    }

    @Test
    void emptyFileGivesZeroSummary(@TempDir Path tempDir) throws IOException {
        Path log = tempDir.resolve("empty.log");
        Files.writeString(log, "");

        Summary summary = new LogAnalyzer().analyze(log, FilterSpec.empty(), 10);

        assertEquals(0, summary.totalLines());
        assertEquals(0, summary.validLines());
        assertEquals(0, summary.invalidLines().size());
        assertEquals(0, summary.matchedEvents());
    }

    @Test
    void missingFileThrows(@TempDir Path tempDir) {
        assertThrows(IOException.class,
                () -> new LogAnalyzer().analyze(tempDir.resolve("missing.log"), FilterSpec.empty(), 10));
    }

    @Test
    void onlyInvalidLines(@TempDir Path tempDir) throws IOException {
        Path log = tempDir.resolve("invalid.log");
        Files.writeString(log, "bad one\nbad two\n");

        Summary summary = new LogAnalyzer().analyze(log, FilterSpec.empty(), 10);

        assertEquals(0, summary.validLines());
        assertEquals(List.of(1, 2), summary.invalidLines());
        assertEquals(2, summary.totalLines());
        assertEquals(0, summary.matchedEvents());
    }

    @Test
    void processesLargeFileToTheEnd(@TempDir Path tempDir) throws IOException {
        Path log = tempDir.resolve("large.log");
        String line = "2026-09-01T00:00:00Z | INFO | api | CODE | message\n";
        Files.writeString(log, line.repeat(5000));

        Summary summary = new LogAnalyzer().analyze(log, FilterSpec.empty(), 10);

        assertEquals(5000, summary.validLines());
        assertEquals(0, summary.invalidLines().size());
        assertEquals(5000, summary.matchedEvents());
        assertEquals(5000L, summary.byLevel().get(Level.INFO));
    }
}
