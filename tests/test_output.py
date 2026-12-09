import csv
import io
import json
from datetime import datetime, timezone

import pytest

from log_analyzer.models import FilterSpec, Summary
from log_analyzer.output import format_terminal, summary_to_dict, to_csv, to_json, write_report


def summary() -> Summary:
    return Summary(
        input_path="data/test.log",
        filters=FilterSpec(
            from_ts=datetime(2026, 9, 1, tzinfo=timezone.utc),
            to_ts=datetime(2026, 9, 2, tzinfo=timezone.utc),
            level="ERROR",
            source="api",
        ),
        valid_lines=10,
        invalid_lines=[3, 7],
        matched_events=2,
        by_level={
            "TRACE": 0,
            "DEBUG": 0,
            "INFO": 0,
            "WARN": 0,
            "ERROR": 2,
        },
        by_source={"api": 2},
        top_error_codes=[("CODE", 2)],
        top=5,
    )


def test_summary_to_dict_has_expected_structure() -> None:
    data = summary_to_dict(summary())

    assert data["input"] == "data/test.log"
    assert data["filters"]["from"] == "2026-09-01T00:00:00Z"
    assert data["filters"]["to"] == "2026-09-02T00:00:00Z"
    assert data["filters"]["level"] == "ERROR"
    assert data["filters"]["source"] == "api"
    assert data["totals"] == {
        "valid_lines": 10,
        "invalid_lines": 2,
        "total_lines": 12,
        "matched_events": 2,
    }
    assert data["top_error_codes"] == [{"event_code": "CODE", "count": 2}]
    assert data["invalid_line_numbers"] == [3, 7]


def test_json_is_valid_and_deterministic() -> None:
    first = to_json(summary())
    second = to_json(summary())

    assert first == second
    data = json.loads(first)
    assert data["by_level"]["ERROR"] == 2
    assert data["top"] == 5


def test_csv_contains_all_sections() -> None:
    rows = list(csv.reader(io.StringIO(to_csv(summary()))))
    assert rows[0] == ["section", "key", "value"]

    values = {(row[0], row[1]): row[2] for row in rows[1:]}
    assert values[("input", "path")] == "data/test.log"
    assert values[("filters", "from")] == "2026-09-01T00:00:00Z"
    assert values[("filters", "level")] == "ERROR"
    assert values[("filters", "source")] == "api"
    assert values[("totals", "valid_lines")] == "10"
    assert values[("totals", "invalid_lines")] == "2"
    assert values[("totals", "total_lines")] == "12"
    assert values[("by_level", "ERROR")] == "2"
    assert values[("by_source", "api")] == "2"
    assert values[("top_error_codes", "CODE")] == "2"
    assert values[("invalid_line_numbers", "3")] == ""


def test_terminal_summary() -> None:
    text = format_terminal(summary())

    assert "Файл: data/test.log" in text
    assert "Строк: всего=12, корректных=10, ошибочных=2" in text
    assert "Событий после фильтрации: 2" in text
    assert "ERROR: 2" in text
    assert "api: 2" in text
    assert "1. CODE: 2" in text
    assert "Номера ошибочных строк: 3, 7" in text


def test_terminal_summary_with_empty_sections() -> None:
    empty = Summary(
        input_path="empty.log",
        filters=FilterSpec(),
        valid_lines=0,
        invalid_lines=[],
        matched_events=0,
        by_level={"TRACE": 0, "DEBUG": 0, "INFO": 0, "WARN": 0, "ERROR": 0},
        by_source={},
        top_error_codes=[],
        top=10,
    )

    text = format_terminal(empty)
    assert "По источникам:\n  нет" in text
    assert "Top-10 кодов ошибок:\n  нет" in text
    assert "Номера ошибочных строк: нет" in text


def test_write_report_creates_parent_and_files(tmp_path) -> None:
    json_path = tmp_path / "nested" / "report.json"
    csv_path = tmp_path / "nested" / "report.csv"

    assert write_report(summary(), "json", str(json_path)) == json_path
    assert write_report(summary(), "csv", str(csv_path)) == csv_path
    assert json.loads(json_path.read_text(encoding="utf-8"))["totals"]["valid_lines"] == 10
    assert csv_path.read_text(encoding="utf-8").startswith("section,key,value\n")


def test_write_report_rejects_unknown_format(tmp_path) -> None:
    with pytest.raises(ValueError):
        write_report(summary(), "xml", str(tmp_path / "report.xml"))
