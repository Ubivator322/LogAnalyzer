from __future__ import annotations

from pathlib import Path
from typing import List, Union

from .aggregator import Aggregator
from .filters import matches
from .models import FilterSpec, Summary
from .parser import ParseError, parse_line


def analyze(input_path: Union[str, Path], filters: FilterSpec, top: int) -> Summary:
    """Читает файл построчно и сразу считает сводку, не храня строки в памяти."""
    path = Path(input_path)
    valid_lines = 0
    invalid_lines: List[int] = []
    aggregator = Aggregator()

    with path.open("r", encoding="utf-8", errors="replace") as file:
        for line_number, line in enumerate(file, start=1):
            try:
                record = parse_line(line)
            except ParseError:
                invalid_lines.append(line_number)
                continue

            valid_lines += 1
            if matches(record, filters):
                aggregator.add(record)

    return aggregator.build(
        input_path=str(input_path),
        filters=filters,
        valid_lines=valid_lines,
        invalid_lines=invalid_lines,
        top=top,
    )
