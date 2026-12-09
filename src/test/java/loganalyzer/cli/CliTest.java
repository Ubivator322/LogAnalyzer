package loganalyzer.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliTest {
    private static final class Capture {
        private final ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
        private final PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
        private final PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8);

        private int run(String... args) {
            return new Cli(out, err).run(args);
        }

        private String out() {
            return outBytes.toString(StandardCharsets.UTF_8);
        }

        private String err() {
            return errBytes.toString(StandardCharsets.UTF_8);
        }
    }

    private static Path writeLog(Path path, List<String> lines) throws Exception {
        Files.writeString(path, String.join("\n", lines) + "\n");
        return path;
    }

    @Test
    void writesJsonReport(@TempDir Path tempDir) throws Exception {
        Path log = writeLog(tempDir.resolve("app.log"), List.of(
                "2026-09-01T00:00:00Z | INFO | api | OK | first",
                "2026-09-01T00:01:00Z | ERROR | api | FAIL | second",
                "bad line"
        ));
        Path output = tempDir.resolve("reports/report.json");
        Capture capture = new Capture();

        int code = capture.run("-i", log.toString(), "-n", "2", "-f", "json", "-o", output.toString());

        assertEquals(0, code);
        assertTrue(capture.out().contains("Событий после фильтрации: 2"));
        assertTrue(capture.out().contains("Отчёт сохранён"));
        String json = Files.readString(output);
        assertTrue(json.contains("\"valid_lines\": 2"));
        assertTrue(json.contains("\"invalid_lines\": 1"));
        assertTrue(json.contains("\"matched_events\": 2"));
        assertTrue(json.contains("\"invalid_line_numbers\": [3]"));
    }

    @Test
    void writesCsvReport(@TempDir Path tempDir) throws Exception {
        Path log = writeLog(tempDir.resolve("app.log"), List.of(
                "2026-09-01T00:00:00Z | ERROR | api | FAIL | message"
        ));
        Path output = tempDir.resolve("report.csv");
        Capture capture = new Capture();

        int code = capture.run("-i", log.toString(), "-f", "csv", "-o", output.toString());

        assertEquals(0, code);
        String csv = Files.readString(output);
        assertTrue(csv.startsWith("section,key,value\n"));
        assertTrue(csv.contains("by_level,ERROR,1"));
    }

    @Test
    void appliesFilters(@TempDir Path tempDir) throws Exception {
        Path log = writeLog(tempDir.resolve("app.log"), List.of(
                "2026-09-01T05:00:00Z | ERROR | a | X | before",
                "2026-09-01T06:00:00Z | ERROR | a | X | inside",
                "2026-09-01T12:00:00Z | ERROR | a | X | inside too",
                "2026-09-01T12:00:00Z | INFO | a | X | wrong level",
                "2026-09-01T12:00:00Z | ERROR | b | X | wrong source"
        ));
        Path output = tempDir.resolve("filtered.json");
        Capture capture = new Capture();

        int code = capture.run(
                "-i", log.toString(),
                "--from", "2026-09-01T06:00:00Z",
                "--to", "2026-09-02T00:00:00Z",
                "-l", "ERROR",
                "-s", "a",
                "-o", output.toString()
        );

        assertEquals(0, code);
        String json = Files.readString(output);
        assertTrue(json.contains("\"matched_events\": 2"));
        assertTrue(json.contains("\"level\": \"ERROR\""));
        assertTrue(json.contains("\"source\": \"a\""));
    }

    @Test
    void missingFileReturnsOne(@TempDir Path tempDir) {
        Capture capture = new Capture();

        int code = capture.run("-i", tempDir.resolve("missing.log").toString());

        assertEquals(1, code);
        assertTrue(capture.err().contains("не найден"));
    }

    @Test
    void emptyFileReturnsZero(@TempDir Path tempDir) throws Exception {
        Path log = tempDir.resolve("empty.log");
        Files.writeString(log, "");
        Capture capture = new Capture();

        int code = capture.run("-i", log.toString());

        assertEquals(0, code);
        assertTrue(capture.out().contains("Файл пуст"));
    }

    @Test
    void directoryReturnsOne(@TempDir Path tempDir) {
        Capture capture = new Capture();

        int code = capture.run("-i", tempDir.toString());

        assertEquals(1, code);
        assertTrue(capture.err().contains("папкой"));
    }

    @Test
    void helpReturnsZero() {
        Capture capture = new Capture();

        int code = capture.run("--help");

        assertEquals(0, code);
        assertTrue(capture.out().contains("Использование"));
    }

    @Test
    void invalidArgumentsReturnTwo() {
        Capture capture = new Capture();

        int code = capture.run("-i");

        assertEquals(2, code);
        assertTrue(capture.err().contains("Ошибка аргументов"));
    }

    @Test
    void sampleReportHasExpectedCounts(@TempDir Path tempDir) throws Exception {
        Path output = tempDir.resolve("sample.json");
        Capture capture = new Capture();

        int code = capture.run(
                "-i", "data/logs_events_sample.log",
                "-n", "3",
                "-o", output.toString()
        );

        assertEquals(0, code);
        String json = Files.readString(output);
        assertTrue(json.contains("\"valid_lines\": 1200"));
        assertTrue(json.contains("\"invalid_lines\": 9"));
        assertTrue(json.contains("\"event_code\": \"PAYMENT_TIMEOUT\""));
        assertTrue(json.contains("\"count\": 97"));
    }
}
