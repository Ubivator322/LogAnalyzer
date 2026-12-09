# Анализатор журналов событий

CLI-приложение для анализа больших журналов без загрузки всего файла в память.

## Бизнес-задача

Службе поддержки нужно быстро находить частые ошибки и их источники в журналах нескольких компонентов. Приложение читает журнал построчно, отбрасывает повреждённые строки, применяет фильтры и строит сводку.

## Что реализовано

- приём пути к файлу и параметров через CLI;
- построчное чтение файла;
- фильтрация по времени, уровню и источнику;
- подсчёт корректных и ошибочных строк;
- сводка по уровням и источникам;
- top-N кодов ошибок;
- вывод сводки в терминал;
- сохранение JSON и CSV;
- обработка пустого и отсутствующего файла;
- автоматические тесты и HTML-отчёты.

## Формат входа

Строка журнала:

```
timestamp | level | source | eventCode | message
```

Правила:

- ровно 5 полей, разделитель `|`;
- `|` внутри полей запрещён;
- `timestamp` — ISO 8601 UTC: `Z` или `+00:00`;
- `level` — строго `TRACE`, `DEBUG`, `INFO`, `WARN` или `ERROR`;
- все поля непустые;
- пустые строки и строки с лишними `|` считаются ошибочными.

Пример корректной строки:

```
2026-09-01T00:08:59Z | WARN | auth-api | AUTH_LOGIN_OK | User session created
```

## Установка и запуск

### WSL / Linux

```bash
python3 -m pip install -r requirements-dev.txt
python3 -m log_analyzer -i data/logs_events_sample.log
```

### Windows

```bat
python -m pip install -r requirements-dev.txt
python -m log_analyzer -i data/logs_events_sample.log
```

Запуск не требует установки самого приложения: используется модуль `python -m log_analyzer`.

## CLI

```
python -m log_analyzer -i INPUT [--from FROM] [--to TO]
                       [-l LEVEL] [-s SOURCE] [-n TOP]
                       [-f {json,csv}] [-o OUTPUT]
```

| Параметр | Значение |
|---|---|
| `-i`, `--input` | путь к журналу, обязателен |
| `--from` | начало интервала, включительно, ISO 8601 UTC |
| `--to` | конец интервала, исключительно, ISO 8601 UTC |
| `-l`, `--level` | `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR` |
| `-s`, `--source` | источник события, точное совпадение |
| `-n`, `--top` | сколько кодов ошибок показать, по умолчанию 10 |
| `-f`, `--format` | `json` или `csv`, по умолчанию `json` |
| `-o`, `--output` | путь для сохранения отчёта |

Фильтры объединяются через **И**. `from` включается в интервал, `to` — нет.

Терминальная сводка выводится всегда. Если указан `--output`, дополнительно сохраняется отчёт в выбранном формате. Родительские папки создаются автоматически.

## Примеры

### 1. Полная сводка по приложенному журналу

```bash
python -m log_analyzer -i data/logs_events_sample.log -n 5
```

Ожидаемые цифры:

- всего строк: 1209;
- корректных: 1200;
- ошибочных: 9;
- события после фильтрации: 1200;
- `PAYMENT_TIMEOUT` — 97, `ORDER_REJECTED` — 88, `HTTP_502` — 86.

### 2. ERROR от payment-worker за 1 сентября, JSON

```bash
python -m log_analyzer \
  -i data/logs_events_sample.log \
  --from 2026-09-01T00:00:00Z \
  --to 2026-09-02T00:00:00Z \
  -l ERROR \
  -s payment-worker \
  -n 3 \
  -f json \
  -o examples/filtered_report.json
```

Результат: 5 событий, `PAYMENT_TIMEOUT` — 4, `PAYMENT_DECLINED` — 1.

### 3. WARN от inventory-api, CSV

```bash
python -m log_analyzer \
  -i data/logs_events_sample.log \
  -l WARN \
  -s inventory-api \
  -n 3 \
  -f csv \
  -o examples/warn_inventory_report.csv
```

Результат: 54 события, все уровня `WARN`, источник `inventory-api`.

### 4. Пустой и отсутствующий файл

```bash
python -m log_analyzer -i empty.log
# Файл пуст: empty.log
# сводка с нулями, код возврата 0

python -m log_analyzer -i missing.log
# Ошибка: файл не найден: missing.log
# код возврата 1
```

## Что содержит сводка

- `valid_lines` — количество корректных строк;
- `invalid_line_numbers` — номера ошибочных строк (обрабатываются все строки до конца файла);
- `matched_events` — события после фильтров;
- `by_level` — количество по каждому из пяти уровней, включая нули;
- `by_source` — количество по источникам, которые встретились после фильтра;
- `top_error_codes` — коды только уровня `ERROR`, по убыванию количества.

Сортировка детерминирована:

- уровни идут в порядке `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR`;
- источники — по алфавиту;
- коды ошибок — по убыванию количества, при равенстве по алфавиту.

## Архитектура

```
log_analyzer/
├── models.py      — LogRecord, FilterSpec, Summary
├── parser.py      — разбор строки и timestamp
├── filters.py     — фильтрация по времени, уровню, источнику
├── aggregator.py  — счётчики уровней, источников, кодов ошибок
├── service.py     — построчное чтение файла и сборка Summary
├── output.py      — терминал, JSON, CSV
├── cli.py         — argparse и оркестрация
└── __main__.py    — запуск через python -m log_analyzer
```

`service.py` не хранит строки: он читает файл через `for line in file`, обновляет счётчики и запоминает только номера ошибочных строк. Поэтому память не растёт пропорционально размеру журнала.

## Тесты и покрытие

Запуск одной командой:

### WSL / Linux

```bash
bash run_tests.sh
```

### Windows

```bat
run_tests.bat
```

Или вручную:

```bash
python -m pytest --cov=log_analyzer --cov-report=term-missing \
  --cov-report=html --html=report.html --self-contained-html
```

Результат:

- **44 теста**, все проходят;
- **покрытие 94%** по пакету `log_analyzer`;
- исключений из подсчёта нет; `__main__.py` — тонкая точка входа, но также входит в отчёт.

HTML-отчёты:

- покрытие: `htmlcov/index.html`;
- тесты: `report.html`.

Покрыты: корректные и повреждённые строки, неверные timestamp и level, пустые поля, пустой и отсутствующий файл, границы дат, сочетание фильтров, top-N, JSON/CSV, только повреждённые данные, большой файл.

## Примеры отчётов

- `examples/sample_report.json` — полная сводка JSON;
- `examples/sample_report.csv` — полная сводка CSV;
- `examples/filtered_report.json` — ERROR от payment-worker;
- `examples/warn_inventory_report.json` — WARN от inventory-api;
- `examples/warn_inventory_report.csv` — тот же отчёт в CSV.

## Ограничения

- журнал должен быть в UTF-8;
- `level` и `source` сравниваются точно, без приведения регистра;
- timestamp должен быть в UTC;
- ошибки разбора сохраняются только как номера строк, без текста причины;
- приложение однопоточное;
- HTTP API, базы данных и графического интерфейса нет — только CLI.

## Коды возврата

| Код | Значение |
|---|---|
| `0` | успешно, включая пустой файл |
| `1` | файл не найден, это папка или ошибка чтения/записи |
| `2` | неверные аргументы CLI |
