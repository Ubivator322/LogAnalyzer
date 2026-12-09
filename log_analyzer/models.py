from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from typing import Dict, List, Optional, Tuple


@dataclass(frozen=True)
class LogRecord:
    timestamp: datetime
    level: str
    source: str
    event_code: str
    message: str


@dataclass(frozen=True)
class FilterSpec:
    from_ts: Optional[datetime] = None
    to_ts: Optional[datetime] = None
    level: Optional[str] = None
    source: Optional[str] = None


@dataclass
class Summary:
    input_path: str
    filters: FilterSpec
    valid_lines: int
    invalid_lines: List[int]
    matched_events: int
    by_level: Dict[str, int]
    by_source: Dict[str, int]
    top_error_codes: List[Tuple[str, int]]
    top: int

    @property
    def total_lines(self) -> int:
        return self.valid_lines + len(self.invalid_lines)
