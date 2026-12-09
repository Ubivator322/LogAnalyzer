from __future__ import annotations

import argparse
import sys
from pathlib import Path
from typing import Optional, Sequence

from .models import FilterSpec
from .output import format_terminal, write_report
from .parser import LEVELS, ParseError, parse_timestamp
from .service import analyze


def _timestamp_arg(value: str):
    try:
        return parse_timestamp(value)
    except ParseError as exc:
        raise argparse.ArgumentTypeError(str(exc)) from None


def _positive_int(value: str) -> int:
    try:
        number = int(value)
    except ValueError:
        raise argparse.ArgumentTypeError("top должен быть целым числом") from None
    if number <= 0:
        raise argparse.ArgumentTypeError("top должен быть больше 0")
    return number


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="log-analyzer",
        description="Анализатор журналов событий: фильтрация, сводка, JSON/CSV.",
    )
    parser.add_argument("-i", "--input", required=True, help="путь к файлу журнала")
    parser.add_argument("--from", dest="from_ts", type=_timestamp_arg,
                        help="начало интервала (включительно), ISO 8601 UTC")
    parser.add_argument("--to", dest="to_ts", type=_timestamp_arg,
                        help="конец интервала (исключительно), ISO 8601 UTC")
    parser.add_argument("-l", "--level", choices=LEVELS, help="уровень события")
    parser.add_argument("-s", "--source", help="источник события")
    parser.add_argument("-n", "--top", type=_positive_int, default=10,
                        help="сколько кодов ошибок показать (по умолчанию 10)")
    parser.add_argument("-f", "--format", choices=("json", "csv"), default="json",
                        help="формат сохраняемого отчёта (по умолчанию json)")
    parser.add_argument("-o", "--output", help="путь для сохранения отчёта")
    return parser


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)

    spec = FilterSpec(
        from_ts=args.from_ts,
        to_ts=args.to_ts,
        level=args.level,
        source=args.source,
    )

    if Path(args.input).is_dir():
        print("Ошибка: путь является папкой: " + args.input, file=sys.stderr)
        return 1

    try:
        summary = analyze(args.input, spec, args.top)
    except FileNotFoundError:
        print("Ошибка: файл не найден: " + args.input, file=sys.stderr)
        return 1
    except IsADirectoryError:
        print("Ошибка: путь является папкой: " + args.input, file=sys.stderr)
        return 1
    except OSError as exc:
        print("Ошибка чтения файла: " + str(exc), file=sys.stderr)
        return 1

    if summary.total_lines == 0:
        print("Файл пуст: " + args.input)

    print(format_terminal(summary))

    if args.output:
        try:
            path = write_report(summary, args.format, args.output)
        except (OSError, ValueError) as exc:
            print("Ошибка записи отчёта: " + str(exc), file=sys.stderr)
            return 1
        print("Отчёт сохранён: " + str(path))

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
