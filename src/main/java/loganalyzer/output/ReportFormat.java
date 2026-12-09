package loganalyzer.output;

import java.util.Locale;

public enum ReportFormat {
    JSON,
    CSV;

    public static ReportFormat from(String value) {
        if (value == null) {
            throw new IllegalArgumentException("формат не указан");
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "json" -> JSON;
            case "csv" -> CSV;
            default -> throw new IllegalArgumentException("неизвестный формат: " + value);
        };
    }
}
