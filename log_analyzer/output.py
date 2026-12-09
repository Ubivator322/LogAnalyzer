from __future__ import annotations

import csv
import io
import json
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, Optional

from .models import Summary


def _iso(value: Optional[datetime]) -> Optional[str]:
    if value is None:
        return None
    return value.astimezone(timezone.utc).isoformat().replace("+00:00", "Z")


def summary_to_dict(summary: Summary) -> Dict[str, object]:
    return {
        "input": summary.input_path,
        "filters": {
            "from": _iso(summary.filters.from_ts),
            "to": _iso(summary.filters.to_ts),
            "level": summary.filters.level,
            "source": summary.filters.source,
        },
        "totals": {
            "valid_lines": summary.valid_lines,
            "invalid_lines": len(summary.invalid_lines),
            "total_lines": summary.total_lines,
            "matched_events": summary.matched_events,
        },
        "by_level": dict(summary.by_level),
        "by_source": dict(summary.by_source),
        "top_error_codes": [
            {"event_code": code, "count": count}
            for code, count in summary.top_error_codes
        ],
        "invalid_line_numbers": list(summary.invalid_lines),
        "top": summary.top,
    }


def to_json(summary: Summary) -> str:
    return json.dumps(summary_to_dict(summary), ensure_ascii=False, indent=2) + "\n"


def to_csv(summary: Summary) -> str:
    buffer = io.StringIO()
    writer = csv.writer(buffer, lineterminator="\n")
    writer.writerow(["section", "key", "value"])

    writer.writerow(["input", "path", summary.input_path])
    filter_values = (
        ("from", _iso(summary.filters.from_ts)),
        ("to", _iso(summary.filters.to_ts)),
        ("level", summary.filters.level),
        ("source", summary.filters.source),
    )
    for key, value in filter_values:
        writer.writerow(["filters", key, "" if value is None else value])

    writer.writerow(["totals", "valid_lines", summary.valid_lines])
    writer.writerow(["totals", "invalid_lines", len(summary.invalid_lines)])
    writer.writerow(["totals", "total_lines", summary.total_lines])
    writer.writerow(["totals", "matched_events", summary.matched_events])

    for level, count in summary.by_level.items():
        writer.writerow(["by_level", level, count])
    for source, count in summary.by_source.items():
        writer.writerow(["by_source", source, count])
    for code, count in summary.top_error_codes:
        writer.writerow(["top_error_codes", code, count])
    for line_number in summary.invalid_lines:
        writer.writerow(["invalid_line_numbers", line_number, ""])
    writer.writerow(["top", "limit", summary.top])

    return buffer.getvalue()


def format_terminal(summary: Summary) -> str:
    def display(value: Optional[str]) -> str:
        return "нет" if value is None else value

    lines = [
        "Файл: " + summary.input_path,
        "Фильтры: from={}, to={}, level={}, source={}".format(
            display(_iso(summary.filters.from_ts)),
            display(_iso(summary.filters.to_ts)),
            display(summary.filters.level),
            display(summary.filters.source),
        ),
        "Строк: всего={}, корректных={}, ошибочных={}".format(
            summary.total_lines,
            summary.valid_lines,
            len(summary.invalid_lines),
        ),
        "Событий после фильтрации: " + str(summary.matched_events),
        "По уровням:",
    ]

    for level, count in summary.by_level.items():
        lines.append(f"  {level}: {count}")

    lines.append("По источникам:")
    if summary.by_source:
        for source, count in summary.by_source.items():
            lines.append(f"  {source}: {count}")
    else:
        lines.append("  нет")

    lines.append(f"Top-{summary.top} кодов ошибок:")
    if summary.top_error_codes:
        for index, (code, count) in enumerate(summary.top_error_codes, start=1):
            lines.append(f"  {index}. {code}: {count}")
    else:
        lines.append("  нет")

    if summary.invalid_lines:
        lines.append(
            "Номера ошибочных строк: "
            + ", ".join(str(number) for number in summary.invalid_lines)
        )
    else:
        lines.append("Номера ошибочных строк: нет")

    return "\n".join(lines)


def write_report(summary: Summary, fmt: str, output_path: str) -> Path:
    path = Path(output_path)
    path.parent.mkdir(parents=True, exist_ok=True)

    if fmt == "json":
        content = to_json(summary)
    elif fmt == "csv":
        content = to_csv(summary)
    else:
        raise ValueError("неизвестный формат отчёта: " + fmt)

    path.write_text(content, encoding="utf-8")
    return path
