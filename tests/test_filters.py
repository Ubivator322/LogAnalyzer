from datetime import datetime, timezone

from log_analyzer.filters import matches
from log_analyzer.models import FilterSpec, LogRecord


def record(hour: int, level: str = "INFO", source: str = "api") -> LogRecord:
    return LogRecord(
        timestamp=datetime(2026, 9, 1, hour, tzinfo=timezone.utc),
        level=level,
        source=source,
        event_code="CODE",
        message="message",
    )


def test_no_filters() -> None:
    assert matches(record(10), FilterSpec())


def test_from_is_inclusive() -> None:
    spec = FilterSpec(from_ts=datetime(2026, 9, 1, 10, tzinfo=timezone.utc))

    assert matches(record(10), spec)
    assert not matches(record(9), spec)


def test_to_is_exclusive() -> None:
    spec = FilterSpec(to_ts=datetime(2026, 9, 1, 10, tzinfo=timezone.utc))

    assert matches(record(9), spec)
    assert not matches(record(10), spec)


def test_level_and_source_are_combined_with_and() -> None:
    spec = FilterSpec(level="ERROR", source="payment")

    assert matches(record(10, level="ERROR", source="payment"), spec)
    assert not matches(record(10, level="ERROR", source="auth"), spec)
    assert not matches(record(10, level="INFO", source="payment"), spec)


def test_all_filters_together() -> None:
    spec = FilterSpec(
        from_ts=datetime(2026, 9, 1, 10, tzinfo=timezone.utc),
        to_ts=datetime(2026, 9, 1, 12, tzinfo=timezone.utc),
        level="ERROR",
        source="payment",
    )

    assert matches(record(10, level="ERROR", source="payment"), spec)
    assert matches(record(11, level="ERROR", source="payment"), spec)
    assert not matches(record(9, level="ERROR", source="payment"), spec)
    assert not matches(record(12, level="ERROR", source="payment"), spec)
