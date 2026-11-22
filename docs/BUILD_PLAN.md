# Build plan

Last updated: 2026-11-22

The build manager's split of the build spec into modules, in dependency order. The spec and the round 2 plan
are the contract; this file says who builds what, in which order, and which acceptance criteria (spec
section 9) each module serves. Steps run by other agents are not modules here: the oracle step, the test
engineer, the reviews, the DevOps rehearsal, the cheat sheet and the acceptance check.

## Order and checkpoint

| # | Module | Depends on | Line budget (main plus test) | Acceptance criteria served |
|---|---|---|---|---|
| M1 | Simulation, shared types, determinism and structure tests | skeleton | 250 | 11, 14, part of 1 |
| M2 | Scenario parser | M1 | 320 | 9 (with the test engineer), part of 8 |
| M3 | Selector and MII monitor (the documented rules) | M1, oracle copy-back | 450 | 1, part of 3 and 8 |
| M4 | Bonding gateway and traffic probe | M3 | 300 | 1, part of 2, 3 and 10 |
| M5 | Runner, event log, replay tests, scenario tests | M2, M4 | 330 | 1, 3, 4, 5, 8 |
| M6 | Flakecheck and coverage | M5 | 330 | 6, 7 |
| M7 | Report, demo and full command line | M6 | 400 | 2, 8, 12 (commands), 13, 14 |
| M8 | README and its drift tests | M7 | 200 | 12, 13, 21, 22, 23, 24 |

- Lines before M1: 415 (`.\demo.cmd counts` after the contract documents). The budgets add up to about 3,000,
  the spec's target, before the test engineer's additions. The hard cap is 3,700.
- Checkpoint (plan step 5): after M5 the selector, monitor, runner and parser are green, so the manager runs
  `.\demo.cmd counts` and writes the figure into `DECISIONS.md`. Over 2,400 means the cut order (spec section
  16) is applied before M6 starts.
- The oracle step needs only the committed contract documents, so it can run now. M1 and M2 may be built while
  it runs (the spec allows the parser in parallel). M3 starts only after the oracle files are copied back and
  committed.
- After M5 the test engineer's step (spec section 17 item 2) can start: parser tables to at least 12 malformed
  and 8 valid cases with test-only files in `src/test/scenarios/`, `SeededInvariantsTest`, the unstable
  `Gateway` double and the wrong-expectation scenario for `FlakecheckTest`.

## Rules for every module

- Signatures in spec section 6 are the contract. Private helpers are the builder's choice. The one change to a
  spec signature is logged in `DECISIONS.md` (S3): `Runner.run` and `Flakecheck.run` take a
  `Function<Scenario, Gateway>` in place of a `Supplier<Gateway>`, because one supplier cannot hand each scenario
  a gateway built with that scenario's links and options. The `Gateway` interface is unchanged.
- Behaviour comes from `ASSUMPTIONS.md` (cited by entry number in Javadoc) and the rule rows in
  `rules/RULES.csv`. If code and the oracle's files disagree, stop and report to the manager; never edit an
  expectation to make a test pass.
- Shared code rules (spec section 3): `Locale.ROOT` in every format call, UTF-8 named on every read and write,
  no wall clock, no sleeps, no threads, no reflection, no `HashMap` or `HashSet`, one statement per line, lines
  at most 120 characters, classes under 150 lines (hard limit 200), ASCII only, paths printed with forward
  slashes, every test class name ends in `Test`.
- Done means `.\mvnw.cmd -B verify` exits 0 with the module's tests in the Surefire summary, then a commit with a
  conventional message ending in the co-author line. One Maven build at a time.

## M1. Simulation, shared types, determinism and structure tests

Builds (spec section 6):

- `bench.sim`: `enum Phase { INJECT, POLL, PACKET }`; `final class Simulation` with `Simulation(long seed)`,
  `long now()`, `void at(long timeMs, Phase phase, Runnable action)`, `void runUntil(long endMs)`,
  `java.util.Random random()`. A `PriorityQueue` ordered by (time, phase, insertion sequence). `runUntil` runs
  every event at or before `endMs` and leaves `now()` at `endMs`. Scheduling earlier than the event being run, in
  (time, phase) order, throws `IllegalArgumentException`. One `Random(seed)` made in the constructor.
- `bench.link`: `enum Duplex { FULL, HALF }`; `record LinkSpec(String name, int speedMbps, Duplex duplex,
  boolean carrierAtStart, String label)`; `final class LinkState` holding its `LinkSpec`, carrier, passing-from
  time, silent flag, loss percent, and the monitor view (`UP`, `GOING_DOWN`, `DOWN`, `GOING_UP`) with the time
  the wait started.
- `bench.bond`: `enum Reselect { ALWAYS, BETTER, FAILURE }`; `record BondConfig(int miimonMs, int updelayMs,
  int downdelayMs, String primary, Reselect reselect)` with `effectiveUpdelayMs()` and `effectiveDowndelayMs()`
  (ASSUMPTIONS 2).
- `bench.gateway`: `sealed interface Injection` with `CarrierDown`, `CarrierUp`, `Silent`, `Loss`,
  `SetReselect`; `interface GatewayListener`; `interface Gateway` (spec signatures).
- `bench.traffic`: `record PacketOutcome(boolean delivered, String reason)` with the four reason constants of
  ASSUMPTIONS 10.

Tests: `SimulationTest` (equal-time events run in phase then insertion order; scheduling in the past throws;
`now()` never decreases; `runUntil` includes `endMs`), `BondConfigTest` (250 with `miimon` 100 gives 200;
`miimon` 0), `DeterminismRulesTest` (the scan in spec section 3 over `src/main/java`; a `String.format(` call
passes only when its first argument is `Locale.ROOT`, also when the arguments start on the next line, as in
`Counts`), `StructureTest` (cap 3,700, 120 characters, 200 lines per class, through `LineCounter`).

## M2. Scenario parser

Builds `bench.scenario` (spec section 6): `record TimedInjection(long timeMs, int fileOrder, Injection
injection)`; `sealed interface Expectation` with `ActiveAt(String link, long timeMs)` (link null for none),
`Changes(int n)`, `LostExactly(int n)`, `LostAtMost(int n)`, `NoChangeBetween(long fromMs, long toMs)`;
`record Scenario(...)` as in the spec; `ScenarioParser.parse(Path) -> Scenario`; `ScenarioException(String file,
int line, String message)` whose message is `scenario <file> line <n>: <message>`. Also a loader that returns
the non-pending scenarios in `scenarios/` sorted by file name, for M5 to M7.

Implements all of `SCENARIO_FORMAT.md`: every directive and default, value ranges, any directive order, and
every error message in its table, word for word. Split into two classes if one passes 150 lines (for example
line reading and whole-file checks).

Tests: `ScenarioParserTest`, the builder's part: one complete valid file (every directive), defaults applied,
links in declaration order, injections in file order, and the nine problems spec section 5.3 lists, each
asserting file, line and message (files made in a `@TempDir`). The test engineer later brings it to at least 12
malformed and 8 valid cases with test-only files.

## M3. Selector and MII monitor

Starts after the oracle files are committed. Builds `bench.bond`:

- `final class ActiveBackupSelector`: constructed from the `BondConfig`, holds the current active link name.
  `initialActive`, `onLinkDisabled`, `onLinkEnabled` and `onNoActiveLink` each return the active link name after
  the event, or null for none. A setter stores a new `Reselect` without reselecting (the immediate choice of R18
  is the hand-written extension). ASSUMPTIONS 6, 7, 8, 14, 16 and 20.
- `final class MiiMonitor(BondConfig, Simulation, List<LinkState>, ActiveBackupSelector, GatewayListener)`:
  `start()` schedules the first poll at `miimon` in phase `POLL`, and each poll schedules the next; no polls with
  `miimon` 0. Each view change is reported through `modelNote`, and each change of the active link through
  `activeChanged` with a short plain-words reason. ASSUMPTIONS 1 to 5, 13, 15, 16 and 17.

Tests: one test per rule R01 to R14 and R16 on hand-built link states (15 tests), each display name carrying
the HOWTO option or section (for example "R04 option downdelay: 250 with miimon 100 acts as 200"). They include
`miimon` 0, both ignored cases of `primary_reselect`, `updelay` skipped with no active link, reuse of the first
waiting link, and the "better" comparison at equal speed. Suggested classes: `ActiveBackupSelectorTest` and
`MiiMonitorTest`.

## M4. Bonding gateway and traffic probe

Builds:

- `bench.gateway.BondingGateway implements Gateway`, constructed from a scenario's `BondConfig` and
  `List<LinkSpec>`. `start` builds the link states, makes the initial choice (ASSUMPTIONS 8) and starts the
  monitor. `inject` applies ASSUMPTIONS 9 and 11; `SetReselect` only stores the policy. `send` returns the
  outcome of ASSUMPTIONS 10 and 11, drawing from `Simulation.random()`.
- `bench.traffic.TrafficProbe(Simulation, Gateway, int intervalMs, long durationMs)` with `start()`, `sent()`,
  `delivered()`, `lost()` and `lossRuns()`; `record LossRun(long fromMs, long toMs, int packets, String reason)`
  for each run of consecutive lost packets with the same reason, from the first to the last lost packet's time.

Tests: rule tests R15 and R17 (2, completing the 17 of spec section 11), and `TrafficProbeTest` (5): each loss
reason produced once, and sent equals delivered plus lost.

## M5. Runner, event log, replay tests, scenario tests (checkpoint after this module)

Builds `bench.run`: `record ChangeEvent`, `record ExpectationResult`, `record RunResult` as in the spec;
`Runner.run(Scenario, long seed, Function<Scenario, Gateway>) -> RunResult`; `EventLog.sha256(List<String>)`.
The runner schedules each injection in phase `INJECT` in file order, starts the gateway and the probe, runs to
`duration`, and checks every expectation (`SCENARIO_FORMAT.md`, Expectations). Longest outage: for each run of
consecutive lost packets, whatever the reasons, the time from its first lost packet to the next packet sent,
or to `duration` if none follows; the largest of these, 0 with no loss.

Event log lines, fields joined by single spaces, times as integers, in the order the events run:
`<t> inject <directive words as in the file>`, `<t> note <model note text>` (every monitor view change is a
note), `<t> active <from or none> <to or none> <reason>`, `<t> lost <REASON>`, then one summary line
`end sent <n> delivered <n> lost <n> changes <n>`. The hash is SHA-256 over the lines joined with `\n` and
encoded UTF-8, computed in memory, never from a file. The seed is not in the log.

Also: `Main` gains `run <name> [--seed N]` (the lines and the expectation results; exit 1 if one fails) and
`replay <name> --seed N`, whose last line is `sha256 <64 hex characters>`. The rest of the command line comes in
M7.

Tests: `ScenarioFactoryTest` (a `@TestFactory` with one named dynamic test per expectation of every non-pending
scenario, seed 42), `ReplayDeterminismTest` (every non-pending scenario twice in one JVM, same hash),
`CrossJvmReplayTest` (spec criterion 4: `ProcessBuilder`, java path from `ProcessHandle.current().info()`,
`java -cp target/classes bench.Main replay failback-trap --seed 42`, `waitFor(180, TimeUnit.SECONDS)`, the
child destroyed and a plain failure on a timeout), `GoldenHashTest` (the `failback-trap` seed 42 hash pinned as
a literal after the first green run; any later change has a line in `DECISIONS.md`), and
`RuntimeReselectChangeTest` with exactly the `@Disabled` text of spec section 11, running
`scenarios/pending/runtime-reselect-change.txt` once enabled. This gives the one skipped test of criterion 1.

A scenario test that fails is reported to the manager, who settles it as spec section 8 step 5 says and logs it
in the disagreement log.

## M6. Flakecheck and coverage

Builds:

- `bench.check`: `enum FlakeStatus`, `record FlakeRow`, `record FlakeReport` with `ready()`,
  `Flakecheck.run(List<Scenario>, int sameSeedRuns, int seeds, Function<Scenario, Gateway>) -> FlakeReport`,
  with the semantics in spec section 6 word for word: K same-seed runs (default 3, seed 42), the seed sweep 1 to
  M (default 50) for `randomness yes` only, FAILING and FLAKY reasons, the replay command
  `demo replay <name> --seed <n>`, lost min and max, and the label seed-independent for scenarios with
  `randomness no`.
- `bench.report.CoverageTable.load(Path rulesCsv, List<Scenario>)` with `rows()` and `gaps()`, reading the
  CSV format in `SCENARIO_FORMAT.md`. R18 shows "pending hand-written extension".
- `Main`: `flakecheck [--runs K] [--seeds M]` (READY exit 0, NOT READY exit 1 with each row's replay command)
  and `coverage` (exit 1 on a gap). The output says flakecheck guards the harness's own determinism and
  seed-independence and does not detect real-world flakiness.

Tests: `FlakecheckTest`, the builder's part (READY on the shipped scenarios; the seed sweep runs only for
`randomness yes`; exit codes). The test engineer adds the unstable double and the wrong-expectation scenario.
`CoverageTest` gains its checks through `CoverageTable` (every row other than R18 has a scenario and a
contrast; every scenario file is named by a row; the scenarios named exist), replacing its own CSV split.

## M7. Report, demo and full command line

Builds `bench.report`: `TimelinePrinter.plain(Scenario, RunResult)` and `detail(...)`, `ScenarioTable.format`,
`SampleOutput.headline()` and `table()`, and `Counts.block()` with one more line giving the number of
non-pending scenario files and their expectations (the figure criterion 8 compares with `ScenarioFactoryTest`;
`CountsTest` is updated from three lines to four). `Main` gets the full command line of spec section 6 and the
demo of spec section 10, parts 1 to 6 in order: the header line word for word, the `failback-trap` timeline in
plain words using the link labels, the contrast line (packets lost with reason `NOT_PASSING` in
`failback-trap` and `failback-trap-fixed`, each run's whole lost count in brackets), the replay line, the
scenario table and the flakecheck summary with the readiness line. `run <name> --detail` adds the model notes.
Every figure printed comes from the run.

Tests: `MainTest` replaced for the new command line (no arguments runs the demo, usage and parse errors exit 2,
`.\demo.cmd` first line contains the model sentence), `TimelinePrinterTest`, and `AsciiOutputTest` (the output
of `demo`, `sample headline`, `sample table` and `counts` has no character at or above 128).

## M8. README and its drift tests

Builds `README.md` to spec section 12, first screen first: title, the first line of the spec word for word,
the `sample headline` block between `sample:headline:start` and `sample:headline:end`, the model line, what
this shows, and the draft role line. Below it: how to run, the `sample table` block, the `counts` block, how it
works, how the tests were checked, limits, next step, licence and sources. Timing figures come only from
`evidence/timings.txt`, which the DevOps step writes; until it exists the README lists the commands without
times.

Tests: `ReadmeBlocksTest` (each block between markers equals the command output, with carriage returns, paths
and the hash suffix normalised), `ReadmeFirstScreenTest` (no prose sentence above the first `## ` heading over
25 words, no JUnit test count, the first line free of the networking terms spec criterion 12 lists), and
`FixturePathCaseTest` (every data file path the code opens matches `Path.toRealPath()` in letter case). Before
committing, the builder runs the grep checks of spec criteria 18 to 23 from the spec, without writing their
patterns into any file.

## Cut order (spec section 16)

If the checkpoint or the cap calls for it, cut in this order: the `tunnel-random-loss` scenario and the seed
sweep (M6, keep same-seed runs), the `--detail` timeline (M7), the `coverage` command (M6, keep `CoverageTest`
and `RULES.csv`), the longest-outage column (M5 and M7), unit tests beyond the minimums in spec section 11. Never
cut: the oracle's scenarios and contrasts, the replay and golden hash tests, the failback-trap pair, the model
line, the README drift tests, the ASCII and determinism tests.
