package loganalyzer.model;

import java.time.Instant;

public record FilterSpec(Instant from, Instant to, Level level, String source) {
    public static FilterSpec empty() {
        return new FilterSpec(null, null, null, null);
    }
}
