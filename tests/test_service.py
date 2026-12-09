from datetime import datetime, timezone
from pathlib import Path

import pytest

from log_analyzer.models import FilterSpec
from log_analyzer.service import analyze

SAMPLE_LOG = Path(__file__).resolve().parents[1] / "data" / "logs_events_sample.log"


def test_sample_log_counts() -> None:
    summary = analyze(SAMPLE_LOG, FilterSpec(), 10)

    assert summary.valid_lines == 1200
    assert summary.invalid_lines == [36, 161, 281, 411, 551, 691, 831, 971, 1111]
    assert summary.total_lines == 1209
    assert summary.matched_events == 1200
    assert summary.by_level == {
        "TRACE": 0,
        "DEBUG": 139,
        "INFO": 437,
        "WARN": 149,
        "ERROR": 475,
    }
    assert summary.by_source == {
        "auth-api": 251,
        "gateway": 112,
        "inventory-api": 317,
        "orders-api": 286,
        "payment-worker": 234,
    }
    assert summary.top_error_codes[0] == ("PAYMENT_TIMEOUT", 97)


def test_filters_are_combined(tmp_path) -> None:
    log = tmp_path / "filter.log"
    log.write_text(
        "\n".join(
            [
                "2026-09-01T05:00:00Z | INFO | a | X | before",
                "2026-09-01T06:00:00Z | ERROR | a | X | from is inclusive",
                "2026-09-01T12:00:00Z | ERROR | a | X | inside",
                "2026-09-02T00:00:00Z | ERROR | a | X | to is exclusive",
                "2026-09-01T12:00:00Z | ERROR | b | Y | wrong source",
                "bad line",
            ]
        )
        + "\n",
        encoding="utf-8",
    )

    summary = analyze(
        log,
        FilterSpec(
            from_ts=datetime(2026, 9, 1, 6, tzinfo=timezone.utc),
            to_ts=datetime(2026, 9, 2, tzinfo=timezone.utc),
            level="ERROR",
            source="a",
        ),
        5,
    )

    assert summary.valid_lines == 5
    assert summary.invalid_lines == [6]
    assert summary.matched_events == 2
    assert summary.by_level["ERROR"] == 2
    assert summary.by_source == {"a": 2}
    assert summary.top_error_codes == [("X", 2)]


def test_empty_file(tmp_path) -> None:
    log = tmp_path / "empty.log"
    log.write_text("", encoding="utf-8")

    summary = analyze(log, FilterSpec(), 10)

    assert summary.total_lines == 0
    assert summary.valid_lines == 0
    assert summary.invalid_lines == []
    assert summary.matched_events == 0


def test_missing_file_raises(tmp_path) -> None:
    with pytest.raises(FileNotFoundError):
        analyze(tmp_path / "missing.log", FilterSpec(), 10)


def test_only_invalid_lines(tmp_path) -> None:
    log = tmp_path / "invalid.log"
    log.write_text("bad one\nbad two\n", encoding="utf-8")

    summary = analyze(log, FilterSpec(), 10)

    assert summary.valid_lines == 0
    assert summary.invalid_lines == [1, 2]
    assert summary.total_lines == 2
    assert summary.matched_events == 0


def test_large_file_is_processed_to_the_end(tmp_path) -> None:
    log = tmp_path / "large.log"
    line = "2026-09-01T00:00:00Z | INFO | api | CODE | message\n"
    log.write_text(line * 5000, encoding="utf-8")

    summary = analyze(log, FilterSpec(), 10)

    assert summary.valid_lines == 5000
    assert summary.invalid_lines == []
    assert summary.matched_events == 5000
    assert summary.by_level["INFO"] == 5000
