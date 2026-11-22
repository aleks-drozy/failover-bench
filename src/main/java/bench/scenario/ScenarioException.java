package bench.scenario;

/**
 * A problem in a scenario file. The message reads {@code scenario <file> line <n>: <problem>}, with the file
 * path in forward slashes. Line 0 means an empty file (SCENARIO_FORMAT.md, Errors).
 */
public final class ScenarioException extends RuntimeException {

    private final String file;
    private final int line;
    private final String problem;

    public ScenarioException(String file, int line, String message) {
        super("scenario " + file + " line " + line + ": " + message);
        this.file = file;
        this.line = line;
        this.problem = message;
    }

    public String file() {
        return file;
    }

    public int line() {
        return line;
    }

    /** The problem alone, without the file and line, as worded in the table of SCENARIO_FORMAT.md. */
    public String problem() {
        return problem;
    }
}
