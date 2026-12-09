import json

import pytest

from log_analyzer.cli import main


def write_log(path, lines):
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return path


def test_cli_writes_json_report(tmp_path, capsys) -> None:
    log = write_log(
        tmp_path / "app.log",
        [
            "2026-09-01T00:00:00Z | INFO | api | OK | first",
            "2026-09-01T00:01:00Z | ERROR | api | FAIL | second",
            "bad line",
        ],
    )
    output = tmp_path / "reports" / "report.json"

    code = main([
        "-i", str(log),
        "-n", "2",
        "-f", "json",
        "-o", str(output),
    ])

    assert code == 0
    assert "Событий после фильтрации: 2" in capsys.readouterr().out
    assert output.exists()

    data = json.loads(output.read_text(encoding="utf-8"))
    assert data["totals"]["valid_lines"] == 2
    assert data["totals"]["invalid_lines"] == 1
    assert data["totals"]["matched_events"] == 2
    assert data["invalid_line_numbers"] == [3]


def test_cli_writes_csv_report(tmp_path) -> None:
    log = write_log(
        tmp_path / "app.log",
        ["2026-09-01T00:00:00Z | ERROR | api | FAIL | message"],
    )
    output = tmp_path / "report.csv"

    code = main(["-i", str(log), "-f", "csv", "-o", str(output)])

    assert code == 0
    assert output.read_text(encoding="utf-8").startswith("section,key,value\n")
    assert "by_level,ERROR,1" in output.read_text(encoding="utf-8")


def test_cli_applies_filters(tmp_path) -> None:
    log = write_log(
        tmp_path / "app.log",
        [
            "2026-09-01T05:00:00Z | ERROR | a | X | before",
            "2026-09-01T06:00:00Z | ERROR | a | X | inside",
            "2026-09-01T12:00:00Z | ERROR | a | X | inside too",
            "2026-09-01T12:00:00Z | INFO | a | X | wrong level",
            "2026-09-01T12:00:00Z | ERROR | b | X | wrong source",
        ],
    )
    output = tmp_path / "filtered.json"

    code = main([
        "-i", str(log),
        "--from", "2026-09-01T06:00:00Z",
        "--to", "2026-09-02T00:00:00Z",
        "-l", "ERROR",
        "-s", "a",
        "-o", str(output),
    ])

    assert code == 0
    data = json.loads(output.read_text(encoding="utf-8"))
    assert data["totals"]["matched_events"] == 2
    assert data["filters"]["level"] == "ERROR"
    assert data["filters"]["source"] == "a"


def test_cli_missing_file(tmp_path, capsys) -> None:
    code = main(["-i", str(tmp_path / "missing.log")])

    captured = capsys.readouterr()
    assert code == 1
    assert "не найден" in captured.err


def test_cli_empty_file(tmp_path, capsys) -> None:
    log = tmp_path / "empty.log"
    log.write_text("", encoding="utf-8")

    code = main(["-i", str(log)])

    captured = capsys.readouterr()
    assert code == 0
    assert "Файл пуст" in captured.out


def test_cli_directory_input(tmp_path, capsys) -> None:
    code = main(["-i", str(tmp_path)])

    captured = capsys.readouterr()
    assert code == 1
    assert "папкой" in captured.err


def test_cli_invalid_timestamp_is_argparse_error(tmp_path, capsys) -> None:
    log = tmp_path / "app.log"
    log.write_text("", encoding="utf-8")

    with pytest.raises(SystemExit) as error:
        main(["-i", str(log), "--from", "not-a-timestamp"])

    assert error.value.code == 2
    assert "timestamp" in capsys.readouterr().err


def test_cli_invalid_top_is_argparse_error(tmp_path) -> None:
    log = tmp_path / "app.log"
    log.write_text("", encoding="utf-8")

    with pytest.raises(SystemExit) as error:
        main(["-i", str(log), "--top", "0"])

    assert error.value.code == 2


def test_cli_sample_report(sample_log, tmp_path) -> None:
    output = tmp_path / "sample_report.json"

    code = main([
        "-i", str(sample_log),
        "-n", "3",
        "-f", "json",
        "-o", str(output),
    ])

    assert code == 0
    data = json.loads(output.read_text(encoding="utf-8"))
    assert data["totals"]["valid_lines"] == 1200
    assert data["totals"]["invalid_lines"] == 9
    assert data["totals"]["matched_events"] == 1200
    assert data["top_error_codes"] == [
        {"event_code": "PAYMENT_TIMEOUT", "count": 97},
        {"event_code": "ORDER_REJECTED", "count": 88},
        {"event_code": "HTTP_502", "count": 86},
    ]
