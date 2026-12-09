package loganalyzer;

import loganalyzer.cli.Cli;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        System.exit(new Cli().run(args));
    }
}
