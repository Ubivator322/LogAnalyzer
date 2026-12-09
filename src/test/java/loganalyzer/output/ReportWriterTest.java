package loganalyzer.output;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import loganalyzer.model.ErrorCodeCount;
import loganalyzer.model.FilterSpec;
import loganalyzer.model.Level;
import loganalyzer.model.Summary;

class ReportWriterTest {
    private static Summary summary() {
        EnumMap<Level, Long> levels = new EnumMap<>(Level.class);
        for (Level level : Level.values()) {
            levels.put(level, 0L);
        }
        levels.put(Level.ERROR, 2L);

        return new Summary(
                "data/test.log",
                new FilterSpec(
                        Instant.parse("2026-09-01T00:00:00Z"),
                        Instant.parse("2026-09-02T00:00:00Z"),
                        Level.ERROR,
                        "api"
                ),
                10,
                List.of(3, 7),
                2,
                levels,
                Map.of("api", 2L),
                List.of(new ErrorCodeCount("CODE", 2L)),
                5
        );
    }

    @Test
    void jsonContainsAllSections() {
        String json = ReportWriter.toJson(summary());

        assertTrue(json.startsWith("{"));
        assertTrue(json.contains("\"input\": \"data/test.log\""));
        assertTrue(json.contains("\"from\": \"2026-09-01T00:00:00Z\""));
        assertTrue(json.contains("\"valid_lines\": 10"));
        assertTrue(json.contains("\"invalid_lines\": 2"));
        assertTrue(json.contains("\"total_lines\": 12"));
        assertTrue(json.contains("\"event_code\": \"CODE\""));
        assertTrue(json.contains("\"invalid_line_numbers\": [3, 7]"));
        assertTrue(json.contains("\"top\": 5"));
    }

    @Test
    void csvContainsAllSections() {
        String csv = ReportWriter.toCsv(summary());

        assertTrue(csv.startsWith("section,key,value\n"));
        assertTrue(csv.contains("filters,from,2026-09-01T00:00:00Z"));
        assertTrue(csv.contains("filters,level,ERROR"));
        assertTrue(csv.contains("totals,valid_lines,10"));
        assertTrue(csv.contains("by_level,ERROR,2"));
        assertTrue(csv.contains("by_source,api,2"));
        assertTrue(csv.contains("top_error_codes,CODE,2"));
        assertTrue(csv.contains("invalid_line_numbers,3,"));
        assertTrue(csv.contains("top,limit,5"));
    }

    @Test
    void writesJsonAndCreatesParentDirectories(@TempDir Path tempDir) throws IOException {
        Path output = tempDir.resolve("nested").resolve("report.json");

        ReportWriter.write(summary(), ReportFormat.JSON, output);

        assertTrue(Files.exists(output));
        assertTrue(Files.readString(output).contains("\"valid_lines\": 10"));
    }

    @Test
    void writesCsv(@TempDir Path tempDir) throws IOException {
        Path output = tempDir.resolve("report.csv");

        ReportWriter.write(summary(), ReportFormat.CSV, output);

        assertTrue(Files.readString(output).startsWith("section,key,value\n"));
    }

    @Test
    void rejectsNullFormat(@TempDir Path tempDir) {
        assertThrows(IllegalArgumentException.class,
                () -> ReportWriter.write(summary(), null, tempDir.resolve("report.json")));
    }

    @Test
    void reportFormatParsing() {
        assertEquals(ReportFormat.JSON, ReportFormat.from("JSON"));
        assertEquals(ReportFormat.CSV, ReportFormat.from(" csv "));
        assertThrows(IllegalArgumentException.class, () -> ReportFormat.from("xml"));
        assertThrows(IllegalArgumentException.class, () -> ReportFormat.from(null));
    }
}
