package loganalyzer.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import loganalyzer.aggregate.LogAggregator;
import loganalyzer.filter.LogFilter;
import loganalyzer.model.FilterSpec;
import loganalyzer.model.LogRecord;
import loganalyzer.model.Summary;
import loganalyzer.parser.LogParseException;
import loganalyzer.parser.LogParser;

public final class LogAnalyzer {
    public Summary analyze(Path input, FilterSpec filter, int top) throws IOException {
        long validLines = 0;
        int lineNumber = 0;
        List<Integer> invalidLines = new ArrayList<>();
        LogAggregator aggregator = new LogAggregator();

        try (BufferedReader reader = Files.newBufferedReader(input, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    LogRecord record = LogParser.parse(line);
                    validLines++;
                    if (LogFilter.matches(record, filter)) {
                        aggregator.add(record);
                    }
                } catch (LogParseException exception) {
                    invalidLines.add(lineNumber);
                }
            }
        }

        return aggregator.build(input.toString(), filter, validLines, invalidLines, top);
    }
}
