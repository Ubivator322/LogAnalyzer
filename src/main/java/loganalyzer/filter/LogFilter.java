package loganalyzer.filter;

import loganalyzer.model.FilterSpec;
import loganalyzer.model.LogRecord;

public final class LogFilter {
    private LogFilter() {
    }

    public static boolean matches(LogRecord record, FilterSpec spec) {
        if (spec.from() != null && record.timestamp().isBefore(spec.from())) {
            return false;
        }
        if (spec.to() != null && !record.timestamp().isBefore(spec.to())) {
            return false;
        }
        if (spec.level() != null && record.level() != spec.level()) {
            return false;
        }
        if (spec.source() != null && !record.source().equals(spec.source())) {
            return false;
        }
        return true;
    }
}
