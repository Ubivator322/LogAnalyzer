from datetime import datetime, timezone

from log_analyzer.aggregator import Aggregator
from log_analyzer.models import FilterSpec, LogRecord


def record(level: str, source: str, code: str) -> LogRecord:
    return LogRecord(
        timestamp=datetime(2026, 9, 1, tzinfo=timezone.utc),
        level=level,
        source=source,
        event_code=code,
        message="message",
    )


def test_counts_and_top_error_codes() -> None:
    aggregator = Aggregator()
    aggregator.add(record("ERROR", "b", "B"))
    aggregator.add(record("ERROR", "a", "A"))
    aggregator.add(record("ERROR", "a", "A"))
    aggregator.add(record("INFO", "b", "IGNORED"))

    summary = aggregator.build(
        input_path="data/test.log",
        filters=FilterSpec(),
        valid_lines=5,
        invalid_lines=[2, 3],
        top=2,
    )

    assert summary.valid_lines == 5
    assert summary.invalid_lines == [2, 3]
    assert summary.total_lines == 7
    assert summary.matched_events == 4
    assert summary.by_level == {
        "TRACE": 0,
        "DEBUG": 0,
        "INFO": 1,
        "WARN": 0,
        "ERROR": 3,
    }
    assert summary.by_source == {"a": 2, "b": 2}
    assert summary.top_error_codes == [("A", 2), ("B", 1)]


def test_top_limit_and_tie_break_by_code() -> None:
    aggregator = Aggregator()
    aggregator.add(record("ERROR", "api", "B"))
    aggregator.add(record("ERROR", "api", "A"))
    aggregator.add(record("ERROR", "api", "A"))
    aggregator.add(record("ERROR", "api", "B"))
    aggregator.add(record("ERROR", "api", "C"))

    summary = aggregator.build("log", FilterSpec(), 5, [], top=2)

    assert summary.top_error_codes == [("A", 2), ("B", 2)]


def test_no_events_returns_zero_summary() -> None:
    summary = Aggregator().build("log", FilterSpec(), 0, [1, 2], top=10)

    assert summary.matched_events == 0
    assert summary.by_source == {}
    assert summary.top_error_codes == []
    assert all(count == 0 for count in summary.by_level.values())
