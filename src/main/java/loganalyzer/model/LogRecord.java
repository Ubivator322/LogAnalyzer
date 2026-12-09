package loganalyzer.model;

import java.time.Instant;

public record LogRecord(Instant timestamp, Level level, String source, String eventCode, String message) {
}
