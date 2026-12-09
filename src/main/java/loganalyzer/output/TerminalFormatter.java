package loganalyzer.output;

import java.time.Instant;
import java.util.Map;

import loganalyzer.model.ErrorCodeCount;
import loganalyzer.model.Level;
import loganalyzer.model.Summary;

public final class TerminalFormatter {
    private TerminalFormatter() {
    }

    public static String format(Summary summary) {
        StringBuilder result = new StringBuilder();
        result.append("Файл: ").append(summary.inputPath()).append('\n');
        result.append("Фильтры: from=").append(timestampText(summary.filters().from()))
                .append(", to=").append(timestampText(summary.filters().to()))
                .append(", level=").append(valueText(summary.filters().level()))
                .append(", source=").append(valueText(summary.filters().source()))
                .append('\n');
        result.append("Строк: всего=").append(summary.totalLines())
                .append(", корректных=").append(summary.validLines())
                .append(", ошибочных=").append(summary.invalidLines().size())
                .append('\n');
        result.append("Событий после фильтрации: ").append(summary.matchedEvents()).append('\n');
        result.append("По уровням:\n");

        for (Level level : Level.values()) {
            result.append("  ").append(level.name()).append(": ")
                    .append(summary.byLevel().getOrDefault(level, 0L)).append('\n');
        }

        result.append("По источникам:\n");
        if (summary.bySource().isEmpty()) {
            result.append("  нет\n");
        } else {
            for (Map.Entry<String, Long> entry : summary.bySource().entrySet()) {
                result.append("  ").append(entry.getKey()).append(": ")
                        .append(entry.getValue()).append('\n');
            }
        }

        result.append("Top-").append(summary.top()).append(" кодов ошибок:\n");
        if (summary.topErrorCodes().isEmpty()) {
            result.append("  нет\n");
        } else {
            int index = 1;
            for (ErrorCodeCount item : summary.topErrorCodes()) {
                result.append("  ").append(index++).append(". ")
                        .append(item.code()).append(": ").append(item.count()).append('\n');
            }
        }

        if (summary.invalidLines().isEmpty()) {
            result.append("Номера ошибочных строк: нет\n");
        } else {
            result.append("Номера ошибочных строк: ")
                    .append(String.join(", ", summary.invalidLines().stream()
                            .map(String::valueOf)
                            .toList()))
                    .append('\n');
        }

        return result.toString();
    }

    private static String timestampText(Instant value) {
        return value == null ? "нет" : value.toString();
    }

    private static String valueText(Object value) {
        return value == null ? "нет" : value.toString();
    }
}
