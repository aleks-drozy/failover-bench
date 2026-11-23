package bench;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** The README first screen, the text above the first "## " heading (spec section 12, criterion 12). */
class ReadmeFirstScreenTest {

    static final String FIRST_LINE = "Pulls the network cable in software: a simulated three-link gateway shows how"
            + " fast traffic moves to another link, and any run replays exactly.";
    static final String MODEL_LINE = "model of the documented Linux bonding active-backup rules, not tested against a"
            + " Linux kernel";
    static final Pattern NETWORK_TERM = Pattern.compile(
            "(?i)\\b(miimon|updelay|downdelay|primary_reselect|mii|arp|lacp|802\\.3ad|carrier)\\b");
    /** A number, at most one other word, then "test" or "tests"; or the Surefire summary. */
    static final Pattern TEST_COUNT = Pattern.compile("(?i)\\b\\d[\\d,]*\\s+(\\S+\\s+)?tests?\\b|tests run");

    @Test
    void theFirstScreenOpensWithTheSpecLinesInShortSentencesAndNoTestCountIsStated() throws IOException {
        String readme = Files.readString(Path.of("README.md"), UTF_8).replace("\r", "");
        String firstScreen = readme.substring(0, readme.indexOf("\n## "));
        assertTrue(readme.startsWith("# Failover Bench\n\n" + FIRST_LINE + "\n"), "title, then the spec's first line");
        assertFalse(NETWORK_TERM.matcher(readme.split("\n")[2]).find(), "a networking term in the README's first line");
        assertTrue(firstScreen.contains(MODEL_LINE), "the model line is on the first screen");
        assertFalse(TEST_COUNT.matcher(readme).find(), "the README states a test count");
        List<String> sentences = sentences(firstScreen);
        assertTrue(sentences.size() >= 5, sentences.toString());
        for (String sentence : sentences) {
            assertTrue(sentence.split(" ").length <= 25, sentence);
        }
    }

    @Test
    void theChecksCatchALongSentenceATestCountAndANetworkingTerm() {
        String text = "# T\nOne. Two words.\n\n```text\ncode\n```\n\n- A list item\n- " + "long ".repeat(26) + "end.";
        assertEquals(List.of(1, 2, 3, 27), sentences(text).stream().map(s -> s.split(" ").length).toList());
        assertTrue(TEST_COUNT.matcher("It runs 175 JUnit tests.").find());
        assertTrue(NETWORK_TERM.matcher("The MII monitor reads carrier.").find());
    }

    /**
     * Prose sentences, with code fences, headings and comment lines left out. The text is split at a blank line
     * (with a list marker after it), at a new list item, and after . ! or ? followed by white space.
     */
    static List<String> sentences(String text) {
        String prose = text.replaceAll("(?s)```.*?```", "").replaceAll("(?m)^(#|<!--).*$", "");
        return Arrays.stream(prose.split("\n\\s*\n(- )?|\n- |(?<=[.!?])\\s+"))
                .map(sentence -> sentence.strip().replaceAll("\\s+", " ")).filter(s -> !s.isEmpty()).toList();
    }
}
