package loganalyzer.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import loganalyzer.model.Level;
import loganalyzer.model.LogRecord;

class LogParserTest {
    @Test
    void parsesValidLine() throws Exception {
        LogRecord record = LogParser.parse(
                "2026-09-01T00:08:59Z | WARN | auth-api | AUTH_LOGIN_OK | User session created\r\n"
        );

        assertEquals(Instant.parse("2026-09-01T00:08:59Z"), record.timestamp());
        assertEquals(Level.WARN, record.level());
        assertEquals("auth-api", record.source());
        assertEquals("AUTH_LOGIN_OK", record.eventCode());
        assertEquals("User session created", record.message());
    }

    @Test
    void parsesFractionalTimestampWithZeroOffset() throws Exception {
        LogRecord record = LogParser.parse(
                "2026-09-01T00:08:59.123+00:00 | INFO | api | CODE | message"
        );

        assertEquals(123000000, record.timestamp().getNano());
        assertEquals(Instant.parse("2026-09-01T00:08:59.123Z"), record.timestamp());
    }

    @Test
    void handlesBomAndSpaces() throws Exception {
        LogRecord record = LogParser.parse(
                "\uFEFF 2026-09-01T00:08:59Z | INFO | api | CODE | hello world "
        );

        assertEquals("api", record.source());
        assertEquals("hello world", record.message());
    }

    @ParameterizedTest
    @MethodSource("invalidLines")
    void rejectsInvalidLines(String line, String expectedMessage) {
        LogParseException error = assertThrows(LogParseException.class, () -> LogParser.parse(line));
        assertTrue(error.getMessage().contains(expectedMessage), error.getMessage());
    }

    static Stream<Arguments> invalidLines() {
        return Stream.of(
                Arguments.of("not-a-timestamp | ERROR | src | CODE | message", "timestamp"),
                Arguments.of("2026-09-01T00:08:59 | INFO | src | CODE | message", "timestamp"),
                Arguments.of("2026-09-01T00:08:59+03:00 | INFO | src | CODE | message", "UTC"),
                Arguments.of("2026-09-01T00:08:59Z | NOTICE | src | CODE | message", "level"),
                Arguments.of("2026-09-01T00:08:59Z | info | src | CODE | message", "level"),
                Arguments.of("2026-09-01T00:08:59Z | INFO | src | CODE", "5 полей"),
                Arguments.of("2026-09-01T00:08:59Z | INFO | src | CODE | message | extra", "5 полей"),
                Arguments.of("2026-09-01T00:08:59Z | INFO |  | CODE | message", "пустое поле"),
                Arguments.of("", "5 полей")
        );
    }

    @Test
    void rejectsNullLine() {
        assertThrows(LogParseException.class, () -> LogParser.parse(null));
    }

    @Test
    void parseTimestampReturnsUtcInstant() throws Exception {
        Instant result = LogParser.parseTimestamp("2026-09-01T03:00:00+00:00");
        assertEquals(Instant.parse("2026-09-01T03:00:00Z"), result);
    }
}
