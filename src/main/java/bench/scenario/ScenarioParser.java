package bench.scenario;

import bench.bond.BondConfig;
import bench.bond.Reselect;
import bench.link.LinkSpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * Reads one scenario file as SCENARIO_FORMAT.md describes it. The first pass sorts the lines: each setting under
 * its keywords ("duration", "option miimon", "probe every"), the links in declaration order, and the "at" and
 * "expect" lines for later. The whole-file checks run next, then the settings are read, then the "at" and
 * "expect" lines, which by then can check link names, times and randomness at their own line.
 */
public final class ScenarioParser {

    private static final List<String> REQUIRED = List.of("name", "story", "duration", "randomness");
    private static final List<String> OPTIONS = List.of("miimon", "updelay", "downdelay", "primary",
            "primary_reselect");
    /** 20 times the longest shipped scenario, so a typing slip cannot fill the memory with log lines. */
    private static final int MAX_DURATION_MS = 100_000;

    private final Path path;
    private final String file;
    private final TreeMap<String, ScenarioLine> settings = new TreeMap<>();
    private final List<LinkSpec> links = new ArrayList<>();
    private final List<String> linkNames = new ArrayList<>();
    private final List<ScenarioLine> atAndExpectLines = new ArrayList<>();
    private int lastLine;
    private boolean hasExpect;

    private ScenarioParser(Path path) {
        this.path = path;
        this.file = path.toString().replace('\\', '/');
    }

    /** Reads and checks one file. Throws ScenarioException for the first problem found. */
    public static Scenario parse(Path path) {
        ScenarioParser parser = new ScenarioParser(path);
        parser.readLines();
        parser.checkWholeFile();
        return parser.build();
    }

    private void readLines() {
        List<String> texts;
        try {
            texts = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ScenarioException(file, 0, "cannot read the file as UTF-8 text");
        }
        lastLine = texts.size();
        for (int i = 0; i < texts.size(); i++) {
            String text = texts.get(i).trim();
            // Space to tilde is printable ASCII. The message does not repeat the text, which may hold escape codes.
            if (!text.matches("[ -~]*")) {
                throw new ScenarioException(file, i + 1, "only printable ASCII characters are allowed");
            }
            if (!text.isEmpty() && !text.startsWith("#")) {
                sortLine(new ScenarioLine(file, i + 1, text));
            }
        }
    }

    private void sortLine(ScenarioLine line) {
        String word = line.word(0);
        if (word.equals("at") || word.equals("expect")) {
            atAndExpectLines.add(line);
            hasExpect = hasExpect || word.equals("expect");
        } else if (word.equals("link")) {
            LinkSpec link = LinkLine.read(line);
            if (linkNames.contains(link.name())) {
                throw line.problem("link " + link.name() + " declared twice");
            }
            links.add(link);
            linkNames.add(link.name());
        } else {
            String key = settingKey(line);
            if (settings.containsKey(key)) {
                throw line.problem("duplicate directive " + key);
            }
            int keyWords = key.split(" ").length;
            line.requireShape(key.equals("story") ? line.size() > keyWords : line.size() == keyWords + 1, key);
            settings.put(key, line);
        }
    }

    /** The keywords that name a setting line, which its value follows: "name", "option miimon", "probe every". */
    private static String settingKey(ScenarioLine line) {
        String word = line.word(0);
        if (word.equals("option")) {
            line.requireShape(line.size() >= 2, "option");
            if (!OPTIONS.contains(line.word(1))) {
                throw line.problem("unknown option " + line.word(1));
            }
            return "option " + line.word(1);
        }
        if (word.equals("probe")) {
            line.requireShape(line.has(1, "every"), "probe every");
            return "probe every";
        }
        if (!REQUIRED.contains(word)) {
            throw line.problem("unknown directive " + word);
        }
        return word;
    }

    /** Problems with the file as a whole are reported at its last line (SCENARIO_FORMAT.md, Errors). */
    private void checkWholeFile() {
        for (String directive : REQUIRED) {
            if (!settings.containsKey(directive)) {
                throw new ScenarioException(file, lastLine, "missing directive " + directive);
            }
        }
        if (!hasExpect) {
            throw new ScenarioException(file, lastLine, "missing directive expect");
        }
        if (links.size() < 2 || links.size() > 3) {
            throw new ScenarioException(file, lastLine, "need 2 or 3 links, found " + links.size());
        }
    }

    private Scenario build() {
        String name = readName(settings.get("name"));
        long durationMs = settings.get("duration").aboveZero(1, "duration");
        if (durationMs > MAX_DURATION_MS) {
            throw settings.get("duration").problem("duration must be at most " + MAX_DURATION_MS);
        }
        ScenarioLine randomnessLine = settings.get("randomness");
        boolean randomness = randomnessLine.oneOf(1, "yes", "no").equals("yes");
        ScenarioLine reselectLine = settings.get("option primary_reselect");
        Reselect reselect = reselectLine == null ? Reselect.ALWAYS : reselectLine.reselect(2);
        BondConfig config = new BondConfig(option("miimon", 100), option("updelay", 0), option("downdelay", 0),
                primary(), reselect);
        ScenarioLine probeLine = settings.get("probe every");
        int probeEveryMs = probeLine == null ? 10 : probeLine.aboveZero(2, "probe every");
        AtAndExpectLines second = new AtAndExpectLines(linkNames, durationMs, randomness, isPending());
        for (ScenarioLine line : atAndExpectLines) {
            second.read(line);
        }
        if (randomness && !second.hasLoss()) {
            throw randomnessLine.problem("randomness yes needs a loss line");
        }
        return new Scenario(name, settings.get("story").rest(1), durationMs, randomness, config, probeEveryMs,
                List.copyOf(links), second.injections(), second.expectations(), path);
    }

    private String readName(ScenarioLine line) {
        String fileName = path.getFileName().toString();
        String expected = fileName.endsWith(".txt") ? fileName.substring(0, fileName.length() - 4) : fileName;
        if (!line.word(1).equals(expected)) {
            throw line.problem("name " + line.word(1) + " does not match the file name " + expected);
        }
        return expected;
    }

    /** A number option, or its default when the file does not set it. */
    private int option(String option, int defaultValue) {
        ScenarioLine line = settings.get("option " + option);
        return line == null ? defaultValue : line.wholeNumber(2);
    }

    /** The primary link, or null when the file names none (ASSUMPTIONS 20). */
    private String primary() {
        ScenarioLine line = settings.get("option primary");
        if (line == null) {
            return null;
        }
        if (!linkNames.contains(line.word(2))) {
            throw line.problem("link " + line.word(2) + " is not declared");
        }
        return line.word(2);
    }

    /** True when the folder that holds the file is named pending (SCENARIO_FORMAT.md, Errors). */
    private boolean isPending() {
        Path folder = path.toAbsolutePath().getParent();
        return folder != null && folder.getFileName() != null && folder.getFileName().toString().equals("pending");
    }
}
