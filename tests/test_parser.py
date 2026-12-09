from datetime import datetime, timezone

import pytest

from log_analyzer.parser import LEVELS, ParseError, parse_line, parse_timestamp


def test_valid_line() -> None:
    record = parse_line(
        "2026-09-01T00:08:59Z | WARN | auth-api | AUTH_LOGIN_OK | User session created\r\n"
    )

    assert record.timestamp == datetime(2026, 9, 1, 0, 8, 59, tzinfo=timezone.utc)
    assert record.level == "WARN"
    assert record.source == "auth-api"
    assert record.event_code == "AUTH_LOGIN_OK"
    assert record.message == "User session created"


def test_valid_fractional_timestamp_with_zero_offset() -> None:
    record = parse_line(
        "2026-09-01T00:08:59.123+00:00 | INFO | api | CODE | message"
    )

    assert record.timestamp.microsecond == 123000
    assert record.timestamp.tzinfo == timezone.utc


def test_bom_and_spaces_are_handled() -> None:
    record = parse_line(
        "\ufeff 2026-09-01T00:08:59Z | INFO | api | CODE | hello world "
    )

    assert record.source == "api"
    assert record.message == "hello world"


def test_all_levels_are_known() -> None:
    assert LEVELS == ("TRACE", "DEBUG", "INFO", "WARN", "ERROR")


@pytest.mark.parametrize(
    ("line", "expected"),
    [
        ("not-a-timestamp | ERROR | src | CODE | message", "неверный timestamp"),
        ("2026-09-01T00:00:00 | INFO | src | CODE | message", "часовой пояс"),
        ("2026-09-01T00:00:00+03:00 | INFO | src | CODE | message", "UTC"),
        ("2026-09-01T00:00:00Z | NOTICE | src | CODE | message", "level"),
        ("2026-09-01T00:00:00Z | info | src | CODE | message", "level"),
        ("2026-09-01T00:00:00Z | INFO | src | CODE", "5 полей"),
        ("2026-09-01T00:00:00Z | INFO | src | CODE | message | extra", "5 полей"),
        ("2026-09-01T00:00:00Z | INFO |  | CODE | message", "пустое поле"),
        ("", "5 полей"),
    ],
)
def test_invalid_lines(line: str, expected: str) -> None:
    with pytest.raises(ParseError) as error:
        parse_line(line)
    assert expected in str(error.value)


def test_parse_timestamp_returns_utc() -> None:
    parsed = parse_timestamp("2026-09-01T03:00:00+00:00")
    assert parsed.tzinfo == timezone.utc
    assert parsed.hour == 3
