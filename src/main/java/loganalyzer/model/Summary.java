package loganalyzer.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public record Summary(
        String inputPath,
        FilterSpec filters,
        long validLines,
        List<Integer> invalidLines,
        long matchedEvents,
        Map<Level, Long> byLevel,
        Map<String, Long> bySource,
        List<ErrorCodeCount> topErrorCodes,
        int top
) {
    public Summary {
        invalidLines = List.copyOf(invalidLines);
        topErrorCodes = List.copyOf(topErrorCodes);

        EnumMap<Level, Long> levels = new EnumMap<>(Level.class);
        levels.putAll(byLevel);
        byLevel = Collections.unmodifiableMap(levels);

        bySource = Collections.unmodifiableMap(new TreeMap<>(bySource));
    }

    public long totalLines() {
        return validLines + invalidLines.size();
    }
}
