package bench;

import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;
import bench.check.FlakeReport;
import bench.check.Flakecheck;
import bench.gateway.Gateway;
import bench.report.Counts;
import bench.run.ExpectationResult;
import bench.run.RunResult;
import bench.run.Runner;
import bench.scenario.Scenario;
import bench.scenario.ScenarioException;
import bench.scenario.ScenarioLoader;
import bench.scenario.ScenarioParser;

/** Command line entry point. The demo scripts start this file with the JDK source launcher. */
public final class Main {

    static final String DEMO_LINE = "Failover Bench skeleton: build and demo wiring only, no scenarios yet.";
    static final String USAGE = "usage: [demo] | counts | run <name> [--seed N] | replay <name> --seed N"
            + " | flakecheck [--runs K]";
    static final long DEFAULT_SEED = 42;

    private Main() {
    }

    public static void main(String[] args) {
        int code = run(args, System.out);
        System.out.flush();
        if (code != 0) {
            System.exit(code);
        }
    }

    /** Runs one command and returns the exit code: 0 success, 1 failed check, 2 bad usage. No arguments is demo. */
    static int run(String[] args, PrintStream out) {
        if (args.length == 0 || args[0].equals("demo")) {
            out.println(DEMO_LINE);
            return 0;
        }
        if (args[0].equals("counts")) {
            return counts(out);
        }
        if (args[0].equals("run") || args[0].equals("replay")) {
            return scenarioCommand(args, out);
        }
        if (args[0].equals("flakecheck")) {
            return flakecheck(args, Runner::bondingGateway, out);
        }
        out.println(USAGE);
        return 2;
    }

    /**
     * flakecheck [--runs K], K from 2 (default 3): every shipped scenario K times with seed 42; exit 1 when NOT
     * READY, 2 for bad usage or a scenario file problem. The gateway factory is a parameter, so a test can pass a
     * double.
     */
    static int flakecheck(String[] args, Function<Scenario, Gateway> gateways, PrintStream out) {
        boolean withRuns = args.length == 3 && args[1].equals("--runs") && args[2].matches("[0-9]{1,3}");
        int runs = withRuns ? Integer.parseInt(args[2]) : 3;
        if (!(args.length == 1 || withRuns) || runs < 2) {
            out.println(USAGE);
            return 2;
        }
        FlakeReport report;
        try {
            report = Flakecheck.run(ScenarioLoader.load(Path.of("scenarios")), runs, gateways);
        } catch (ScenarioException | UncheckedIOException e) {
            out.println("flakecheck: " + e.getMessage().replace('\\', '/'));
            return 2;
        }
        report.lines().forEach(out::println);
        return report.ready() ? 0 : 1;
    }

    /** run name [--seed N] and replay name --seed N. A name is lower-case letters, digits and hyphens only. */
    private static int scenarioCommand(String[] args, PrintStream out) {
        boolean replay = args[0].equals("replay");
        boolean withSeed = args.length == 4 && args[2].equals("--seed") && args[3].matches("[0-9]{1,18}");
        boolean shapeOk = withSeed || (!replay && args.length == 2);
        if (!shapeOk || !args[1].matches("[a-z0-9-]+")) {
            out.println(USAGE);
            return 2;
        }
        long seed = withSeed ? Long.parseLong(args[3]) : DEFAULT_SEED;
        Path file = Path.of("scenarios", args[1] + ".txt");
        Path pending = Path.of("scenarios", "pending", args[1] + ".txt");
        if (!replay && !Files.isRegularFile(file) && Files.isRegularFile(pending)) {
            file = pending;
        }
        if (!Files.isRegularFile(file)) {
            out.println("no scenario named " + args[1] + " (run it from the repo root)");
            return 2;
        }
        return runFile(file, seed, replay, out);
    }

    /**
     * Runs one scenario file. replay prints the event log and its hash as the last line. run prints the event log
     * and each expectation's result, and returns 1 if one is not met. A problem in the file returns 2.
     */
    static int runFile(Path file, long seed, boolean replay, PrintStream out) {
        Scenario scenario;
        try {
            scenario = ScenarioParser.parse(file);
        } catch (ScenarioException e) {
            out.println(e.getMessage());
            return 2;
        }
        RunResult result = Runner.run(scenario, seed, Runner::bondingGateway);
        for (String line : result.eventLog()) {
            out.println(line);
        }
        if (replay) {
            out.println("sha256 " + result.sha256());
            return 0;
        }
        int met = 0;
        for (ExpectationResult check : result.results()) {
            String verdict = check.met() ? "met: expect " : "NOT MET: expect ";
            out.println(verdict + check.expected() + " (run: " + check.actual() + ")");
            met += check.met() ? 1 : 0;
        }
        out.println("expectations met " + met + " of " + result.results().size());
        return result.allMet() ? 0 : 1;
    }

    private static int counts(PrintStream out) {
        try {
            out.print(Counts.block());
            return 0;
        } catch (UncheckedIOException e) {
            out.println("counts: " + e.getMessage().replace('\\', '/') + " (run it from the repo root)");
            return 1;
        }
    }
}
