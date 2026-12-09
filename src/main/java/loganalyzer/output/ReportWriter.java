package loganalyzer.output;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import loganalyzer.model.ErrorCodeCount;
import loganalyzer.model.Level;
import loganalyzer.model.Summary;

public final class ReportWriter {
    private ReportWriter() {
    }

    public static String toJson(Summary summary) {
        StringBuilder result = new StringBuilder();
        result.append("{\n");
        result.append("  \"input\": ").append(quoted(summary.inputPath())).append(",\n");
        result.append("  \"filters\": {\n");
        result.append("    \"from\": ").append(timestampJson(summary.filters().from())).append(",\n");
        result.append("    \"to\": ").append(timestampJson(summary.filters().to())).append(",\n");
        result.append("    \"level\": ").append(nullableJson(
                summary.filters().level() == null ? null : summary.filters().level().name())).append(",\n");
        result.append("    \"source\": ").append(nullableJson(summary.filters().source())).append('\n');
        result.append("  },\n");

        result.append("  \"totals\": {\n");
        result.append("    \"valid_lines\": ").append(summary.validLines()).append(",\n");
        result.append("    \"invalid_lines\": ").append(summary.invalidLines().size()).append(",\n");
        result.append("    \"total_lines\": ").append(summary.totalLines()).append(",\n");
        result.append("    \"matched_events\": ").append(summary.matchedEvents()).append('\n');
        result.append("  },\n");

        result.append("  \"by_level\": {\n");
        Level[] levels = Level.values();
        for (int i = 0; i < levels.length; i++) {
            Level level = levels[i];
            result.append("    ").append(quoted(level.name())).append(": ")
                    .append(summary.byLevel().getOrDefault(level, 0L));
            result.append(i == levels.length - 1 ? "\n" : ",\n");
        }
        result.append("  },\n");

        result.append("  \"by_source\": {\n");
        int sourceIndex = 0;
        for (Map.Entry<String, Long> entry : summary.bySource().entrySet()) {
            result.append("    ").append(quoted(entry.getKey())).append(": ").append(entry.getValue());
            result.append(++sourceIndex == summary.bySource().size() ? "\n" : ",\n");
        }
        result.append("  },\n");

        List<ErrorCodeCount> topCodes = summary.topErrorCodes();
        result.append("  \"top_error_codes\": [");
        if (topCodes.isEmpty()) {
            result.append("],\n");
        } else {
            result.append('\n');
            for (int i = 0; i < topCodes.size(); i++) {
                ErrorCodeCount item = topCodes.get(i);
                result.append("    {\n");
                result.append("      \"event_code\": ").append(quoted(item.code())).append(",\n");
                result.append("      \"count\": ").append(item.count()).append('\n');
                result.append(i == topCodes.size() - 1 ? "    }\n" : "    },\n");
            }
            result.append("  ],\n");
        }

        result.append("  \"invalid_line_numbers\": [");
        List<Integer> invalidLines = summary.invalidLines();
        for (int i = 0; i < invalidLines.size(); i++) {
            result.append(invalidLines.get(i));
            if (i < invalidLines.size() - 1) {
                result.append(", ");
            }
        }
        result.append("],\n");
        result.append("  \"top\": ").append(summary.top()).append('\n');
        result.append("}\n");
        return result.toString();
    }

    public static String toCsv(Summary summary) {
        StringBuilder result = new StringBuilder();
        csvRow(result, "section", "key", "value");
        csvRow(result, "input", "path", summary.inputPath());

        csvRow(result, "filters", "from", timestampText(summary.filters().from()));
        csvRow(result, "filters", "to", timestampText(summary.filters().to()));
        csvRow(result, "filters", "level",
                summary.filters().level() == null ? "" : summary.filters().level().name());
        csvRow(result, "filters", "source",
                summary.filters().source() == null ? "" : summary.filters().source());

        csvRow(result, "totals", "valid_lines", String.valueOf(summary.validLines()));
        csvRow(result, "totals", "invalid_lines", String.valueOf(summary.invalidLines().size()));
        csvRow(result, "totals", "total_lines", String.valueOf(summary.totalLines()));
        csvRow(result, "totals", "matched_events", String.valueOf(summary.matchedEvents()));

        for (Map.Entry<Level, Long> entry : summary.byLevel().entrySet()) {
            csvRow(result, "by_level", entry.getKey().name(), String.valueOf(entry.getValue()));
        }
        for (Map.Entry<String, Long> entry : summary.bySource().entrySet()) {
            csvRow(result, "by_source", entry.getKey(), String.valueOf(entry.getValue()));
        }
        for (ErrorCodeCount item : summary.topErrorCodes()) {
            csvRow(result, "top_error_codes", item.code(), String.valueOf(item.count()));
        }
        for (Integer lineNumber : summary.invalidLines()) {
            csvRow(result, "invalid_line_numbers", String.valueOf(lineNumber), "");
        }
        csvRow(result, "top", "limit", String.valueOf(summary.top()));

        return result.toString();
    }

    public static void write(Summary summary, ReportFormat format, Path output) throws IOException {
        if (format == null) {
            throw new IllegalArgumentException("формат отчёта не может быть null");
        }

        String content = format == ReportFormat.JSON ? toJson(summary) : toCsv(summary);
        Path parent = output.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(output, content, StandardCharsets.UTF_8);
    }

    private static void csvRow(StringBuilder result, String section, String key, String value) {
        result.append(csvValue(section)).append(',')
                .append(csvValue(key)).append(',')
                .append(csvValue(value)).append('\n');
    }

    private static String csvValue(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static String timestampText(Instant value) {
        return value == null ? "" : value.toString();
    }

    private static String timestampJson(Instant value) {
        return value == null ? "null" : quoted(value.toString());
    }

    private static String nullableJson(String value) {
        return value == null ? "null" : quoted(value);
    }

    private static String quoted(String value) {
        StringBuilder result = new StringBuilder();
        result.append('"');
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (character < 0x20) {
                        result.append(String.format("\\u%04x", (int) character));
                    } else {
                        result.append(character);
                    }
                }
            }
        }
        result.append('"');
        return result.toString();
    }
}
