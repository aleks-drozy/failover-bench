# Decisions: failover-bench

Non-obvious calls made while building this repo, with the date. Written by the AI agents that built it.
Sections are added as the build goes on. Every figure here comes from a command run in this repo.

## Build and toolchain log

### S1. Skeleton copied from eu261-rules-engine at tag skeleton-green (2026-11-22)

- `C:\Users\Alex\Projects` was listed first and had no `failover-bench` folder. The folder was created and
  `git init -b main` run in it.
- Copy, in Git Bash:
  `git -C /c/Users/Alex/Projects/eu261-rules-engine archive skeleton-green | tar -x -C /c/Users/Alex/Projects/failover-bench`.
  The tag points at commit `93a26340f9b754766b6d1d96f3e3365a6aef944b` of that repo.
- Kept byte for byte: `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` (Maven Wrapper 3.3.4 running
  Maven 3.9.16), every plugin and dependency version in `pom.xml` (compiler plugin 3.16.0, Surefire 3.6.1,
  JUnit Jupiter 5.14.4, release 21), `.gitignore`, `.github/workflows/ci.yml` and `LICENSE`.
- The copied `DECISIONS.md` was replaced by this new file. The notes on how the wrapper and the Maven download
  were checked, the anchored ignore lines and the line counting rule stay in the source repo's `DECISIONS.md`
  at that tag (entries B2, B6 and B7 there).

Edits made to the copy, and only these (build spec section 3, items 1 to 7):

1. `pom.xml`: the artifactId is `failover-bench`.
2. Package root `rights` renamed to `bench`: the folders under `src/main/java` and `src/test/java`, and the
   `package` and `import` lines.
3. `LineCounter.MAX_TOTAL_LINES` changed from 4000 to 3700. `MAX_LINE_LENGTH` and `MAX_CLASS_LINES` unchanged.
   `LineCounterTest` and `CountsTest` do not name the cap, so only their package lines changed.
4. The last line of `demo.cmd` is `java src\main\java\bench\Main.java %*` and of `demo.sh`
   `java src/main/java/bench/Main.java "$@"`. The hard-coded `demo` argument is gone, so arguments pass through.
   The first three lines of each script are unchanged.
5. `Main` runs `demo` when it gets no arguments. `demo` still prints one line, now naming this repo's skeleton.
   An unknown command prints the usage line and exits 2. In `MainTest` the old "no command is bad usage"
   assertion became a test that no arguments runs the demo, and the unknown-command test also checks the
   usage line. The full command line in spec section 6 replaces this later.
6. `tools/JavaCheck.java`: the fallback line names `bench.Main demo`.
7. `.gitattributes`: `*.txt text eol=lf` appended after the skeleton's own lines, for the scenario files.

Then `git update-index --chmod=+x mvnw demo.sh` after the first `git add`.

Left as copied, for the manager: the pom's `<name>` element still holds the source repo's display name, because
item 1 allows only the artifactId to change in the pom. Maven prints it in the build banner
(`Building EU261 Rules Engine 1.0.0`). Changing it is one line in the pom and needs a decision first.

Results on this machine (Windows 11, JDK 26.0.1), 2026-11-22:

- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`,
  Maven's total time 35.302 s.
- `.\demo.cmd` printed one line and exited 0:
  `Failover Bench skeleton: build and demo wiring only, no scenarios yet.`
- `.\demo.cmd counts` exited 0 and printed:

```
Java lines (non-blank, non-comment, src/main plus src/test): 296 in 6 files (cap 3700)
Longest line: 119 characters at src/test/java/bench/report/LineCounterTest.java:29 (limit 120)
Largest class: 102 lines in src/main/java/bench/report/LineCounter.java (limit 200)
```

- `.\demo.cmd nonsense` printed `usage: [demo] | counts` and exited 2.
- Git Bash: `bash ./demo.sh` printed the same one line and `bash ./demo.sh counts` the same block, both exit 0.

### S2. Contract documents written before the oracle step (2026-11-22)

Written by the manager from build spec sections 5.1 to 5.3, before any model code, so the oracle step can work
from them alone: `SCENARIO_FORMAT.md`, `ASSUMPTIONS.md` and `rules/RULES.csv` with the columns `id`,
`howto_ref`, `statement` and `status` filled and `scenarios` and `contrast` left empty for the oracle step.

- `ASSUMPTIONS.md` holds the twelve model choices the spec lists (entries 1 to 12, same order) and eight more
  (entries 13 to 20) for gaps found while writing it: the order of links within one poll, the choice when a link
  is enabled, how rules R13 and R14 are read, `miimon` 0, the run length, a scenario with no primary, and how
  the pending rule R18 is read. Entry 6 also names the R14 case before "none". Entries 1, 8 and 9 add that a
  carrier change undone between two polls is not seen, that the initial enslave runs before any t=0 injection,
  and that a warm-up ends at its own millisecond included.
- "Up" in the model choices means the monitor view `UP`. A link waiting out `downdelay` stays enabled and
  active but is not picked as a new active link.
- `SCENARIO_FORMAT.md` adds to the spec's directive list: fixed error message texts (the parser test asserts
  them), where a whole-file error is reported (last line, 0 for an empty file), runs of spaces accepted,
  directives in any order, value ranges, `none` reserved as a link name, `randomness yes` without a `loss` line
  as an error, and the format of the `scenarios` and `contrast` columns of `RULES.csv`. A scenario's rule ids
  come from `RULES.csv`; scenario files have no rule directive, because the spec's format has none.
- `RULES.csv`: `howto_ref` cites only the five option entries and sections 7.3 and 13.1, with the
  `primary_reselect` case in brackets so the field holds no comma. Statements are this repo's own words and
  are always in double quotes.
- Tests: `AsciiSourceTest` (spec section 3) walks the repo, skipping `.git` and `target`, and fails on any byte
  at or above 128 in `.java`, `.md`, `.yml`, `.cmd`, `.sh`, `.py`, `.properties`, `.csv`, `.txt` and `.xml`
  files. A probe file with one accented letter, made and removed by hand, made it fail at the right line.
  `CoverageTest` starts with the shape of `RULES.csv` (header, R01 to R18 in order, a cited reference, a quoted
  statement, the status). Its scenario and contrast checks are added with `CoverageTable` after the oracle step.
- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 14, Failures: 0, Errors: 0, Skipped: 0`, Maven's total time
  35.231 s.
- The pom's `<name>` stays as copied: spec section 3 item 1 allows only the artifactId to change in the pom.

## Oracle step

Build spec section 8. Expected outcomes are written by a separate agent from the HOWTO and the model choices, in
a folder without the code. The manager prepared the folder; the orchestrator runs the oracle agent as its own
step, because a build agent cannot start another agent.

### Folder given to the oracle agent (2026-11-22)

`C:\scratch\round2-oracle` did not exist before. The folder was made and filled in Git Bash, with the contract
documents as committed in `a0df47fe9d116a068a85bc241999db1ff888c8e3`:

```
O=/c/scratch/round2-oracle/failover-bench; R=/c/Users/Alex/Projects/failover-bench
test ! -e "$O" && mkdir -p "$O/rules"
cp /c/scratch/round2-sources/test-engineering/linux-bonding-driver-howto.rst "$O/"
cp "$R/SCENARIO_FORMAT.md" "$R/ASSUMPTIONS.md" "$O/"
cp "$R/rules/RULES.csv" "$O/rules/"
```

Then the manager wrote `BRIEF.md` there with an editor. It holds the scenario table of spec section 5.4 and the
link defaults, plus the task of spec section 8 step 2 (the files to write and what `oracle/NOTES.md` holds),
the labels from the demo example in spec section 10, the notes on `failback-trap`, `tunnel-random-loss`,
`bouncing-link` and the pending file, the wording rules of spec sections 7 and 15 that apply to the files it
writes, and an instruction to log any gap in `ASSUMPTIONS.md` in its notes instead of editing that file.

Files given: the saved HOWTO, `SCENARIO_FORMAT.md`, `ASSUMPTIONS.md`, `rules/RULES.csv` and `BRIEF.md`. No
source code and no tests.

Listing before the oracle step (`find . -type f | sort`, sizes in bytes, then `sha256sum`):

```
9239 ./ASSUMPTIONS.md
7711 ./BRIEF.md
7710 ./SCENARIO_FORMAT.md
115943 ./linux-bonding-driver-howto.rst
2516 ./rules/RULES.csv

cccb591dda6aadd006d07f4f517442486d063384866c4960701a446eaf8b931f *./ASSUMPTIONS.md
fce2c661ab050761ad4d93ca51b6d0a2dc09f1a62d898788fd5b0176435eb46e *./BRIEF.md
37f152bf424c70acbe24755cdb3ea0819d529814b88c67a0c4eeb949291d4b96 *./SCENARIO_FORMAT.md
818198e964b6d82b4702a0b72695806a9f05f46085f575cd4bca2ae9e502e2b3 *./linux-bonding-driver-howto.rst
2d9ac3967d515c6ef1eb3755cdeaa2e2a326172d254373527e6488089cd283bd *./rules/RULES.csv
```

The three contract files hash the same as the repo's working tree at that commit, and the HOWTO the same as the
saved source.

Files expected back: `scenarios/*.txt` (17 files), `scenarios/pending/runtime-reselect-change.txt`,
`rules/RULES.csv` with `scenarios` and `contrast` filled, and `oracle/NOTES.md`.

Still to be recorded at copy-back: the listing after the oracle step, the copy-back command and the hash of the
commit `test: scenario files and contrasts from the oracle step`.

### Copy-back (2026-11-22)

The oracle agent reported that it wrote all 20 expected files. Listing after the oracle step, same commands as
above, in Git Bash in `C:\scratch\round2-oracle\failover-bench`:

```
9239 ./ASSUMPTIONS.md
7711 ./BRIEF.md
7710 ./SCENARIO_FORMAT.md
115943 ./linux-bonding-driver-howto.rst
39029 ./oracle/NOTES.md
7646 ./rules/RULES.csv
757 ./scenarios/all-down-first-up.txt
732 ./scenarios/bouncing-link.txt
524 ./scenarios/clean-failover.txt
597 ./scenarios/depot-boot.txt
525 ./scenarios/downdelay-rounding.txt
616 ./scenarios/downdelay-wait.txt
785 ./scenarios/failback-always.txt
679 ./scenarios/failback-better-equal.txt
611 ./scenarios/failback-better-faster.txt
667 ./scenarios/failback-failure.txt
619 ./scenarios/failback-trap-fixed.txt
697 ./scenarios/failback-trap.txt
516 ./scenarios/monitoring-off.txt
665 ./scenarios/pending/runtime-reselect-change.txt
488 ./scenarios/silent-link.txt
613 ./scenarios/tunnel-random-loss.txt
613 ./scenarios/updelay-rounding.txt
669 ./scenarios/waiting-links-reuse.txt
5126 ./work/Check.java
2516 ./work/RULES.orig.csv
18222 ./work/Sim.java
679 ./work/variants/always/failback-better-equal.txt
666 ./work/variants/always/failback-failure.txt
786 ./work/variants/failure/failback-always.txt

cccb591dda6aadd006d07f4f517442486d063384866c4960701a446eaf8b931f *./ASSUMPTIONS.md
fce2c661ab050761ad4d93ca51b6d0a2dc09f1a62d898788fd5b0176435eb46e *./BRIEF.md
37f152bf424c70acbe24755cdb3ea0819d529814b88c67a0c4eeb949291d4b96 *./SCENARIO_FORMAT.md
818198e964b6d82b4702a0b72695806a9f05f46085f575cd4bca2ae9e502e2b3 *./linux-bonding-driver-howto.rst
fc306f3124f0f44b1befa7dac4d1142b4447750e01d4038418ea76ea8b5ec6eb *./oracle/NOTES.md
5639e768fd72afb7a79e85beb6895ce9da02cd8e55d659f08123bceb2dad803e *./rules/RULES.csv
132a901b72c2b2e21db7ab6be80c645e4a270c0b69fdfeea8e0efa172896b276 *./scenarios/all-down-first-up.txt
81b24a8c62dd7da50e81e7c697e6e047fa2494029e2962f33a68a642c8fee49e *./scenarios/bouncing-link.txt
0f392a2447c434fb44120a71d37792166682560fc77228c61594ac93a47255be *./scenarios/clean-failover.txt
108c58572c6a3ccf372837c4fff2616c61e3cd0bfc1e227a09c9671c783857e6 *./scenarios/depot-boot.txt
ed06d4f1c9f4589ba9b8c16806c16f7d7f59af6b6686262d91f1a25f06a37456 *./scenarios/downdelay-rounding.txt
dac8e6d4f532c12c956202cfa9ffbeebaf61c670bd7b25260d7a6c64447a281c *./scenarios/downdelay-wait.txt
85d96e6b3bcd8856c98a674fd0c5d46da6f2d39b6210d8f6e6e1816543be9273 *./scenarios/failback-always.txt
e81a5fa1de4b0a518154e97c38b54fbe3f0c915273181a4b1c8c98a9833d40ec *./scenarios/failback-better-equal.txt
67f53ad097c2c6ec9f582d4768cd09e8196a387073f6b3656ea92d5609630ec6 *./scenarios/failback-better-faster.txt
1266b75b94148b8d989d9becd8035cdaee74455fc1b9f05bac122145e67f17ba *./scenarios/failback-failure.txt
82672dea8dc928c03fe36a5755feb4558ec9d8baec1f9c6c33b3000f69f2012c *./scenarios/failback-trap-fixed.txt
08e1cd19b06de016a95d84d32ab66f05e772dafe1a6a2bc0d39650e36ab0f81b *./scenarios/failback-trap.txt
63b2d0a175ca70d2f91642092f51cf52d2f27f8a52335d05db219de220608014 *./scenarios/monitoring-off.txt
36a2ae7fdfe5de4cc8d735237f0afa8b03a59747767d87bb9bf409fcefb686d4 *./scenarios/pending/runtime-reselect-change.txt
6f801aa15a5feb9727106fdda1267c664d253f093880558600e4a07d1d1f0e8d *./scenarios/silent-link.txt
e7a2b97655a36d49709c380e70c08c338086ed8155fc89b0185132430e5ba06c *./scenarios/tunnel-random-loss.txt
773c3601b83af6cfcf25e0c7b46fbfb1c34841229367fa0cb28791c332976fbd *./scenarios/updelay-rounding.txt
54cfdbd1366b2a038eb6e76365955419d75942a1287bb47257230d416e91a2b5 *./scenarios/waiting-links-reuse.txt
0db7abfc91e13496cd230932e476478f02612507843d5b46c2755db3e8447aa4 *./work/Check.java
2d9ac3967d515c6ef1eb3755cdeaa2e2a326172d254373527e6488089cd283bd *./work/RULES.orig.csv
0d8162dde6c2f69b5c1f7e3bea664e83cf5dbbeddb5f3df56aabe38541759de7 *./work/Sim.java
0673d58e24e03c808741da18c3da4c91291f1a552e0c38c72f29fd9f08ac83e3 *./work/variants/always/failback-better-equal.txt
67069d564d73910fe79f4c0b561a977ea2b8a37ba62c025c8db8a0b675b9a543 *./work/variants/always/failback-failure.txt
9f6ab0386138f0bea9e446b2c6afc5b6f7727ce75aed3db1e872b6752244fb11 *./work/variants/failure/failback-always.txt
```

- The four files given hash the same as before the step (`ASSUMPTIONS.md`, `BRIEF.md`, `SCENARIO_FORMAT.md` and
  the HOWTO), and `work/RULES.orig.csv` hashes the same as the `rules/RULES.csv` that was given.
- `work/` holds the oracle agent's own checking helper (`Check.java`, `Sim.java`), its copy of the CSV it was
  given and three variant scenario files for its contrast runs. Spec sections 4 and 8 name none of these, so they
  were not copied. The four given files were not copied back either: the repo keeps its committed contract
  documents, and the HOWTO is cited, never copied (spec section 7).

Checks on the 20 files before the copy, in Git Bash:

- Each row of the returned `rules/RULES.csv` against the committed one: the header is unchanged, and for R01 to
  R18 the `id`, `howto_ref`, quoted `statement` and `status` are unchanged. Only `scenarios` and `contrast` were
  filled.
- No byte at or above 128 and no carriage return in any of the 20 files. The dash, company-name, wording and
  banned-word greps of spec criteria 18 to 21, run from the spec over `oracle`, `rules` and `scenarios`, printed
  nothing.

Copy-back command, Git Bash (one call, the lines after the first two joined with `&&`):

```
O=/c/scratch/round2-oracle/failover-bench; R=/c/Users/Alex/Projects/failover-bench
test ! -e "$R/scenarios" && test ! -e "$R/oracle" && mkdir -p "$R/scenarios/pending" "$R/oracle"
cp "$O"/scenarios/*.txt "$R/scenarios/"
cp "$O/scenarios/pending/runtime-reselect-change.txt" "$R/scenarios/pending/"
cp "$O/rules/RULES.csv" "$R/rules/RULES.csv"
cp "$O/oracle/NOTES.md" "$R/oracle/"
```

Then `sha256sum -b` over `oracle`, `rules` and `scenarios` in the oracle folder, checked with `sha256sum -c` in
the repo: all 20 files OK. No oracle file was edited.

- Counts from the copied files: `ls scenarios/*.txt | wc -l` gives 17, `grep -h "^expect " scenarios/*.txt | wc -l`
  gives 95, and the same over `scenarios/pending/*.txt` gives 5.
- `git ls-files --eol scenarios rules oracle` after `git add`: `i/lf w/lf` for all 20 files.
- `.\mvnw.cmd -B verify` after the copy: BUILD SUCCESS, `Tests run: 14, Failures: 0, Errors: 0, Skipped: 0`,
  Maven's total time 25.343 s. `AsciiSourceTest` and `CoverageTest` now read the copied files.

Commit `914ca1dbc258731ed3d222dc1bd6cc422eb6afed`, `test: scenario files and contrasts from the oracle step`: the
18 scenario files, `rules/RULES.csv` and `oracle/NOTES.md`, nothing else. This record follows in its own commit.

Left for the manager before M3: `oracle/NOTES.md` ends with "Gaps and ambiguities", 16 readings the oracle agent
applied where `ASSUMPTIONS.md` leaves a choice open, without editing that file (among them entries 13, 15 and 16
in items 1 to 4, a carrier change at a poll millisecond in item 13, and the timing of entry 18 in item 15). Any
reading that changes `ASSUMPTIONS.md` is logged there and in the disagreement log below.

### Disagreement log

No disagreement found so far. Each entry gives the scenario, the expectation, the oracle value, the model value,
the text relied on and which side changed (spec section 8 step 5).

- 2026-11-23, test engineer step (plan step 6): the full comparison with the oracle's files made 143 checks and found
  0 disagreements, so no side changed. What was compared is under "Test engineer step" at the end of this file.
- 2026-11-23, review fixes (plan step 8): `ASSUMPTIONS.md` entries 3, 8 and 16 were clarified (see "Review findings
  2026-11-23", items C1, A3 and A8). After the fixes `ScenarioFactoryTest` met all 90 expectations and the same
  comparison program, rerun against the fixed code, again printed `checks 143, disagreements 0`, so no side changed.

## Module plan

### S3. Modules, and one spec signature changed (2026-11-22)

- The build plan (in the repo then, kept outside it since the publish-readiness pass) splits the rest of the spec
  into eight modules (M1 to M8) in dependency order, each with a line budget and the acceptance criteria it
  serves. The size checkpoint of plan step 5 runs after M5, when the selector, monitor, runner and parser are
  green. Line count before M1, from `.\demo.cmd counts`: 415 in 8 files (cap 3700).
- `Runner.run` and `Flakecheck.run` take a `Function<Scenario, Gateway>` where spec section 6 has a
  `Supplier<Gateway>`. `Flakecheck.run` gets one factory for every scenario, and `Gateway.start(Simulation,
  GatewayListener)` carries no links or options, so a supplier could not build a gateway for each scenario's
  links. The `Gateway` interface itself is unchanged, so the harness still sees only its four methods.
- The event-log line format is fixed in the plan (M5) before the runner is built, so the golden hash is pinned
  once. The seed is left out of the log, so a scenario with `randomness no` logs the same for every seed.

## Modules

### M1. Simulation, shared types, determinism and structure tests (2026-11-22)

Built to M1 of the build plan (kept outside this repo). The spec section 6 signatures are unchanged.

- `Simulation`: "in the past" means before the last event run, in (time, phase) order. While a `POLL` event at
  t runs, scheduling `INJECT` at t throws, and `POLL` or `PACKET` at t is allowed and runs after it. After
  `runUntil(end)` the clock is at `end`; if the last event ran at `end`, its phase still counts. `runUntil` with
  an end before the clock also throws.
- The monitor view is its own enum, `bench.link.MonitorView`. A new `LinkState` is the link at the initial
  enslave (ASSUMPTIONS 8): view `UP` with carrier, `DOWN` without, passing from 0, not silent, loss 0.
- `BondConfig` rejects negative times and a null policy. The parser checks ranges first, so this guards
  hand-built configs. Both effective delays are 0 with `miimon` 0, where ASSUMPTIONS 2 says they are unused.
- `PacketOutcome.reason` is null for a delivered packet. The four reasons are String constants named as
  ASSUMPTIONS 10 lists them. `Injection` nests its five records, so it needs no `permits` clause.
- `DeterminismRulesTest` scans for the spec section 3 list plus the calls that read a wall clock, the default
  time zone or the default locale (ground rule 29): `Clock.system`, `new Date()`, `TimeZone.getDefault`,
  `Locale.getDefault`, and `toLowerCase` or `toUpperCase` with no argument. `printf` is checked like
  `String.format` (first argument `Locale.ROOT`, also on the next line), because it formats with the default
  locale. The scan reads plain text, comments included, so comments in main code must not name these calls.
  Two of its tests feed the scanner bad snippets, so a scanner that finds nothing fails.
- `StructureTest` also pins the three limits at 3700, 120 and 200, so lowering them in `LineCounter` fails the
  build, and a `@TempDir` tree shows that each of the three problems is reported.
- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 28, Failures: 0, Errors: 0, Skipped: 0`, Maven's total
  time 38.343 s. `.\demo.cmd counts`: 843 lines in 24 files (cap 3700), so M1 added 428 lines against its budget
  of 250. Most of the excess is tests (each class has a failure case) and the accessors of `LinkState`. The
  figure is left for the size checkpoint after M5.

### M2. Scenario parser (2026-11-22)

Built to M2 of the build plan (kept outside this repo). The spec section 6 signatures are unchanged. Public:
`Scenario`, `TimedInjection`, `Expectation` (its five records nested, as `Injection` does), `ScenarioException`,
`ScenarioParser.parse(Path)` and `ScenarioLoader.load(Path folder)`, the loader the plan asks for. Package-private
helpers: `ScenarioLine` (one line's tokens and the shared checks), `LinkLine` (a `link` line) and
`AtAndExpectLines` (the second pass). `ScenarioParser` was split this way to stay near the 150-line aim.

- `ScenarioException` is unchecked. `getMessage()` is the whole `scenario <file> line <n>: <message>`;
  `file()`, `line()` and `problem()` give the parts, `problem()` being the message as worded in the table.
- Order of work: the first pass sorts the lines (unknown directive, duplicate, malformed, `link` lines); then the
  whole-file checks at the last line (`missing directive` for name, story, duration and randomness in that order,
  then expect, then the link count); then the setting values (name against the file name, numbers, allowed
  words, `option primary` declared); then the `at` and `expect` lines in file order; then `randomness yes` without
  a `loss` line. A file with several problems reports the first in this order.
- `ScenarioLoader.load` takes the `.txt` files directly in the folder, so nothing from `pending/`, sorted by the
  file name string. A hyphen sorts before a dot, so `failback-trap-fixed.txt` comes before `failback-trap.txt`,
  and every later table follows this order.

Readings of `SCENARIO_FORMAT.md` where its text leaves a choice (for the manager to confirm or move into that
file; the test engineer's malformed files should expect these):

1. `<directive>` in `malformed <directive> line` and `duplicate directive <directive>` is the directive's
   keywords from the directive list, without its values: `name`, `story`, `link`, `option miimon`, `probe every`,
   `at carrier-up`, `at set primary_reselect`, `expect active`, `expect lost`, `expect no-change between`. A line
   that stops before its second keyword uses the first alone (`malformed option line`, `malformed at line`).
2. `unknown directive <word>` is for the first word of a line. An unknown word after `at <ms>` or `expect` uses
   the allowed-values message, for example `explode is not one of: carrier-down carrier-up silent loss set`.
3. `randomness yes needs a loss line` is reported at the `randomness` line. A `loss` line with percent 0 counts.
4. `expect lost <n> needs randomness no` prints the number, for example `expect lost 5 needs randomness no`.
5. A number has one to nine digits. A longer one is refused as `not a whole number: <token>`, so every value
   fits an int.
6. `story` and `label` text is the line's remaining tokens joined by single spaces, so runs of spaces collapse.
   A link with no label gets its name as `LinkSpec.label`, which is what the timeline shows.
7. `TimedInjection.fileOrder` is the line's place among the file's `at` lines, from 0, and the list is in file
   order, so the runner can schedule injections in that order (ASSUMPTIONS 5).

Tests:

- `ScenarioParserTest`: one file with every directive, in a mixed order and in a folder named `pending`
  (declaration order of links, file order of injections at the same millisecond and with an earlier time on a
  later line, runs of spaces, a leading space, comment and blank lines); the defaults, in a file with CRLF line
  ends; a table of 19 one-line changes to a valid file, the nine problems of spec section 5.3 first, then one row
  for each other message of the format's error table, each asserting the file in forward slashes, the line and the
  message; and whole-file problems at the last line, or line 0 for an empty file. The test-only malformed files
  in `src/test/scenarios/` are left for the test engineer, as the plan says.
- `ScenarioLoaderTest`: file name order with `pending/` and a non-`.txt` file skipped; a broken file stops the
  load with its own name and message; every shipped file parses, with one injection per `at` line and one
  expectation per `expect` line, and the pending file parses with its policy change. No oracle file was edited.
- `.\mvnw.cmd -B "-Dtest=ScenarioParserTest" test`: BUILD SUCCESS, `Tests run: 22, Failures: 0, Errors: 0,
  Skipped: 0`. `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 53, Failures: 0, Errors: 0, Skipped: 0`,
  Maven's total time 33.843 s.
- `.\demo.cmd counts`: 1501 lines in 35 files (cap 3700); largest class 157 lines, `ScenarioParserTest`. M2
  added 658 lines against its budget of 320. The format's error table has 21 messages and each needs its own
  check and a test row. The first green version counted 1542 lines, with `ScenarioParser` at 195, so its settings
  were moved into one map keyed by their keywords and the link line into its own class. The figure is left for
  the size checkpoint after M5.

### M3. Selector and MII monitor (2026-11-22)

Built to M3 of the build plan (kept outside this repo), after the oracle copy-back commit. The spec section 6
signatures are unchanged. `ActiveBackupSelector` also has `active()`, `reselect()` and `setReselect(Reselect)`,
the setter the plan asks for: it only stores the policy (ASSUMPTIONS 18).

- Split of work: the selector reads the monitor views and never changes them; the monitor changes every view.
  `onLinkDisabled` applies ASSUMPTIONS 6 to up links only. When the active link is lost and no link is up, the
  monitor calls `onNoActiveLink` (ASSUMPTIONS 16) and enables the link it returns at that same poll. That is the
  only place `onNoActiveLink` is called; with an active link it changes nothing.
- ASSUMPTIONS 15 is read as the oracle notes read it (gaps, item 4): a link in `DOWN` seen with carrier while no
  link is active goes straight to `UP` and is made active through `onLinkEnabled`. "Started waiting earliest" in
  ASSUMPTIONS 16 is the start of the link's current `GOING_UP` wait (gaps, item 2), the time `LinkState` keeps
  with the view. Links not yet examined in a poll count by their view at that moment (gaps, item 1).
- Waits end at the poll where the poll time is at least the wait start plus the effective delay. Effective delays
  are whole multiples of `miimon`, so this is the poll ASSUMPTIONS 3 and 4 name.
- Model notes: each view change gives one note, `<link> <VIEW>: <why>`, for example
  `eth0 GOING_DOWN: carrier gone, waiting out downdelay 200`. `start()` adds one note at t=0 for each delay cut by
  ASSUMPTIONS 2 (`downdelay 250 acts as 200: cut to a whole multiple of miimon 100`) and, with `miimon` 0, one note
  that no polls run. These notes reach the M5 event log and so the golden hash.
- `activeChanged` reasons: `active link disabled`, `active link disabled, no link up or waiting`,
  `active link disabled, earliest waiting link used at once`, `link enabled with no active link`, and
  `primary enabled, primary_reselect <policy>`.
- Left for the manager: a link in `GOING_DOWN` whose carrier comes back while no link is active. ASSUMPTIONS 3 says
  nothing else changes, so the bond keeps no active link although a link is `UP`. It can happen when the active
  link is disabled while every other link is waiting out `downdelay`. No shipped scenario reaches it, and the
  model follows the entry as written.

Tests: one per rule R01 to R14 and R16, each display name starting with the rule id and its `howto_ref` from
`rules/RULES.csv`. `ActiveBackupSelectorTest` (R07 to R12) moves views by hand and calls the event methods: the
primary before earlier links on a failure, and not while it waits out `downdelay`; `always` twice over a slower
primary; seven speed and duplex pairs for `better`, equal speed included; `failure` with a non-active link lost
and a stored policy change that picks nothing; R11 and R12 under all three policies, with the primary down and
with every link down at the first enslave. `MiiMonitorTest` (R01 to R06, R13, R14, R16) schedules carrier
changes as injections in one `Simulation` with the monitor: a loss undone between polls is not seen, `miimon` 0,
a carrier return inside the down wait, 250 acting as 200 and 290 acting as 200 with their notes, no link active
then `updelay` skipped and later applied again, the earliest waiting link used before one declared earlier, and
two bounces cancelling the up wait.

Cross-check against the oracle's files: a scratch program outside the repo
(`C:\scratch\failover-m3-check\M3OracleCheck.java`, run with `java -cp target/classes`) ran the selector and
monitor, with a stand-in probe, over the 17 shipped scenario files and seed 42: 95 expectations checked, 0
disagreements. Over `scenarios/pending/`: 2 of its 5 expectations disagree (`expect active eth0 at 2550` and
`expect changes 2`), as expected while R18 only stores the policy. The stand-in probe is not the M4 probe, so the
lost counts are checked again by `ScenarioFactoryTest` in M5. No oracle file was edited.

- `.\mvnw.cmd -B "-Dtest=ActiveBackupSelectorTest,MiiMonitorTest" test`: BUILD SUCCESS, `Tests run: 15,
  Failures: 0, Errors: 0, Skipped: 0`. `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 68, Failures: 0,
  Errors: 0, Skipped: 0`, Maven's total time 19.507 s.
- `.\demo.cmd counts`: 2017 lines in 39 files (cap 3700); largest class 167 lines, `MiiMonitorTest`. M3 added 516
  lines against its budget of 450. The figure is left for the size checkpoint after M5.

### M4. Bonding gateway and traffic probe (2026-11-22)

Built to M4 of the build plan (kept outside this repo). The spec section 6 signatures are unchanged. `LossRun` is a
top-level record in `bench.traffic`, beside `PacketOutcome`: the spec lists it with `TrafficProbe` without saying it
is nested, and `RunResult` in M5 can import it directly.

- `BondingGateway(BondConfig, List<LinkSpec>)` makes one `LinkState` per link in declaration order. `start` makes
  the first choice (ASSUMPTIONS 8) and then starts the `MiiMonitor`. A gateway serves one run: a second `start`
  throws `IllegalStateException`, and so do `inject` and `send` before `start`. An unknown link name throws
  `no link named <name>`; the parser refuses an undeclared link first, so only hand-built injections reach it.
- `inject` follows ASSUMPTIONS 9 and 11. `carrier-up` on a link without carrier sets carrier and the passing time
  (now plus the warm-up); on a link that has carrier it changes nothing, its warm-up included. `SetReselect`
  only stores the policy through `ActiveBackupSelector.setReselect` and adds one model note,
  `primary_reselect <policy> stored, no new choice made (R18 not built)`. Only the pending file has a `set` line,
  so the note is not in any shipped scenario's event log or the golden hash; the R18 extension replaces it.
- `send(nowMs)` checks in the order of ASSUMPTIONS 10 and uses `nowMs` for the warm-up. It draws one
  `nextDouble()` from `Simulation.random()` only for a packet that passes the first three checks on a link with a
  loss percent above 0, and loses it when the value times 100 is below the percent (ASSUMPTIONS 11).
- `TrafficProbe.start()` schedules the first packet at t=0 in phase `PACKET`; each packet schedules the next while
  its time is below the duration. A duration of 0 sends nothing; an interval of 0 or less, or a negative
  duration, is refused. A loss run goes on while consecutive packets are lost for the same reason; a delivered
  packet or another reason starts a new run. A lost outcome with no reason is refused.

Tests: `BondingGatewayTest` has the two rule tests that complete R01 to R17, display names starting with the rule
id and its `howto_ref`: R15 runs the failback-trap story on two hand-built links with up delays 200 and 600 and
compares the link changes and loss runs; R17 runs the silent-link story and checks no change, no model note and
one `NOT_PASSING` run. Three more: a carrier-up on a link that has carrier, a stored policy that takes effect at
the next enable (a case where the R18 choice would change nothing either way, so the test still holds once R18
is written), and misuse. `TrafficProbeTest` (5): `NO_ACTIVE_LINK`; `CARRIER_DOWN` during a down wait, with the link
also silent so the order is checked; `NOT_PASSING` in a warm-up the monitor never saw and in a silence, with runs
split by reason and by a delivered packet; `RANDOM_LOSS` against a `Random(7)` replica, with no draw for a silent
packet; and a 6000 ms run with all four reasons where sent equals delivered plus lost and the runs add up to the
lost count.

Cross-check against the oracle's files: a scratch program outside the repo
(`C:\scratch\failover-m4-check\M4OracleCheck.java`, run with `java -cp "target\classes;C:\scratch\failover-m4-check\out"`)
ran `BondingGateway` and `TrafficProbe` over the 17 shipped files with seed 42 (95 expectations) and over
`tunnel-random-loss` with seeds 1 to 50 (250 more): 0 disagreements, every `expect lost` matched exactly, and
sent equalled delivered plus lost in every run. `tunnel-random-loss` lost between 101 and 138 packets over seeds 1
to 50 (its expectation is at most 400). The pending file disagrees on the same 2 of its 5 expectations as in M3,
as expected while R18 only stores the policy. No oracle file was edited.

- `.\mvnw.cmd -B "-Dtest=BondingGatewayTest,TrafficProbeTest" test`: BUILD SUCCESS, `Tests run: 10, Failures: 0,
  Errors: 0, Skipped: 0`. `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 78, Failures: 0, Errors: 0,
  Skipped: 0`, Maven's total time 33.565 s.
- `.\demo.cmd counts`: 2450 lines in 44 files (cap 3700); largest class 167 lines, `MiiMonitorTest`. M4 added 433
  lines against its budget of 300: 170 in the three main classes and 263 in the two test classes. A first green
  version counted 2463; a gateway test of the first choice at start was dropped, because the R15 and R17 tests
  and `ActiveBackupSelectorTest` (R12) already cover it. The total is already above the 2,400 of the size
  checkpoint, which the plan runs after M5.

### M5. Runner, event log, replay tests and scenario tests (2026-11-22)

Built to M5 of the build plan (kept outside this repo). Public in `bench.run`: `ChangeEvent`, `ExpectationResult`
(plus `expected()`, the expectation in its file words, used for test names and output), `RunResult` (plus
`allMet()`), `EventLog` with `sha256(List<String>)`, and `Runner.run(Scenario, long seed, Function<Scenario,
Gateway>)`, the one signature change logged in S3. `Runner.bondingGateway(Scenario)` is the factory that `Main` and
the tests pass as `Runner::bondingGateway`; it lives in `bench.run` because `bench.gateway` must not depend on
`bench.scenario`.

- `EventLog` is the `GatewayListener` of the run, so model notes and link changes land in the log as the gateway
  reports them. The package-private `RecordingGateway` stands between the probe and the gateway: it passes every
  call on, adds a `lost` line for each lost packet, and measures outages as the plan defines them. All three kinds
  of line are written while the events run, so the log is in run order with no sorting.
- Order of work in `run`: schedule the injections (phase `INJECT`, file order), start the gateway, read its first
  active link, start the probe, run to `duration`, add the summary line, check the expectations. Notes written by
  `MiiMonitor.start()` (delay rounding, `miimon` 0) come first in the log, at t=0, before any t=0 injection line.
- `expect active <link> at <t>` reads the `to` of the last change at or before t, else the first choice at t=0.
  `actual` is in the expectation's own words (`active cell0 at 2550`, `changes 1`, `lost 5`) and, for no-change,
  `<n> changes between <a> <b>`.
- Injection words: `carrier-up <link>` without `warmup` when the warm-up is 0 (the parser stores an absent warm-up
  as 0, so `warmup 0` in a file logs the same as no warm-up); a loss percent is logged as a whole number when it is
  one, which is every parsed value.
- `Main`: `run <name> [--seed N]` (seed 42 by default) looks in `scenarios/`, then `scenarios/pending/`; `replay`
  only in `scenarios/` and needs `--seed`. A name is lower-case letters, digits and hyphens, and a seed 1 to 18
  digits, so no name can reach outside `scenarios/`. `run` prints the log, one `met:` or `NOT MET:` line per
  expectation with what the run showed, and `expectations met <k> of <n>`; exit 1 if one is not met. A parse
  problem prints the parser's message and exits 2. M7 replaces this output with the timeline.
- `CrossJvmReplayTest` sends the child's output to a file in a `@TempDir`, so a full pipe cannot stall it, and calls
  `destroyForcibly()` then fails with a plain message if `waitFor(180, SECONDS)` runs out. The child inherits the
  working directory, which Surefire sets to the repo root.
- `RuntimeReselectChangeTest` carries the `@Disabled` text of spec section 11, split over two string pieces so the
  line stays under 120 characters; the annotation value is the exact sentence.

Golden hash: `GoldenHashTest` was left out of the first green `.\mvnw.cmd -B verify` (`Tests run: 184, Failures: 0,
Errors: 0, Skipped: 1`). After it, `.\demo.cmd replay failback-trap --seed 42` run twice printed
`sha256 d6db11d5fcfcdeca9ca783ee568d73951c1d8f2515dbba3a52ab23f778784db0` both times, exit 0, and that value was
pinned as the literal. Any later change to it gets a line here.

Scenario tests: `ScenarioFactoryTest` made 95 dynamic tests (one per `expect` line of the 17 shipped files, seed 42)
and all 95 were met, so M5 adds nothing to the disagreement log. The pending file, run with `.\demo.cmd run
runtime-reselect-change`, meets 3 of its 5 expectations and exits 1; the 2 not met (`active eth0 at 2550`, `changes 2`) wait for
the R18 extension, as in M3 and M4. No oracle file was edited.

Tests added: `ScenarioFactoryTest`, `ReplayDeterminismTest` (every shipped scenario twice in one JVM; also
`failback-trap` logs the same with seeds 42 and 7, and `tunnel-random-loss` differs between seeds 1 and 2),
`CrossJvmReplayTest`, `GoldenHashTest`, `RuntimeReselectChangeTest` (the one skipped test), `RunnerTest` (SHA-256 test
vectors and the line-feed join; the first log lines and summary of `failback-trap`; longest outage 230 in
`failback-trap`, 950 across two loss reasons in `all-down-first-up`, 1950 to the end of the run in `monitoring-off`;
a test-only file in a `@TempDir` where six of seven expectations are wrong, each reported with what the run showed),
and three `MainTest` cases (replay output and hash line, run exit 0 and 1, exit 2 for bad usage, a pending name in
`replay` and a parse problem).

- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 185, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time
  52.642 s. `CrossJvmReplayTest` took 1.844 s in that run.
- `.\demo.cmd counts`: 2988 lines in 56 files (cap 3700); largest class 167 lines, `MiiMonitorTest`. M5 added 538
  lines against its budget of 330: 288 in main code (231 in `bench.run`, 57 in `Main`) and 250 in tests.

### Size checkpoint after M5 (2026-11-22)

Plan step 5 and spec section 16: the selector, monitor, runner and parser are green, and `.\demo.cmd counts` prints
`Java lines (non-blank, non-comment, src/main plus src/test): 2988 in 56 files (cap 3700)`. That is over 2,400, so
the cut order of spec section 16 applies before M6 starts. The M6 to M8 budgets add 930 lines, which would pass the
3,700 cap. The cut items, in order, and where each falls: the `tunnel-random-loss` scenario and the seed sweep (M6;
same-seed runs stay), the `--detail` timeline (M7), the `coverage` command (M6; `CoverageTest` and `RULES.csv`
stay), the longest-outage column (`RecordingGateway` and `RunResult` in M5, the table in M7), unit tests beyond the
minimums of spec section 11. Which items to apply is left to the manager; the M5 builder removed nothing, and no
oracle file was touched.

### Cut order applied at the checkpoint (2026-11-22)

Manager's decision on the checkpoint above. Spec section 16 says over 2,400 means applying the cut order now, and
plan step 5 says the same over 65 percent of the cap (2,405 of 3,700). At 2988 both apply. The projection agreed:
M1 to M5 added 2573 lines against budgets of 1650 (428 of 250, 658 of 320, 516 of 450, 433 of 300, 538 of 330), and
at that rate the 930 lines budgeted for M6 to M8 would end near 4,400 before the test engineer and the review fixes.
So all five items were applied, in order:

1. The `tunnel-random-loss` scenario and the seed sweep. `git rm scenarios/tunnel-random-loss.txt` (the file is in
   commit 914ca1d if it is ever wanted back). In `rules/RULES.csv` its name was taken out of the scenarios column of
   R01 and R03, which keep `clean-failover` and `downdelay-wait`; their contrast text did not name it and is
   unchanged. No expectation of any other scenario was edited. `oracle/NOTES.md` is unchanged, so its section 3.17
   and the rows that name the file describe a scenario that no longer ships. `ReplayDeterminismTest` lost the test
   that ran this file with seeds 1 and 2 (and `failback-trap` with seeds 42 and 7). `ScenarioFactoryTest` now makes
   90 dynamic tests, not 95, because the file had 5 `expect` lines. The seed sweep was not built and leaves M6, with
   the `seeds` parameter of `Flakecheck.run` and `FlakeReport`, a change to spec section 6 made by this cut. The
   format keeps `randomness yes` and `loss`; the parser, gateway and probe support them and their tests stay, but no
   shipped scenario uses them now. Criterion 10's random-loss part goes with this item (spec section 9), and the
   "17 files" of spec section 11 becomes 16, as the stop line allows.
2. The `--detail` timeline. Not built; dropped from M7. `run` keeps its M5 output (the event log, which already holds
   the model notes, then one line per expectation), so there is no `--detail` flag and no `TimelinePrinter.detail`.
3. The `coverage` command. Not built; dropped from M6 with `CoverageTable`. `CoverageTest` and `RULES.csv` stay, and
   M6 gives `CoverageTest` the checks criterion 7 keeps. Criterion 7's command part goes with this item.
4. The longest-outage column. Removed from `RecordingGateway` (the outage measure), `RunResult` (the
   `longestOutageMs` component, a change to spec section 6 made by this cut), `Runner`, and `RunnerTest` (the
   outage test and one assertion in the not-met test). The event log never held the outage, so the golden hash is
   unchanged: `.\demo.cmd replay failback-trap --seed 42` printed
   `sha256 d6db11d5fcfcdeca9ca783ee568d73951c1d8f2515dbba3a52ab23f778784db0` after the cut. M7's table drops the
   column.
5. Unit tests beyond the minimums of spec section 11. Removed: `BondConfigTest` (its rounding and `miimon` 0 cases
   are also the R02, R04 and R06 rule tests; its check that negative times and a null policy are refused had no
   other test, and `BondConfig` still refuses them); the three `BondingGatewayTest` tests that were not rule tests
   (carrier-up on a link that has carrier, `SetReselect` only storing the policy, misuse refused); and
   `ScenarioLoaderTest`'s shipped-file test (every shipped file is also loaded by `ScenarioFactoryTest` and
   `ReplayDeterminismTest`, and the pending file is parsed again once `RuntimeReselectChangeTest` is enabled). Kept,
   although beyond the minimums, because each is the only check of a spec contract: `RunnerTest`'s SHA-256 test
   vectors and line-feed join, its log-line format test, and its test that every kind of expectation can fail and
   says what the run showed. `LineCounterTest` is inherited tooling and stays. Dropped from the plans by this item
   before being built: `TimelinePrinterTest` (M7), and further malformed parser rows (the table has 19, the minimum
   is 12, so the test engineer adds valid cases only). These tests were cut for size under spec section 16, not to
   get a green build: each passed in the last run before the cut (185 tests, 0 failures).

After the cut:

- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 170, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time
  01:00 min. `ScenarioFactoryTest` ran 90.
- `.\demo.cmd counts`: `Java lines (non-blank, non-comment, src/main plus src/test): 2853 in 55 files (cap 3700)`;
  longest line 119 characters; largest class 167 lines, `MiiMonitorTest`.
- Budgets for the rest, in counted lines: M6 150, M7 260, M8 120, the test engineer's step 140, the review fixes
  100. Together 770, which puts the projection at 3,623 against the cap of 3,700. The build plan (in the repo then,
  kept outside it since the publish-readiness pass) carries the rewritten M6 to M8 briefs.
- Stop rule: if `counts` after any step plus the budgets still to come passes 3,700, that step stops and reports. A
  builder whose first green version is over its budget makes it leaner before committing. With the cut order used
  up, any further room comes from leaner code or from more of item 5 (the `RunnerTest` tests kept above), never from
  the list spec section 16 says is never cut.

### M6. Flakecheck and coverage checks (2026-11-23)

Built to M6 of the build plan (kept outside this repo) as rewritten at the checkpoint (no seed sweep, no `coverage`
command, no `CoverageTable`). Public in `bench.check`: `FlakeStatus`, `FlakeRow`, `FlakeReport` with `ready()` and
`lines()` (the report as printed, so `Main` and M7's demo summary share one wording), and
`Flakecheck.run(List<Scenario>, int sameSeedRuns, Function<Scenario, Gateway>)` with the constants `SEED` (42) and
`DETERMINISM_BUG`. In `bench.report`: `RulesCsv` with `FILE` and `rows(Path)`.

- Status: each scenario runs once, then `sameSeedRuns - 1` more times, all at seed 42. A hash that differs from the
  first run's makes the row FLAKY with the reason "same seed, different event log: a determinism bug". Otherwise the
  row is FAILING when the first run missed an expectation: the expectations are checked from the logged link changes
  and lost count, so runs with the same log have the same results. The FAILING reason is "an expectation is not met
  (demo run <name> lists it)", pointing at the command that prints every expectation's result rather than repeating
  one. A STABLE row's reason is empty. `minLost` and `maxLost` are over all the runs.
- Seed label: each printed row ends with "randomness no: seed-independent" or, for a `randomness yes` scenario (none
  ships now), "randomness yes: same-seed runs only, the seed sweep is not built". The first three lines say how many
  runs at which seed, that it guards the harness's own determinism (same seed, same event log), and that it does not
  detect real-world flakiness and runs no seed sweep. NOT READY is followed by one line per FAILING or FLAKY row with
  its status, reason and `replay: demo replay <name> --seed 42`.
- `Main`: `flakecheck [--runs K]`, K one to three digits and at least 2 (one run has nothing to compare), default 3.
  Exit 0 READY, 1 NOT READY, 2 for bad usage or a scenario file problem (message printed, as `run` does). The usage
  line gains `flakecheck [--runs K]` and names no `coverage` and no `--seeds`. The package-private
  `Main.flakecheck(args, gateways, out)` takes the gateway factory, so the test engineer's unstable double can show
  exit 1 through `Main`. For the same reason `FlakecheckTest` sits in package `bench`, next to `MainTest`.
- `RulesCsv.rows` skips the header line and splits each row at commas outside double quotes, then drops the quotes
  (the file has no quote inside a field). It replaces `CoverageTest`'s own split; `CoverageTest` still reads the raw
  lines for the header and the statement-quoting check, and its six-fields check passes on every row.
- `CoverageTest`: the coverage checks the old class comment left for `CoverageTable` are now in `CoverageTest`, since
  that class was cut. One new test: every row names at least one scenario file that exists and has a non-empty
  contrast; only R18 names a file under `scenarios/pending/`; every shipped scenario (the loader's list, so not
  pending) is named by a row. R18 is held to the scenario and contrast checks as well, which is stricter than the
  plan's "every row other than R18"; it passes because R18 names `pending/runtime-reselect-change` and has a
  contrast. In the first test two one-use variables were folded into their asserts; the asserts are unchanged.
- No oracle file was edited and no expectation disagreed, so nothing goes to the disagreement log. Left for the test
  engineer, as the plan says: the unstable `Gateway` double (FLAKY, NOT READY, exit 1) and the wrong-expectation
  scenario in `src/test/scenarios/` (FAILING).

Runs:

- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 173, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time
  38.329 s. `FlakecheckTest` ran 2 tests and `CoverageTest` 2.
- `.\demo.cmd flakecheck`: 16 rows, each STABLE and seed-independent, then `READINESS READY`, exit 0.
  `.\demo.cmd flakecheck --runs 1` prints the usage line and exits 2.
- `.\demo.cmd counts`: `Java lines (non-blank, non-comment, src/main plus src/test): 3032 in 61 files (cap 3700)`.

Size: the first green version added 246 counted lines against the M6 budget of 150 (3099 in all). It was made leaner
before committing (`ready()` as one `allMatch`, the FAILING reason pointing at `run`, a shorter field split, fewer and
merged tests, one shared line formatter) to 179 added lines, 3032 in all. That is 29 over the M6 budget and over the
3003 the M6 brief names. With the budgets still to come (M7 260, M8 120, the test engineer 140, the review fixes 100,
together 620) the projection is 3652, under the 3700 cap, so the stop rule does not trigger. The further cuts found
would each drop behaviour (exit 2 for a scenario file problem in `flakecheck`, the usage checks in `FlakecheckTest`,
or an unchecked reader that M7 would then wrap), so they are left to the manager.

### M7. Report, demo and full command line (2026-11-23)

Built to M7 of the build plan (kept outside this repo) as rewritten at the checkpoint (no `--detail`, no
`TimelinePrinter.detail`, no longest-outage column, no `TimelinePrinterTest`). Public in `bench.report`:
`TimelinePrinter.plain(Scenario, RunResult)`, `ScenarioTable.format(List<RunResult>)`, `SampleOutput` with `HEADER`,
`SCENARIOS`, `headline()`, `table()` and `demo(FlakeReport)`, and a fourth line in `Counts.block()`. In
`bench.check`, `FlakeReport.readiness()` (the readiness line and each non-STABLE row's reason and replay command)
was split out of `lines()`, which now calls it, so `flakecheck` and the demo print the same readiness wording.

- `sample headline` is demo parts 2 to 4: the `failback-trap` story and plain timeline, the contrast line and the
  replay line. The replay line is in it because spec section 12 puts "a failover timeline and a replay command" on
  the README first screen and criterion 12 normalises "the hash suffix" in the README blocks. `sample table` is the
  scenario table only. The demo is `HEADER`, `headline()`, `table()`, then the flakecheck summary and readiness.
- Timeline rows: each injection (from the scenario, in the link labels' words), each link change and each loss run
  (from the run), sorted by time, then by the run's phase order (injections, polls, packets), so a loss run that
  starts at a change's time comes after it. The ACTIVE column is the link in use after the row. `RunResult` has no
  first-active field and spec section 6 was left as it is, so the link in use before the first change is that
  change's `from`; with no change at all, a fresh `BondingGateway` is started on a new `Simulation` and its first
  choice is read (ASSUMPTIONS 8). A change says "traffic moves back to" when the link was in use earlier in the run.
  A carrier-up with a warm-up says "passes nothing until" the carrier-up time plus the warm-up. Loss reasons in plain
  words: `NO_ACTIVE_LINK` "no link is in use", `CARRIER_DOWN` "active link has no carrier, still in use",
  `NOT_PASSING` "active link has carrier but passes nothing" (warm-up or silence, so no "yet"), `RANDOM_LOSS`
  "random loss on the active link".
- Contrast line: the packets of each run's `NOT_PASSING` loss runs, the `updelay` option as written in each file,
  and each run's whole lost count in brackets. Every figure is printed from the two runs, so the longer up delay
  shows 0 only because its run lost 0 packets with that reason.
- Scenario table: rule ids are the ids of `rules/RULES.csv` rows (through `RulesCsv`) whose scenarios column, split
  at spaces, holds the scenario name; expectations met are printed "k of n".
- `Main`: no arguments or `demo` runs the demo (exit 0 READY, 1 NOT READY, 2 for a scenario file problem);
  `counts`, `sample headline` and `sample table` share one helper that prints the message and exits 2 when a file
  is missing or broken (the old `counts` exited 1 for a missing `src` and added "run it from the repo root"; with
  the scenario count in the block it can now meet a parse problem too, so it follows the spec's 2). Extra arguments
  after `demo`, `counts` or `sample` are bad usage, exit 2; before, `demo x` and `counts x` ran. `run`, `replay` and
  `flakecheck` are unchanged. The skeleton's one-line demo text and its two tests are gone.
- `Counts` fourth line: `Scenario files (pending/ not counted): <files> with <expectations> expectations`, through
  `ScenarioLoader`. `CountsTest` checks it against its own count of `expect ` lines in the raw files, not through the
  parser.
- Tests: `MainTest` rewritten at 95 counted lines (demo line 1 holds the model sentence, the timeline, contrast,
  replay and table header lines in order with spaces collapsed, two table rows and `READINESS READY`; `counts` and
  `sample` print exactly `Counts.block()`, `headline()` and `table()`; the replay hash line; `run` exit 0 and 1; eight
  bad usages and a parse error exit 2). The `demo` word is run by `AsciiOutputTest` (exit 0, ASCII), so `MainTest`
  does not run the whole demo twice. `AsciiOutputTest` checks the UTF-8 bytes of `demo`, `sample headline`, `sample
  table` and `counts`.
- No oracle file was edited and no expectation disagreed, so nothing goes to the disagreement log.

Runs:

- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 175, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time
  57.841 s. `ScenarioFactoryTest` ran 90, `AsciiOutputTest` 4, `MainTest` 5.
- `.\demo.cmd`: exit 0, first line the header with the model sentence, last line `READINESS READY`; the replay line
  shows `d6db11d5fcfcdeca`, the start of the pinned golden hash.
- `.\demo.cmd counts`: `Java lines (non-blank, non-comment, src/main plus src/test): 3290 in 65 files (cap 3700)`,
  longest line 120 characters, largest class 167 lines, and `Scenario files (pending/ not counted): 16 with 90
  expectations`, equal to the 90 dynamic tests of `ScenarioFactoryTest` (criterion 8).

Size: the first green version added 264 counted lines against the M7 budget of 260, with `MainTest` at 101 against
its 95. It was made leaner before committing (the second full demo run and one story assert dropped from `MainTest`,
two result asserts merged into one stricter list assert) to 258 added lines, 3290 in all. With the budgets still to
come (M8 120, the test engineer 140, the review fixes 100) the projection is 3650, under the 3700 cap.

### M8. README and its drift tests (2026-11-23)

Built to M8 of the build plan (kept outside this repo). New: `README.md`, and in package `bench` (next to
`MainTest`, because `Main.run` is package-private) `ReadmeBlocksTest`, `ReadmeFirstScreenTest` and
`FixturePathCaseTest`. No main code changed.

- README order follows spec section 12. First screen: the title, the spec's first line word for word, the
  `sample headline` block, the model line, "What this shows" as a list, and the spec's draft role line with an HTML
  comment above it saying it is a draft for Alex to confirm before any push. Below: how to run, the scenario table,
  the counts block, how it works, how the tests were checked, limits, next step, licence and sources.
- Blocks: each sits between `<!-- <name>:start -->` and `<!-- <name>:end -->` lines (names `sample:headline`,
  `sample:table` and `counts`) inside a `text` code fence. `ReadmeBlocksTest` runs `Main.run` with each command and
  compares the printed text with the fenced text after normalising both: carriage returns dropped, back slashes made
  forward slashes, and the 16 hex characters in `(log sha256 ...)` masked. Any other figure, including the line
  counts, must match, so every later step that changes Java lines pastes a new `counts` block.
- `ReadmeFirstScreenTest`: the README starts with `# Failover Bench`, a blank line and the spec's first line; that line
  has none of the networking terms criterion 12 lists (whole words, any case); the first screen holds the model
  sentence; the whole README has no number followed, within one word, by "test" or "tests", and no "tests run"; and
  every prose sentence above the first `## ` heading has at most 25 words. Prose leaves out code fences, headings and
  comment lines, and is split at blank lines, at list items and after `.`, `!` or `?`. A second test feeds the
  splitter and both patterns hand-made text, so a check that finds nothing fails.
- `FixturePathCaseTest`: the data paths the code names (`RulesCsv.FILE`, `SampleOutput.SCENARIOS`, the two
  failback-trap files, `scenarios/pending`, `README.md`, the two files the demo scripts start) and every scenario
  file named in `RULES.csv` equal their `toRealPath()` form relative to the repo root, letter case included. A
  second test shows `rules/rules.csv` does not pass.
- Timings: `evidence/timings.txt` does not exist yet, so "How to run" lists the commands without times, with an HTML
  comment where the DevOps step adds them (demo median beside the `java Hello.java` baseline median).
- Left out, because the part is not built yet: the seeded invariants wording of spec section 12 item 10 ("no
  violation found in N seeded runs"), since `SeededInvariantsTest` is the test engineer's step. The test engineer
  adds that line with N from its own run. The README names the cut parts (seed sweep, random-loss scenario) only as
  cut, and does not name the `coverage` command, `--detail` or the longest outage.
- Drift check by hand: with "23 packets" changed to "24" in the headline block and a test count and a long sentence
  added to the first screen, `ReadmeBlocksTest` failed on the `sample headline` block and `ReadmeFirstScreenTest` on
  the test count. The README was restored from a copy in `C:\scratch\failover-m8` and its hash compared.
- The spec's grep checks for criteria 18 to 23 were run in Git Bash from a script in `C:\scratch\failover-m8`, deleted
  afterwards so no pattern is stored. Each printed nothing, and `grep -c "<dependency>" pom.xml` printed 1.
  `java tools\JavaCheck.java` exited 0.

Runs:

- `.\mvnw.cmd -B "-Dtest=ReadmeBlocksTest,ReadmeFirstScreenTest,FixturePathCaseTest" test`: BUILD SUCCESS,
  `Tests run: 8, Failures: 0, Errors: 0, Skipped: 0`.
- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 183, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time
  44.091 s.
- `.\demo.cmd replay failback-trap --seed 42`, run twice: both printed
  `sha256 d6db11d5fcfcdeca9ca783ee568d73951c1d8f2515dbba3a52ab23f778784db0`.
- `.\demo.cmd flakecheck`: 16 rows, each STABLE and seed-independent, then `READINESS READY`, exit 0.
- `.\demo.cmd counts`: `Java lines (non-blank, non-comment, src/main plus src/test): 3416 in 68 files (cap 3700)`.

Size: the first green version added 178 counted lines against the M8 budget of 120 (3468 in all), which with the
240 lines still budgeted (the test engineer 140, the review fixes 100) would have passed the cap. It was made leaner
before committing (one block reader with no list handling, one sentence splitter on a single pattern, the two README
checks in one test, the README link scan dropped from `FixturePathCaseTest`) to 126 added lines, 3416 in all. That
is 6 over the M8 budget; with the 240 still to come the projection is 3656, under the 3700 cap, so the stop rule
does not trigger.

## Test engineer step (2026-11-23)

Plan step 6 and spec sections 11 and 17 item 2, run by an agent that wrote none of the modules. No main code and no
oracle file was changed. Teeth mechanism for this repo (plan section (d)): a contrast scenario per rule, seeded
invariants, replay hashes. The replay hashes were already in place (`ReplayDeterminismTest`, `CrossJvmReplayTest`,
`GoldenHashTest`); this step added the contrast runs and the seeded invariants.

Full comparison against the oracle's expected results. A scratch program outside the repo
(`C:\scratch\failover-te-check\OracleCompare.java`, run from the repo root with `java -cp target/classes` after a
green `.\mvnw.cmd -B verify`) printed one line per check and ended `checks 143, disagreements 0`:

- `oracle/NOTES.md` section 3, the 16 shipped scenarios at seed 42 (96 checks): every link change (time, from, to),
  every loss run (first and last packet, count, reason), packets sent, delivered plus lost, every monitor view change
  the working names (read from the model notes in the event log), and all expectations met.
- `tunnel-random-loss`, cut at the checkpoint, taken from commit `914ca1d` into the scratch folder (4 checks): over
  seeds 0 to 4999 every expectation held for every seed, packets lost ranged from 83 to 152, and the link changes and
  view changes were the same for every seed, as section 3.17 and section 6 of the notes state.
- `scenarios/pending/runtime-reselect-change` with R18 not built (4 checks): 3 of 5 expectations met, the 2 not met
  are `active eth0 at 2550` and `changes 2`, one change at 1100, 5 lost, as section 3.18 states for the model as built.
  This is the expected state of the hand-written extension, not a disagreement.
- The contrast column of `rules/RULES.csv` with notes section 5 (39 checks): 13 runs where one edited line of a
  scenario stands in for the rule being ignored, each compared on its link changes (times included), packets lost, and
  whether the scenario's own expectations fail. R04 and R06 use 300 for an uncut 250 or 290, which ends the wait at
  the same poll (notes, gaps item 7). R07 has the same contrast run as R08. R12 removes `option primary`, which gives
  the first up link in declaration order at the first enslave, the reading in gaps item 7. R17 replaces `silent cell0
  on` with a carrier loss at the same time. Not compared: R11, R13 and R14, whose "rule ignored" runs need a rule
  switched off in the model, which this step may not change; R18's contrast is the as-built run above.

Tests added (each passed; `.\mvnw.cmd -B "-Dtest=SeededInvariantsTest,RunnerTest,FlakecheckTest,ScenarioParserTest,FixturePathCaseTest" test`:
BUILD SUCCESS, `Tests run: 51, Failures: 0, Errors: 0, Skipped: 0`):

- `SeededInvariantsTest` (new, `bench.run`): 200 schedules, seeds 1 to 200, each from its own `java.util.Random`: options
  from small fixed sets (`miimon` 0, 50 or 100; each delay 0, 90, 200 or 250; no primary, `eth0` or `cell1`; any
  policy), three links each with carrier at start three times in four, and 5 to 24 injections at random times over
  10,000 ms (carrier down, carrier up with or without a 300 ms warm-up, silence on or off, and in about half the runs
  loss of 0, 25 or 50 percent). After each run it checks the four invariants of spec section 11: one active link at a
  time (every reported change starts from the link the first choice or the previous change left active), sent equals
  delivered plus lost, event-log times do not go back, and with `miimon` above 0 the active link has no carrier for at
  most effective `downdelay` plus `miimon` milliseconds in a row, counted per millisecond against the carrier the
  schedule sets. The first choice is read from a fresh gateway started on its own clock, as `TimelinePrinter` does.
  Output of that run: `SeededInvariantsTest: no violation found in 200 seeded runs (31 of them lost packets to random
  loss)`. Every run is seeded (its schedule comes from its seed), so none is left out of the count (ground rule 24);
  the 31 are the runs with at least one `RANDOM_LOSS` packet. Random loss was kept although criterion 10's random-loss
  part is cut, because it costs one case of the injection switch. Teeth checked by hand: with the limit lowered to the
  effective `downdelay` alone the test failed (`seed 1: cell0 has had no carrier for over 50 ms at 3434`), and with a
  wrong first active link it failed at seed 1; the file was restored from a copy in the scratch folder and compared
  with `cmp`.
- `RunnerTest`: the 13 contrast runs above as a parameterized table (figures from the contrast column and notes section
  5), each asserting link changes, packets lost and that the edited run fails one of the scenario's own expectations.
  It sits in `RunnerTest`, which already had the temporary folder and file imports, to save counted lines.
- `FlakecheckTest`: the unstable gateway double, a `Function<Scenario, Gateway>` passed to `Main.flakecheck` whose
  every second `BondingGateway` polls every `miimon` + 1 ms, so the same seed gives a different event log; it gives
  `failback-trap FLAKY` with the determinism-bug reason and replay command, `READINESS NOT READY` and exit code 1. A
  delegating `Gateway` class that dropped the packet at t=0 was written first and replaced, because its four
  forwarding methods cost about 30 counted lines against this step's budget. It is a test double standing in for an
  unstable system under test, not a planted defect. Also the test-only `src/test/scenarios/wrong-expectation.txt`
  (labelled test-only on line 1; its `expect lost 6` is wrong on purpose, the run loses 5), which flakecheck reports
  as FAILING and not ready.
- `ScenarioParserTest`: a table of 6 valid one-line changes at the edges of the directives (`miimon` 0, an `updelay`
  stored as written, a half-duplex link with carrier down and no label, a `loss` of 0 at t=0, a warm-up at the
  duration, `expect active none at 0`), each checked against the parsed scenario. With the two existing valid tests
  that makes 8 valid cases; the malformed table already had 19 rows, so no malformed files were added to
  `src/test/scenarios/` (the table writes its files to a temporary folder).
- `FixturePathCaseTest`: the new test-only file's path is checked for letter case.
- `README.md`: the seeded wording with the figures from the run above, a line on the contrast runs and one on this
  comparison, and the new `counts` block.

Size: `.\demo.cmd counts` printed `Java lines (non-blank, non-comment, src/main plus src/test): 3589 in 69 files (cap
3700)`, 173 added against this step's budget of 140. The first green candidate counted 3634 (218 added) and was made
leaner before committing (the delegating double replaced, the contrast table moved into `RunnerTest`, the valid parser
rows cut from 10 to the 6 the minimum needs). That is 33 over the budget; with the review fixes' 100 still to come the
projection is 3689, under the 3700 cap, so the stop rule does not trigger, but the fixers have 11 lines of slack.

Runs: `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 205, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time
01:04 min. `RunnerTest` ran 16, `ScenarioParserTest` 28, `FlakecheckTest` 4, `SeededInvariantsTest` 1. The grep
checks of spec criteria 18 to 23 were run in Git Bash from a script in `C:\scratch\failover-te-check`, deleted
afterwards so no pattern is stored; each printed nothing.

## Review findings 2026-11-23

Plan step 8, the fixer. The four review passes of plan step 7 (code, security and determinism, honesty, adversarial)
gave 43 findings: 5 major, 38 minor, no blocker. Every major finding and every minor one that fit the size cap was
fixed; the rest are declined below with the reason. Items are numbered by lens: C code, S security, H honesty, A
adversarial. Where two lenses found the same thing, the second points at the first.

Size: `.\demo.cmd counts` printed 3589 before this step and 3667 after it (cap 3700), so no cut was needed.

### Code review

- C1 (major), `MiiMonitor`: a link in `GOING_DOWN` whose carrier came back while no link was active went back to
  `UP` and nothing else happened, so the bond could keep no active link for the rest of the run while a link was up
  with carrier, against rule R11. This was the open item M3 left for the manager. Fixed: in the `GOING_DOWN` branch
  a poll that sees carrier back while no link is active enables the link and makes it active, through the same
  `enable` path as entry 15. `ASSUMPTIONS.md` entry 3 now says so (the model change, closing the M3 item). Test: a
  `MiiMonitorTest` case named for R11 with the reviewer's input (both links lose carrier at 1050 with downdelay 200,
  cell0 gets it back at 1250): `1300 eth0 null` then `1300 null cell0`, cell0 active to the end. A fifth seeded
  invariant (C12). No shipped expectation, contrast run or README table moved: `ScenarioFactoryTest` met all 90,
  and the oracle comparison program printed `checks 143, disagreements 0`. Teeth checked by hand: with the old
  `GOING_DOWN` branch put back and `RUNS` raised to 1200, the R11 case failed (`expected: <cell0> but was: <null>`)
  and `SeededInvariantsTest` failed with `seed 1199: no active link for over 50 ms at 3815`. Both files were
  restored from copies in `C:\scratch\failover-fix` and compared with `cmp`.
- C2 (major), `TimelinePrinter`: the first choice at t=0 was rebuilt by starting a throwaway `BondingGateway`, so
  the report layer hard-coded the bonding model; `SeededInvariantsTest` did the same. Fixed: `RunResult` has a new
  `firstActive` component, which `Runner` already had, a change to the record in spec section 6 made for the same
  reason as S3. `TimelinePrinter` and `SeededInvariantsTest` use it, and both rebuilds are gone. The optional part
  was also done: the log now has `0 start active <link|none>` after any t=0 model notes, so the hash covers the
  first choice. `RunnerTest` checks the new first line.
- Golden hash change (criterion 5): the `start` line changes every event log, so `GoldenHashTest.FAILBACK_TRAP_SEED_42`
  changed from `d6db11d5fcfcdeca9ca783ee568d73951c1d8f2515dbba3a52ab23f778784db0` to
  `cafd24d02feab2e5ab4295ced466a4415c4d7f06ac962a610c263c9aa41668b4`. `.\demo.cmd replay failback-trap --seed 42`
  printed the new value twice, and `--seed 7` printed the same. The README headline block shows the new prefix.
- C3 (minor), `Main`: a scenario file that is not valid UTF-8 escaped as an `UncheckedIOException` with exit 1.
  Fixed in `ScenarioParser.readLines`: any read failure is `scenario <file> line 0: cannot read the file as UTF-8
  text`, so every command prints that and exits 2 through its existing handling. A `ScenarioParserTest` case writes
  byte 0xE9. `SCENARIO_FORMAT.md` has the row.
- C4 (minor), `TimedInjection`: the Javadoc said `fileOrder` makes same-millisecond injections run in file order.
  Fixed: the Javadoc of `TimedInjection` and `Runner.run` says the list is in file order, `Runner` schedules it in
  that order and the Simulation's insertion order keeps it; `fileOrder` stays because spec section 6 names it.
- C5 (minor), `LinkState`: `waitStartMs` is the time of every view change. Renamed `viewSinceMs`, with
  `setView(MonitorView view, long sinceMs)`; Javadoc kept.
- C6 (minor), duplicated constants: one seed constant, `Runner.DEFAULT_SEED` (42), replaces `Main.DEFAULT_SEED` and
  `Flakecheck.SEED`; `Flakecheck.DEFAULT_RUNS` (3) serves `flakecheck` and the demo; every scenarios path in `Main`
  uses `SampleOutput.SCENARIOS`.
- C7 (minor), duplicated helpers: `LinkState.find(name, links)` replaces the copies in `BondingGateway` and
  `ActiveBackupSelector`; `orNone` moved from `ExpectationResult` to `EventLog`, which writes the log lines.
- C8 (minor), streams in main code: `FlakeReport.ready()`, the identical count in `SampleOutput.demo`, the met
  count in `ScenarioTable.format` and the `forEach` in `Main.flakecheck` are plain loops. The met count is
  `RunResult.metCount()`, which `allMet()`, `Main.runFile` and the table share.
- C9 (minor), `MiiMonitorTest` and `BondingGatewayTest`: the asserts on monitor views and model note wording were
  dropped where the change list or the active link already shows the rule (R01 to R06, R14, R16, and the empty
  notes in R17). `RunnerTest` still pins one note's format, which reaches the hash.
- C10 (minor), `ScenarioParserTest`: the loss-of-0 row now expects
  `=0, fileOrder=1, injection=Loss[link=cell0, percent=0.0]`, so a misread percent or time fails it. The fuller
  rewrite to typed comparisons was declined for size; the row now covers every field of that injection.
- C11 (minor), `ReadmeFirstScreenTest`: the networking-term check now reads the README's own first line, not the
  test's constant.
- C12 (minor), `SeededInvariantsTest`: the one-active-link check cannot fail with a single active field. Kept as
  the spec words it, and a fifth invariant added: with `miimon` above 0, no stretch of more than `miimon` ms with
  no active link while some link has had carrier for more than `miimon` ms. It found the C1 defect at seed 1199
  (see C1); seeds 1 to 200 do not reach that state, so the R11 unit case is the regression test for C1.
- C13 (minor), `pom.xml` `<name>`: declined. Spec section 3 item 1 (R2-D34) allows only the artifactId to change,
  so the copied display name stays a known skeleton leftover until the orchestrator amends R2-D34 or records that
  it stays. Raised in the step report. Same as H8.
- C14 (minor), `EventLog.percent`: the branch for a non-whole percent could not run. Removed: the parser stores
  whole percents only, and the value is logged with `Math.round`.
- C15 (minor), `CrossJvmReplayTest`: a child that exits 0 and prints nothing now fails with "the second JVM printed
  nothing". See S7 for the rest of that class.

### Security and determinism review

- S1 (major), `DeterminismRulesTest`: the scan missed the per-JVM hash-order leaks (`Set.of`, `Map.of` and the
  hash collectors; the reviewer ran a scratch `Set.of` print in 6 JVMs and saw 3 orders) and other run-to-run
  sources. Fixed: `BANNED` gains `Set.of(`, `Set.copyOf(`, `Map.of(`, `Map.ofEntries(`, `Map.copyOf(`, the three
  hash collectors, `HashMap::new`, `HashSet::new`, the other hash map classes, `identityHashCode`, `parallel`,
  `Executors.`, `Async(`, `new Timer`, `ThreadLocalRandom`, `SecureRandom` and `UUID.`. A `new Random(` with an
  argument outside `bench/sim/Simulation.java` is refused as well (the spec allows one per run). The loop test
  checks every token, and two asserts check the `Simulation` rule. Main code uses none of them. Widening
  `CrossJvmReplayTest` to every scenario was declined: it needs a new command and more lines than are left.
- S2 (minor), wall clock, default zone and locale, environment: added `ZonedDateTime.now`, `OffsetDateTime.now`,
  `LocalTime.now`, `Year.now`, `Calendar.`, `GregorianCalendar`, `SimpleDateFormat`, `DateTimeFormatter.ofPattern`,
  `NumberFormat.`, `new Formatter(`, `new Scanner(`, `MessageFormat`, `Collator.`, `System.getProperty` and
  `System.getenv`; `out.format(` and `err.format(` are format calls that need `Locale.ROOT` first (one assert). The
  scan walks `tools/` as well as `src/main/java`, and checks it reached `tools/JavaCheck.java`.
- S3 (minor), no network: added `java.net.`, `HttpClient`, `Socket`, `URL(` and `URI.create`. The class comment
  names ground rule 29 and the no-network rule.
- S4 (minor), `ScenarioParser`: any character outside printable ASCII inside a line (after the line is trimmed) is
  refused with `only printable ASCII characters are allowed`, a message that does not repeat the text, so a file
  cannot send escape codes to the terminal and a tab cannot make a second link look like the first. A format
  change: `SCENARIO_FORMAT.md` has the rule and the error row; the malformed table has a row with a real tab. No
  shipped file changed.
- S5 (minor), unbounded sizes: `duration` is at most 100000 (20 times the longest shipped scenario, 5000), with
  `duration must be at most 100000`, which bounds packets, polls and log lines. The optional file-size limit was not
  added, because the duration limit already bounds the work. Format change in `SCENARIO_FORMAT.md` (the directive
  line, the rules and the error table); one malformed row. No shipped or oracle file changed.
- S6 (minor), non-UTF-8 file: same as C3.
- S7 (minor), `CrossJvmReplayTest`: the wait sits in `try`, and `finally` calls `destroyForcibly().waitFor(30
  seconds)` on the child however the wait ends (a no-op once it has exited), so it cannot outlive the test or hold
  the temporary folder. The child runs with `-Xmx64m`. Criterion 4 is unchanged: 180 seconds, then a plain message.
- S8 (minor), `.github/workflows/ci.yml` uses movable major-version tags: declined, because the spec keeps that file
  byte for byte as in skeleton-green. Accepted as inherited; pin each action to a full commit SHA before the
  workflow is first run.

### Honesty review

- H1 (minor), seeded runs and random loss: `SeededInvariantsTest` now counts both figures and prints
  `no violation found in 200 seeded runs (71 of them set a loss rate above 0 on a link, and 31 lost packets to
  random loss)`, the line in the README.
- H2 (minor): the README says each change of the active link starts from the link that was active, which is what
  the test checks, and names the new invariant.
- H3 (minor): a Limits line says every shipped scenario has `randomness no` and logs the same for any seed (checked:
  `--seed 7` and `--seed 42` printed the same hash), and the seed matters only to a `randomness yes` scenario and to
  the seeded schedules.
- H4 (minor): the Surefire citation now says the build succeeds by default and that `failOnFlakeCount` can fail it,
  as the saved page states.
- H5 (minor): the README says the comparison program and the oracle's `work/` helper were scratch tools not in the
  repo, and that notes section 3.17 and the total of 95 include the scenario later cut. `oracle/NOTES.md` is
  unchanged.
- H6 (minor), figures in README prose: `SeededInvariantsTest` fails if the README does not hold the line it prints,
  so that figure cannot go stale. The `READINESS READY` sentence was left as it is: `FlakecheckTest` asserts that
  the shipped scenarios end with `READINESS READY`, so the build fails before that sentence could go stale.
- H7 (minor), timings placeholder: declined here. `evidence/timings.txt` is written by the DevOps step (plan step
  9), and the demo median and baseline median go into "How to run" from that file only.
- H8 (minor), `pom.xml` `<name>`: same as C13, declined pending the orchestrator.
- H9 (minor), commit authorship: declined. No agent rewrites history. Raised for Alex: every commit names
  Alex as author and committer with the agent as a co-author trailer; he decides before any push whether that
  stands with the role line or whether later agent commits use their own author identity.
- H10 (minor), the `@Disabled` text points at the cheat sheet: declined, because spec section 11 sets that text
  word for word. Raised in the step report for the orchestrator (for example, point it at `ASSUMPTIONS.md` entry
  18 and `RULES.csv` R18 and log the change against spec section 11).
- H11 (minor): the README says the contrast runs give the link changes and packets lost that the contrast column
  or notes section 5 gives, and that R07 shares R08's run.
- H12 (minor): the disagreement log opens with "No disagreement found so far."

### Adversarial review

- A1 (major), the bond stays with no active link: same defect as C1, fixed there. The R11 unit case uses the code
  reviewer's input; this reviewer's input reaches the same branch.
- A2 (major), the seed never reached the random draws in any test, so a seed salted per JVM start in `Runner`
  passed every test. Fixed: the oracle's `tunnel-random-loss.txt` from commit `914ca1d` is back as a test-only file,
  `src/test/scenarios/tunnel-random-loss.txt`, with a test-only comment on line 1 and the oracle's lines unchanged
  (checked with `diff`). `ReplayDeterminismTest` runs it twice with seed 42 next to the shipped scenarios and
  checks that seeds 1 and 2 give different hashes. `GoldenHashTest` pins its seed-42 hash,
  `2e9fdd89d0da4c4df2e13432341a467d7e72de748e52bf7b286a29615ed7e331`, which a scratch program
  (`C:\scratch\failover-fix\TunnelHash.java`, run with `java -cp target/classes`) printed in two separate JVMs.
  `ThreadLocalRandom`, `SecureRandom`, `UUID.` and `identityHashCode` are banned (S1). `SeededInvariantsTest` ties
  its printed counts to the README (H6). The planted change was not rerun; the new tests fail on any run-to-run
  change of the random draws, because the tunnel run loses packets at random from 1000 ms.
- A3 (minor), R14 used a waiting link that had lost carrier again: fixed in `ActiveBackupSelector.onNoActiveLink`,
  which now passes over a `GOING_UP` link without carrier, because the same poll would cancel its wait (entry 4).
  `ASSUMPTIONS.md` entry 16 says so. Test: a `MiiMonitorTest` case with the reviewer's input gives one change,
  `300 eth0 null` (traced by hand, not checked by reverting). `primaryOrFirstUp` was not changed: an `UP` link that
  has just lost carrier stays enabled and may stay active under entry 3, so reading its view is consistent there.
  The two-phase poll the reviewer offers as the alternative was declined (see A4).
- A4 (minor), `expect changes` counts a zero-length `none` between two changes in one millisecond: declined.
  Changes reach the harness through `GatewayListener.activeChanged`, which is part of the gateway boundary in spec
  section 6, and entry 12 (spec section 5.2 item 12) counts every change. Merging same-millisecond changes, or a
  two-phase poll, would change model choices 12 and 13 that the oracle step worked from, and new expectations for
  such a case need a separate oracle step (spec section 8). No shipped run has two changes in one millisecond. The
  README Limits list now names this.
- A5 (minor), expectations are judged from the gateway's own reports, not from `activeLink()`: declined. The only
  `Gateway` in the repo reports changes and answers `activeLink()` from the same selector field, so they cannot
  differ; a consistency check in `RecordingGateway` with its own test belongs with a second `Gateway`, the unbuilt
  next step, and would cost about 25 of the 33 counted lines left.
- A6 (minor), the next step was overstated: the README says the files pin the model's poll times (entry 1) and
  would need time windows or a tolerance before a real bond could run them.
- A7 (minor), a loss run went on across a change of the active link: fixed in `TrafficProbe`, which reads
  `activeLink()` before each packet and starts a new run when the link differs from the last packet's. Test: a
  `TrafficProbeTest` case where both modems lose carrier and the `CARRIER_DOWN` run splits at the 300 change. The
  event log holds single packets, not runs, so no hash moved; the README blocks are unchanged by it.
- A8 (minor), R12 says "under any policy" but the model uses the primary at t=0 only with carrier: fixed in the
  docs. `ASSUMPTIONS.md` entry 8 says a primary declared with carrier down is enabled like any other link when it
  returns, and the README Limits list says so. `RULES.csv` keeps its statement, which restates the HOWTO's case.

### Runs after the fixes

- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 212, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time
  01:02 min on the last run, after the docs were written (01:18 min on the run before). `MiiMonitorTest` ran 11,
  `ScenarioParserTest` 30, `TrafficProbeTest` 6, `GoldenHashTest` 2, `ReplayDeterminismTest` 2,
  `ScenarioFactoryTest` 90.
- `.\demo.cmd`: exit 0, first line the header with the model sentence, last line `READINESS READY`.
  `.\demo.cmd flakecheck`: `READINESS READY`, exit 0.
- `.\demo.cmd counts`: `Java lines (non-blank, non-comment, src/main plus src/test): 3667 in 69 files (cap 3700)`.
- The spec's grep checks for criteria 18 to 23 were run in Git Bash from a script in `C:\scratch\failover-fix`,
  deleted afterwards so no pattern is stored. Each printed nothing, and `grep -c "<dependency>" pom.xml` printed 1.

## DevOps clean-clone pass (2026-11-23)

Plan step 9, run by a separate agent. The command outputs and figures are in `evidence/timings.txt`, written with
an editor as UTF-8; this entry records the calls made.

- Fresh `git clone` of commit `867b625` into `C:\scratch\failover-bench-clone`. In Git Bash `bash ./mvnw -B verify`
  and `bash ./demo.sh` exited 0. The cold-cache build and five `.\mvnw.cmd -B verify` runs in a row were green,
  each with `Tests run: 212, Failures: 0, Errors: 0, Skipped: 1`. `git ls-files -s` showed 100755 for `mvnw` and
  `demo.sh`, and `git ls-files --eol` showed `i/lf w/lf` for them, `scenarios` and `rules`, and `w/crlf` for the
  two `.cmd` files.
- Nothing broke on the clean clone, so no code, test, script or build file changed in this step.
- Cold-cache folder: plan step 9 names it `C:\scratch\<slug>-cold-repo`, so `C:\scratch\failover-bench-cold-repo`
  was used; spec criterion 17 writes `C:\scratch\failover-cold-repo`. Only the folder name differs. "Cold" covers
  the local repository of plugins and dependencies (193 downloads from Maven Central). The Maven distribution
  stays in the wrapper's own cache under `~/.m2/wrapper`, which `maven.repo.local` does not move, so it was not
  downloaded again.
- The five runs were in the clone with `target/` kept between runs, so compiling was incremental; Surefire ran
  every test each time.
- Demo timing protocol (R2-D28): baseline median 5.131 s, demo median 34.088 s, ratio 6.64. PASS by the ratio
  rule, because the demo median is over 30 seconds and at most 10 times the baseline.
- Workflow file: byte for byte as at skeleton-green and as spec section 3 describes it. Described as not run, and
  the rehearsal as not covering the Ubuntu leg.
- Left for the docs step (plan step 10): the README comment above "## Scenarios" still waits for the demo median
  beside the baseline median, taken from `evidence/timings.txt` (R2-D28). Step 9 writes the evidence file only.
- The scratch folders made for this step (the clone, the cold-cache folder, the `Hello.java` folder and a log
  folder) were deleted at the end of it.

## Docs step, README part (2026-11-23)

Plan step 10, the README part, written from the finished code at commit `9855543` and spec section 12. The cheat
sheet is not in this repo (R2-D7); spec section 17 item 8 makes it a separate step by a fresh agent, which the
orchestrator runs.

- "How to run" now shows the measured times in place of the HTML comment that M8 and the DevOps step left: the demo
  median beside the `java Hello.java` baseline median (R2-D28), and the warm-cache and empty-repository times of
  `.\mvnw.cmd -B verify`. Every time is copied from `evidence/timings.txt`, which the DevOps step wrote from its own
  runs in a clone of this repo. None comes from the plan or the spec.
- New check in `ReadmeBlocksTest`: every time written as digits, a point, digits and " s" in the README must appear
  in `evidence/timings.txt`, and there must be at least two. Checked by hand: with the demo median changed in its
  last digit, `.\mvnw.cmd -B -Dtest=ReadmeBlocksTest test` failed with the changed figure in its message. The README
  was restored from a copy in `C:\scratch\failover-docs` and its hash compared equal.
- The rest of the README was read against the finished code and left as it is: the order follows spec section 12;
  `flakecheck` runs each scenario `Flakecheck.DEFAULT_RUNS` (3) times with `Runner.DEFAULT_SEED` (42); no shipped
  scenario sets `probe every`, so every one probes every 10 ms (`SCENARIO_FORMAT.md` default); the `sample
  headline`, `sample table` and `SeededInvariantsTest` figures are held by their drift tests.
- Role line kept word for word as R2-D38 gives it, with the HTML comment above it marking it a draft for Alex to
  confirm before any push.
- Size: 13 counted lines added. `.\demo.cmd counts` printed `3680 in 69 files (cap 3700)`, pasted into the README
  counts block. 20 counted lines are left under the cap.

Runs:

- `.\mvnw.cmd -B verify`: BUILD SUCCESS, `Tests run: 213, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time
  01:08 min, before the last wording edit to the times paragraph. After it, the final run: BUILD SUCCESS,
  `Tests run: 213, Failures: 0, Errors: 0, Skipped: 1`, Maven's total time 53.864 s.
- The spec's grep checks for criteria 18 to 23 were run in Git Bash from a script in `C:\scratch\failover-docs`,
  deleted afterwards so no pattern is stored. Each printed nothing, and `grep -c "<dependency>" pom.xml` printed 1.
  A search of `README.md` for bytes outside ASCII printed nothing.

### Orchestrator decision 2026-11-24: the pom's display name

- The pom's `<name>` element now reads `Failover Bench` instead of the display name copied from the skeleton repo. Until
  now every Maven build printed the other project's name in its "Building ..." line.
- Why the edit list did not cover it: spec section 3 keeps the toolchain byte for byte (the wrapper, its
  properties, and every plugin and dependency version) so that the proven build is not disturbed. The display
  name is not part of the toolchain. No version, plugin or dependency changed; the diff is one line.
- Decided by the session that ran the round 2 build, after the acceptance step, closing the open item that the
  skeleton, review and acceptance steps left for this decision.

## Publish-readiness pass (2026-11-26)

- Run by an AI agent that wrote no module of this repo. The pass builds nothing new: it takes out of the repo what
  points at the build's private notes, hardens the workflow file and settles the findings left open for it, with no
  behaviour change. Nothing was pushed, no remote was added, no tag was moved and no history was rewritten.
- Decision ids such as R2-D7, R2-D28, R2-D34 and R2-D38, and plan step numbers such as "plan step 9" or "plan
  section (d) step 11", refer to the build log and the plan kept outside this repo. The build spec, cited by
  section number throughout this file, is kept outside this repo too.
- Before any edit, at `360ddb2`: `.\mvnw.cmd -B "-DargLine=-Xmx512m" verify` with `MAVEN_OPTS` `-Xmx512m` gave BUILD
  SUCCESS, `Tests run: 213, Failures: 0, Errors: 0, Skipped: 1`; `.\demo.cmd counts` gave 3680 counted lines in 69
  files (cap 3700); `.\demo.cmd` exited 0, and its output was saved outside the repo for the comparison at the end.

### P1. The build plan is kept outside the repo (2026-11-26)

- `docs/BUILD_PLAN.md`, the module plan of S3, was copied to a private store outside this repo from the committed
  blob (`git show HEAD:docs/BUILD_PLAN.md` at `360ddb2`), with a header added above the copied text. `cmp` of the
  copied part against the blob found no difference. The file was then removed with `git rm`, and `docs/`, which
  held nothing else, went with it. It stays in the git history; whether that history is rewritten before any push
  is for Alex to decide.
- Every reference to it was changed: 10 in this file and 2 in Java comments. S3 and the budget note after the cut
  order record the plan as a file in the repo, so they now say "the build plan (in the repo then, kept outside it
  since the publish-readiness pass)". M1 to M8 now say "Built to M1 (to M8) of the build plan (kept outside this
  repo)". The README and the evidence files never named the file.
- The two comments are the class Javadoc of `EventLog` (lines 14 and 15) and of `RunnerTest` (line 20), which cited
  the plan's M5 for the event log format. The `EventLog` comment describes that format itself, so its first
  sentence now ends without the citation and the list goes on with "The lines are". The `RunnerTest` comment now
  points at the `EventLog` Javadoc. Why a Java file changed in a pass with no behaviour change: a comment that
  names a file the repo does not hold sends the reader nowhere. Both are comment-only edits. Each comment keeps its
  number of lines and every line stays under 120 characters, and comment lines are not counted, so `.\demo.cmd
  counts` prints the same figures and every other line of both files stays where it was.

### P2. Wording that pointed at the private notes (2026-11-26)

- The publish wording check (the patterns typed on the command line only, never written into the repo) was run
  over every tracked file. Apart from the build plan (P1), it found four places, each changed here:
  1. `evidence/acceptance.txt` line 3 and `evidence/timings.txt` line 3 named the private plan file of the build.
     They now read "plan section (d) step 11" and "plan section (d) step 9", like the other plan step references
     in this file.
  2. `evidence/acceptance.txt` criterion 25 named the private notes store that holds the cheat sheet, twice. It now
     says the cheat sheet exists outside this repo, at the path spec section 13 names, with the frontmatter of its
     store, an H1 and a Last updated line. The recorded result, PASS, is unchanged.
  3. H9 under "Honesty review" addressed its note to a report of the build run. It now reads "Raised for Alex".
- Every other match is an ordinary word and is left as it is: "applied" and "apply" in their usual sense ("Cut order
  applied at the checkpoint", "the policy is not applied"), "plan" for the build plan, and the "test plan" of
  `oracle/NOTES.md`, which is the oracle's own record and is not edited.
- Left as recorded: H10 and the docs step entry name the cheat sheet, and acceptance criterion 22 records the
  `git ls-files` command that checked no cheat sheet file is in the repo. Each says the cheat sheet is not in the
  repo, which is still true. The disabled test's text is P3.
- Kept, with Alex to decide: the role line of the README and the HTML comment above it that marks it a draft.

### P3. The drill test message names no missing file; H10 settled (2026-11-26)

- The `@Disabled` text of `RuntimeReselectChangeTest`, the one skipped test, pointed readers at a cheat sheet that
  is not in the repo. Only the string literal changed, to "A practice exercise left unimplemented on purpose.",
  split over the same two lines as before ("A practice exercise left " on line 18, `+ "unimplemented on purpose."`
  on line 19), so no counted line was added or removed. No other change: the Javadoc above it still names R18 and
  ASSUMPTIONS 18, and the test body is as it was.
- This settles H10 under "Honesty review", declined then because spec section 11 set the old text word for word.
  The new text leaves spec section 11 on purpose, for the reason H10 gave. M5 above, which describes the old text,
  is a record of that step and is left as it is.
- `.\demo.cmd counts` after the edit printed the same bytes as before the pass (`fc /b`): 3680 counted lines in 69
  files, longest line 120 characters, largest class 177 lines, so the README counts block and its drift test still
  hold. Free memory was read before the run.
- `evidence/acceptance.txt` criterion 1 calls the skipped test "the @Disabled slot for the hand-written R18 rule",
  which is still true, and is left as recorded.

### P4. The workflow file pinned and hardened; S8 settled (2026-11-26)

- `.github/workflows/ci.yml`, as S8 under "Security and determinism review" asked before the first run:
  1. Each `uses:` is pinned to the full 40-character commit id of the newest full release tag in the major version
     the file named, with that tag in a comment:
     `actions/checkout@d23441a48e516b6c34aea4fa41551a30e30af803 # v6.1.0`,
     `actions/setup-java@b6effb05e454b25005698d916606bdc6ffcbf961 # v5.7.0` and
     `actions/upload-artifact@b7c566a772e6b6bfb58ed0dc250532a479d7789f # v6.0.0`.
  2. The checkout step has `persist-credentials: false`, so its token is not left in the clone's git config.
  3. The `build` job has `timeout-minutes: 30`. The default is 360 minutes, and `CrossJvmReplayTest` waits up to
     180 seconds for its second JVM, so a hang would otherwise hold a runner for hours.
  4. The top-level `permissions:` block with `contents: read` was already there and is unchanged; no job needs
     more, upload-artifact included. The runner labels, the Temurin 25 setup and every `run` line are unchanged,
     and so is the upload's `report/` line, which the skeleton file brought and this repo never fills.
- How the ids were found: `git ls-remote https://github.com/actions/<name> "refs/tags/v*"` for each action, run on
  2026-11-26. None of the three chosen tags has a peeled `^{}` line in that listing, so each is a lightweight tag
  and its id is the commit id. The moving major tags peel to the same commits: `v6` of checkout, `v5` of
  setup-java and `v6` of upload-artifact each list the same id as the pinned full tag.
- Newer major versions exist and were not taken, because a new major is a change to try on a first run, not a pin:
  checkout `v7.0.1`, setup-java `v6.3.0` and upload-artifact `v7.0.2` were the newest tags listed that day.
- The file is no longer byte for byte the skeleton-green file that S1 and spec section 3 describe.
  `evidence/timings.txt` section 7 records it as it was on 2026-11-23, with movable major tags, and is left as
  recorded.
- The workflow has still never run. README Limits says so, and that line changes only after a first green run.

### P5. The open items, restated with their state on 2026-11-26

Earlier entries leave items for the orchestrator, the manager or a later step. Their state after this pass:

1. S8, the workflow's movable major tags: done in P4.
2. H10, the `@Disabled` text that pointed at the cheat sheet, raised for the orchestrator: done in P3.
3. C13 and H8, the pom's display name, declined pending the orchestrator, and the same item at the end of S1:
   settled by "Orchestrator decision 2026-11-24: the pom's display name" above. The pom's `<name>` is
   `Failover Bench`.
4. H7 and the item the DevOps step left for the docs step, the README times: done in the docs step. Every time in
   the README comes from `evidence/timings.txt`, and `ReadmeBlocksTest` checks each one against that file.
5. The cheat sheet, which the docs step left to a separate step: done, as acceptance criterion 25 records. It is
   kept outside this repo.
6. H9, the author field of every commit: unchanged. History is not rewritten, and no email address is written
   into the repo.
7. Declined, with the reasons given where they stand, and unchanged: A4 and A5 under "Adversarial review", the
   fuller rewrite in C10, and widening `CrossJvmReplayTest` to every scenario (S1 under "Security and determinism
   review"). Each needs counted Java lines, and 20 are left under the cap of 3700.

For Alex to decide, none of them done here: the README role line and its draft marker; whether the git history is
rewritten or squashed before any push, since it still holds the build plan and the wording P2 and P3 changed, and
since commit ids in this file and the evidence would then break; a first run of the workflow, on a private copy
first, before the README Limits line about it changes; and whether to time the demo again on a less loaded
machine (the acceptance step's single rerun took 8.3 s, against the 34.088 s median the README quotes). A new
figure needs a new section in `evidence/timings.txt` first, because `ReadmeBlocksTest` requires every time in the
README to appear in that file.

### P6. Checks after the pass (2026-11-26)

- Run in the repo after P1 to P4 were committed, one run at a time, `MAVEN_OPTS` `-Xmx512m`:
  1. `.\mvnw.cmd -B "-DargLine=-Xmx512m" clean verify`: BUILD SUCCESS, `Tests run: 213, Failures: 0, Errors: 0,
     Skipped: 1`, the same as before the pass. The skipped test is `RuntimeReselectChangeTest`, and the Surefire
     report gives the P3 text as its reason. `StructureTest`, `ReadmeBlocksTest`, `ReadmeFirstScreenTest`,
     `AsciiSourceTest`, `FixturePathCaseTest`, `CrossJvmReplayTest` and `ScenarioFactoryTest` (90 tests) passed.
  2. `.\demo.cmd`: exit 0. Its output equals the output saved before the pass, byte for byte (`fc /b`).
  3. `.\demo.cmd counts`: the same bytes as before the pass (`fc /b`), 3680 counted lines in 69 files (cap 3700).
  4. `.\demo.cmd replay failback-trap --seed 42`: exit 0 and
     `sha256 cafd24d02feab2e5ab4295ced466a4415c4d7f06ac962a610c263c9aa41668b4`, the hash `GoldenHashTest` pins.
- The publish wording check, a company-name check and a check for both dashes, with the patterns typed on the
  command line only, over every tracked file: no match apart from the ordinary words P2 lists and the record of the
  removed file in P1. Every file this pass touched holds ASCII only, and no line it added uses a word the spec
  bans. Each new commit message was read back with `git log --format=%B` and checked the same way.
- `git remote -v` prints nothing. The repo has no tag, and none was added.
- Free memory was read before every Maven, demo and java run of this pass, against a floor of 1,536 MB: 2941, 2949
  and 2938 MB before the three runs before any edit, 2794 MB before the P3 counts run, then 2855, 2864, 2755 and
  2768 MB before the four runs above, so no run waited. Every reading is in `C:\scratch\round4-memory.log`, outside
  the repo. The final `.\mvnw.cmd -B verify` ran after this entry was written.

### Published (2026-11-30)

- Alex decided on 2026-11-30 to publish the repo now and to learn it later. The README role line is confirmed as
  written and its draft lead-in is removed. History, tags, branches and the author email are left as they are;
  only `main` is pushed, to github.com/aleks-drozy, as a private copy first.
- The workflow's first run on GitHub Actions passed on both legs, Ubuntu and Windows, and the repo was then made
  public. The README line that said the workflow had not run now says so.
