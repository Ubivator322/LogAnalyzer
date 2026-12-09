package loganalyzer.output;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import loganalyzer.model.ErrorCodeCount;
import loganalyzer.model.FilterSpec;
import loganalyzer.model.Level;
import loganalyzer.model.Summary;

class TerminalFormatterTest {
    @Test
    void formatsSummary() {
        EnumMap<Level, Long> levels = new EnumMap<>(Level.class);
        for (Level level : Level.values()) {
            levels.put(level, 0L);
        }
        levels.put(Level.ERROR, 2L);

        Summary summary = new Summary(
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

        String text = TerminalFormatter.format(summary);

        assertTrue(text.contains("Файл: data/test.log"));
        assertTrue(text.contains("from=2026-09-01T00:00:00Z"));
        assertTrue(text.contains("Строк: всего=12, корректных=10, ошибочных=2"));
        assertTrue(text.contains("Событий после фильтрации: 2"));
        assertTrue(text.contains("ERROR: 2"));
        assertTrue(text.contains("api: 2"));
        assertTrue(text.contains("1. CODE: 2"));
        assertTrue(text.contains("Номера ошибочных строк: 3, 7"));
    }

    @Test
    void formatsEmptySections() {
        EnumMap<Level, Long> levels = new EnumMap<>(Level.class);
        for (Level level : Level.values()) {
            levels.put(level, 0L);
        }

        Summary summary = new Summary(
                "empty.log",
                FilterSpec.empty(),
                0,
                List.of(),
                0,
                levels,
                Map.of(),
                List.of(),
                10
        );

        String text = TerminalFormatter.format(summary);

        assertTrue(text.contains("from=нет, to=нет, level=нет, source=нет"));
        assertTrue(text.contains("По источникам:\n  нет"));
        assertTrue(text.contains("Top-10 кодов ошибок:\n  нет"));
        assertTrue(text.contains("Номера ошибочных строк: нет"));
    }
}
