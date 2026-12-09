package loganalyzer.cli;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Instant;

import loganalyzer.model.Level;
import loganalyzer.output.ReportFormat;
import loganalyzer.parser.LogParseException;
import loganalyzer.parser.LogParser;

public record CliOptions(
        Path input,
        Instant from,
        Instant to,
        Level level,
        String source,
        int top,
        ReportFormat format,
        Path output,
        boolean help
) {
    public static CliOptions parse(String[] args) throws CliException {
        for (String arg : args) {
            if ("-h".equals(arg) || "--help".equals(arg)) {
                return new CliOptions(null, null, null, null, null, 10, ReportFormat.JSON, null, true);
            }
        }

        Path input = null;
        Instant from = null;
        Instant to = null;
        Level level = null;
        String source = null;
        int top = 10;
        ReportFormat format = ReportFormat.JSON;
        Path output = null;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "-i", "--input" -> input = parsePath(requireValue(args, ++i, arg), arg);
                case "--from" -> from = parseInstant(requireValue(args, ++i, arg), arg);
                case "--to" -> to = parseInstant(requireValue(args, ++i, arg), arg);
                case "-l", "--level" -> level = parseLevel(requireValue(args, ++i, arg));
                case "-s", "--source" -> source = requireValue(args, ++i, arg);
                case "-n", "--top" -> top = parseTop(requireValue(args, ++i, arg));
                case "-f", "--format" -> format = parseFormat(requireValue(args, ++i, arg));
                case "-o", "--output" -> output = parsePath(requireValue(args, ++i, arg), arg);
                default -> throw new CliException("неизвестный аргумент: " + arg);
            }
        }

        if (input == null) {
            throw new CliException("не указан обязательный параметр --input");
        }

        return new CliOptions(input, from, to, level, source, top, format, output, false);
    }

    public static String usage() {
        return """
                Использование:
                  log-analyzer -i INPUT [--from FROM] [--to TO]
                               [-l LEVEL] [-s SOURCE] [-n TOP]
                               [-f {json,csv}] [-o OUTPUT]

                Параметры:
                  -i, --input   путь к файлу журнала (обязательно)
                  --from        начало интервала, включительно, ISO 8601 UTC
                  --to          конец интервала, исключительно, ISO 8601 UTC
                  -l, --level   TRACE, DEBUG, INFO, WARN или ERROR
                  -s, --source  источник события
                  -n, --top     сколько кодов ошибок показать (по умолчанию 10)
                  -f, --format  json или csv (по умолчанию json)
                  -o, --output  путь для сохранения отчёта
                  -h, --help    показать эту справку
                """;
    }

    private static String requireValue(String[] args, int index, String option) throws CliException {
        if (index >= args.length) {
            throw new CliException("для " + option + " нужно значение");
        }
        return args[index];
    }

    private static Path parsePath(String value, String option) throws CliException {
        try {
            return Path.of(value);
        } catch (InvalidPathException exception) {
            throw new CliException("неверный путь для " + option + ": " + value);
        }
    }

    private static Instant parseInstant(String value, String option) throws CliException {
        try {
            return LogParser.parseTimestamp(value);
        } catch (LogParseException exception) {
            throw new CliException("неверный " + option + ": " + exception.getMessage());
        }
    }

    private static Level parseLevel(String value) throws CliException {
        try {
            return Level.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new CliException("неверный level: " + value);
        }
    }

    private static int parseTop(String value) throws CliException {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed <= 0) {
                throw new CliException("top должен быть больше 0");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new CliException("top должен быть целым числом: " + value);
        }
    }

    private static ReportFormat parseFormat(String value) throws CliException {
        try {
            return ReportFormat.from(value);
        } catch (IllegalArgumentException exception) {
            throw new CliException(exception.getMessage());
        }
    }
}
