from __future__ import annotations

from datetime import datetime, timezone
from typing import Tuple

from .models import LogRecord

LEVELS: Tuple[str, ...] = ("TRACE", "DEBUG", "INFO", "WARN", "ERROR")


class ParseError(ValueError):
    """Строка журнала не соответствует формату."""


def parse_timestamp(value: str) -> datetime:
    text = value.strip()
    if not text:
        raise ParseError("пустой timestamp")

    normalized = text[:-1] + "+00:00" if text.endswith("Z") else text
    try:
        parsed = datetime.fromisoformat(normalized)
    except ValueError:
        raise ParseError("неверный timestamp: " + text) from None

    if parsed.tzinfo is None:
        raise ParseError("timestamp должен содержать часовой пояс UTC")
    if parsed.utcoffset() != timezone.utc.utcoffset(parsed):
        raise ParseError("timestamp должен быть в UTC")

    return parsed.astimezone(timezone.utc)


def parse_line(line: str) -> LogRecord:
    text = line.rstrip("\r\n")
    if text.startswith("\ufeff"):
        text = text[1:]

    parts = [part.strip() for part in text.split("|")]
    if len(parts) != 5:
        raise ParseError(f"ожидалось 5 полей, найдено {len(parts)}")
    if any(not part for part in parts):
        raise ParseError("пустое поле")

    timestamp_text, level, source, event_code, message = parts
    timestamp = parse_timestamp(timestamp_text)

    if level not in LEVELS:
        raise ParseError("неверный level: " + level)

    return LogRecord(
        timestamp=timestamp,
        level=level,
        source=source,
        event_code=event_code,
        message=message,
    )
