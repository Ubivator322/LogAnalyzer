package loganalyzer.cli;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import loganalyzer.model.FilterSpec;
import loganalyzer.model.Summary;
import loganalyzer.output.ReportWriter;
import loganalyzer.output.TerminalFormatter;
import loganalyzer.service.LogAnalyzer;

public final class Cli {
    private final PrintStream out;
    private final PrintStream err;
    private final LogAnalyzer analyzer;

    public Cli() {
        this(System.out, System.err);
    }

    public Cli(PrintStream out, PrintStream err) {
        this(out, err, new LogAnalyzer());
    }

    Cli(PrintStream out, PrintStream err, LogAnalyzer analyzer) {
        this.out = out;
        this.err = err;
        this.analyzer = analyzer;
    }

    public int run(String[] args) {
        CliOptions options;
        try {
            options = CliOptions.parse(args);
        } catch (CliException exception) {
            err.println("Ошибка аргументов: " + exception.getMessage());
            err.println();
            err.println(CliOptions.usage());
            return 2;
        }

        if (options.help()) {
            out.println(CliOptions.usage());
            return 0;
        }

        Path input = options.input();
        if (Files.isDirectory(input)) {
            err.println("Ошибка: путь является папкой: " + input);
            return 1;
        }

        FilterSpec filter = new FilterSpec(options.from(), options.to(), options.level(), options.source());
        Summary summary;
        try {
            summary = analyzer.analyze(input, filter, options.top());
        } catch (NoSuchFileException exception) {
            err.println("Ошибка: файл не найден: " + input);
            return 1;
        } catch (IOException exception) {
            err.println("Ошибка чтения файла: " + exception.getMessage());
            return 1;
        }

        if (summary.totalLines() == 0) {
            out.println("Файл пуст: " + input);
        }

        out.println(TerminalFormatter.format(summary));

        if (options.output() != null) {
            try {
                ReportWriter.write(summary, options.format(), options.output());
            } catch (IOException exception) {
                err.println("Ошибка записи отчёта: " + exception.getMessage());
                return 1;
            }
            out.println("Отчёт сохранён: " + options.output());
        }

        return 0;
    }
}
