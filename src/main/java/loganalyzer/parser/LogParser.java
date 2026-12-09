package loganalyzer.parser;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import loganalyzer.model.Level;
import loganalyzer.model.LogRecord;

public final class LogParser {
    private static final int FIELD_COUNT = 5;

    private LogParser() {
    }

    public static LogRecord parse(String line) throws LogParseException {
        if (line == null) {
            throw new LogParseException("пустая строка");
        }

        String text = line.strip();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }

        String[] parts = text.split("\\|", -1);
        if (parts.length != FIELD_COUNT) {
            throw new LogParseException("ожидалось 5 полей, найдено " + parts.length);
        }

        String[] values = new String[FIELD_COUNT];
        for (int i = 0; i < FIELD_COUNT; i++) {
            values[i] = parts[i].trim();
            if (values[i].isEmpty()) {
                throw new LogParseException("пустое поле");
            }
        }

        Instant timestamp = parseTimestamp(values[0]);

        Level level;
        try {
            level = Level.valueOf(values[1]);
        } catch (IllegalArgumentException exception) {
            throw new LogParseException("неверный level: " + values[1]);
        }

        return new LogRecord(timestamp, level, values[2], values[3], values[4]);
    }

    public static Instant parseTimestamp(String value) throws LogParseException {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            throw new LogParseException("пустой timestamp");
        }

        try {
            OffsetDateTime parsed = OffsetDateTime.parse(text);
            if (!ZoneOffset.UTC.equals(parsed.getOffset())) {
                throw new LogParseException("timestamp должен быть в UTC");
            }
            return parsed.toInstant();
        } catch (DateTimeParseException exception) {
            throw new LogParseException("неверный timestamp: " + text);
        }
    }
}
