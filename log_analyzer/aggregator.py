from __future__ import annotations

from collections import Counter
from typing import Dict, List, Tuple

from .models import FilterSpec, LogRecord, Summary
from .parser import LEVELS


class Aggregator:
    """Считает сводки по уже отфильтрованным событиям."""

    def __init__(self) -> None:
        self._by_level: Counter[str] = Counter()
        self._by_source: Counter[str] = Counter()
        self._error_codes: Counter[str] = Counter()
        self.matched_events = 0

    def add(self, record: LogRecord) -> None:
        self.matched_events += 1
        self._by_level[record.level] += 1
        self._by_source[record.source] += 1

        if record.level == "ERROR":
            self._error_codes[record.event_code] += 1

    def build(
        self,
        input_path: str,
        filters: FilterSpec,
        valid_lines: int,
        invalid_lines: List[int],
        top: int,
    ) -> Summary:
        by_level: Dict[str, int] = {
            level: self._by_level.get(level, 0) for level in LEVELS
        }
        by_source: Dict[str, int] = dict(sorted(self._by_source.items()))
        top_error_codes: List[Tuple[str, int]] = sorted(
            self._error_codes.items(),
            key=lambda item: (-item[1], item[0]),
        )[:top]

        return Summary(
            input_path=input_path,
            filters=filters,
            valid_lines=valid_lines,
            invalid_lines=list(invalid_lines),
            matched_events=self.matched_events,
            by_level=by_level,
            by_source=by_source,
            top_error_codes=top_error_codes,
            top=top,
        )
