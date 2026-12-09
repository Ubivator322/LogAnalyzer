from __future__ import annotations

from .models import FilterSpec, LogRecord


def matches(record: LogRecord, spec: FilterSpec) -> bool:
    """Все фильтры объединяются через И. from включительно, to исключительно."""
    if spec.from_ts is not None and record.timestamp < spec.from_ts:
        return False
    if spec.to_ts is not None and record.timestamp >= spec.to_ts:
        return False
    if spec.level is not None and record.level != spec.level:
        return False
    if spec.source is not None and record.source != spec.source:
        return False
    return True
