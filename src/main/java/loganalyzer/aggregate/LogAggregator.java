package loganalyzer.aggregate;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import loganalyzer.model.ErrorCodeCount;
import loganalyzer.model.FilterSpec;
import loganalyzer.model.Level;
import loganalyzer.model.LogRecord;
import loganalyzer.model.Summary;

public final class LogAggregator {
    private long matchedEvents;
    private final EnumMap<Level, Long> byLevel;
    private final TreeMap<String, Long> bySource = new TreeMap<>();
    private final Map<String, Long> errorCodes = new HashMap<>();

    public LogAggregator() {
        byLevel = new EnumMap<>(Level.class);
        for (Level level : Level.values()) {
            byLevel.put(level, 0L);
        }
    }

    public void add(LogRecord record) {
        matchedEvents++;
        byLevel.merge(record.level(), 1L, Long::sum);
        bySource.merge(record.source(), 1L, Long::sum);
        if (record.level() == Level.ERROR) {
            errorCodes.merge(record.eventCode(), 1L, Long::sum);
        }
    }

    public Summary build(
            String inputPath,
            FilterSpec filters,
            long validLines,
            List<Integer> invalidLines,
            int top
    ) {
        if (top < 0) {
            throw new IllegalArgumentException("top не может быть отрицательным");
        }

        List<ErrorCodeCount> topCodes = errorCodes.entrySet().stream()
                .sorted((left, right) -> {
                    int byCount = Long.compare(right.getValue(), left.getValue());
                    return byCount != 0 ? byCount : left.getKey().compareTo(right.getKey());
                })
                .limit(top)
                .map(entry -> new ErrorCodeCount(entry.getKey(), entry.getValue()))
                .toList();

        return new Summary(
                inputPath,
                filters,
                validLines,
                invalidLines,
                matchedEvents,
                byLevel,
                bySource,
                topCodes,
                top
        );
    }
}
