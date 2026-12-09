package loganalyzer.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import loganalyzer.model.Level;
import loganalyzer.output.ReportFormat;

class CliOptionsTest {
    @Test
    void parsesAllOptions() throws Exception {
        CliOptions options = CliOptions.parse(new String[]{
                "-i", "data/log.log",
                "--from", "2026-09-01T00:00:00Z",
                "--to", "2026-09-02T00:00:00Z",
                "-l", "ERROR",
                "-s", "payment",
                "-n", "3",
                "-f", "csv",
                "-o", "report.csv"
        });

        assertEquals(Path.of("data/log.log"), options.input());
        assertEquals(Instant.parse("2026-09-01T00:00:00Z"), options.from());
        assertEquals(Instant.parse("2026-09-02T00:00:00Z"), options.to());
        assertEquals(Level.ERROR, options.level());
        assertEquals("payment", options.source());
        assertEquals(3, options.top());
        assertEquals(ReportFormat.CSV, options.format());
        assertEquals(Path.of("report.csv"), options.output());
        assertFalse(options.help());
    }

    @Test
    void usesDefaults() throws Exception {
        CliOptions options = CliOptions.parse(new String[]{"-i", "data/log.log"});

        assertEquals(10, options.top());
        assertEquals(ReportFormat.JSON, options.format());
        assertNull(options.from());
        assertNull(options.to());
        assertNull(options.level());
        assertNull(options.source());
        assertNull(options.output());
    }

    @Test
    void helpDoesNotRequireInput() throws Exception {
        CliOptions options = CliOptions.parse(new String[]{"--help"});

        assertTrue(options.help());
        assertNull(options.input());
        assertTrue(CliOptions.usage().contains("Использование"));
    }

    @Test
    void rejectsMissingInput() {
        assertThrows(CliException.class, () -> CliOptions.parse(new String[]{}));
    }

    @Test
    void rejectsMissingValue() {
        assertThrows(CliException.class, () -> CliOptions.parse(new String[]{"-i"}));
    }

    @Test
    void rejectsUnknownArgument() {
        assertThrows(CliException.class, () -> CliOptions.parse(new String[]{"-i", "log", "--bad"}));
    }

    @Test
    void rejectsInvalidTimestamp() {
        assertThrows(CliException.class,
                () -> CliOptions.parse(new String[]{"-i", "log", "--from", "not-a-date"}));
    }

    @Test
    void rejectsInvalidLevel() {
        assertThrows(CliException.class,
                () -> CliOptions.parse(new String[]{"-i", "log", "-l", "NOTICE"}));
    }

    @Test
    void rejectsInvalidTop() {
        assertThrows(CliException.class,
                () -> CliOptions.parse(new String[]{"-i", "log", "-n", "0"}));
        assertThrows(CliException.class,
                () -> CliOptions.parse(new String[]{"-i", "log", "-n", "abc"}));
    }

    @Test
    void rejectsInvalidFormat() {
        assertThrows(CliException.class,
                () -> CliOptions.parse(new String[]{"-i", "log", "-f", "xml"}));
    }
}
