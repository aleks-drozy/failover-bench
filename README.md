# Failover Bench

Pulls the network cable in software: a simulated three-link gateway shows how fast traffic moves to another link, and any run replays exactly.

<!-- sample:headline:start -->
```text
failback-trap: At the depot the wired uplink loses its cable, then gets it back with carrier but passes no traffic for 500 ms, and an up delay of 200 ms puts it back in use too soon.
  T(MS)       WHAT HAPPENED                                                ACTIVE
  1050        wired uplink loses its cable                                 eth0
  1050-1090   5 packets lost: active link has no carrier, still in use     eth0
  1100        traffic moves to cellular modem 1                            cell0
  2030        wired uplink has its cable back, passes nothing until 2530   cell0
  2300        traffic moves back to wired uplink                           eth0
  2300-2520   23 packets lost: active link has carrier but passes nothing  eth0
  lost to the trap: 23 with up delay 200 ms, 0 with up delay 600 ms   (whole run: 28 and 5)
replay: demo replay failback-trap --seed 42   (log sha256 cafd24d02feab2e5)   (.\demo.cmd on Windows, ./demo.sh elsewhere)
```
<!-- sample:headline:end -->

A model of the documented Linux bonding active-backup rules, not tested against a Linux kernel or real hardware.

What this shows:

- Test tooling: a simulator and a scenario harness.
- Reliability testing of link failover.
- Failures that replay exactly from a seed.
- Scenario files that run as JUnit tests.
- Test results in the JUnit XML format that Surefire writes.
- Java and JUnit 5.

<!-- Role line: a draft for Alex to confirm before any push. -->
Commissioned by Alex. Researched, chosen, designed, written and tested by AI agents.

## How to run

From the repo root on Windows. Elsewhere use `./demo.sh` and `./mvnw` with the same arguments.

```text
.\demo.cmd
.\demo.cmd replay failback-trap --seed 42
.\demo.cmd flakecheck
.\mvnw.cmd -B verify
```

- `.\demo.cmd` prints a header line, the headline above, the scenario table and a flakecheck summary.
- `replay` prints the event log of one run, then its SHA-256. Run it twice and the hash is the same.
- `flakecheck` runs every scenario three times with seed 42, then prints the readiness line.
- `.\mvnw.cmd -B verify` compiles the code and runs the tests. Surefire writes the results as JUnit XML to `target/surefire-reports`.

Also: `.\demo.cmd run <name> [--seed N]` prints one run's event log and whether each expectation was met, and `.\demo.cmd counts` and `.\demo.cmd sample headline|table` print the blocks in this README.

Demo needs JDK 22 or newer. The build compiles at release level 21. The demo runs on the JDK source launcher, with no Maven and no network. The build uses the Maven Wrapper 3.3.4 running Maven 3.9.16, which downloads from Maven Central on its first run.

Measured times, from [evidence/timings.txt](evidence/timings.txt): a fresh clone on 2026-11-23, Windows 11 with JDK 26.0.1, timed with `Measure-Command` in PowerShell.

- `.\demo.cmd`: median 34.088 s over three runs. For scale, a one-line `java Hello.java` on the same machine, timed three times just before, had a median of 5.131 s.
- `.\mvnw.cmd -B verify`: from 74.4 s to 88.4 s over five runs in a row with a warm Maven cache and `target/` kept, and 82.9 s with an empty local repository, so every plugin and dependency came from Maven Central.

## Scenarios

Each file in `scenarios/` is one run: a story, two or three links, what happens to them and when, and what the run must show. This is `.\demo.cmd sample table`, every shipped scenario run with seed 42:

<!-- sample:table:start -->
```text
SCENARIO                RULES        CHANGES  LOST MET
all-down-first-up       R11 R13            3    95 7 of 7
bouncing-link           R16                2     5 6 of 6
clean-failover          R01                1     5 5 of 5
depot-boot              R12                1     5 5 of 5
downdelay-rounding      R04                1    25 5 of 5
downdelay-wait          R03                1    25 6 of 6
failback-always         R05 R07 R08        4     5 9 of 9
failback-better-equal   R09                1     5 5 of 5
failback-better-faster  R09                2     5 5 of 5
failback-failure        R10                2    10 6 of 6
failback-trap-fixed     R15                2     5 5 of 5
failback-trap           R15                2    28 6 of 6
monitoring-off          R02                0   195 5 of 5
silent-link             R17                0   200 5 of 5
updelay-rounding        R06                2     5 5 of 5
waiting-links-reuse     R14                1     5 5 of 5
```
<!-- sample:table:end -->

RULES are the rows of [rules/RULES.csv](rules/RULES.csv) that name the scenario. CHANGES counts changes of the active link, LOST the probe packets lost (one is sent every 10 ms) and MET the expectations met. On the run made for this README, `.\demo.cmd flakecheck` ended with `READINESS READY`.

## Numbers

From `.\demo.cmd counts`. Java lines leave out blank lines and comment lines, and the cap is this project's size limit.

<!-- counts:start -->
```text
Java lines (non-blank, non-comment, src/main plus src/test): 3680 in 69 files (cap 3700)
Longest line: 120 characters at src/main/java/bench/report/TimelinePrinter.java:47 (limit 120)
Largest class: 177 lines in src/test/java/bench/scenario/ScenarioParserTest.java (limit 200)
Scenario files (pending/ not counted): 16 with 90 expectations
```
<!-- counts:end -->

## How it works

**The virtual clock.** `Simulation` keeps one queue of events, ordered by time, then by phase (scenario injections, then the link monitor's poll, then the probe packet), then by the order they were added. There are no threads and no sleeps, main code reads no wall clock (`DeterminismRulesTest` checks this), and the only source of randomness is one `java.util.Random` made from the run's seed.

**The Gateway boundary.** The harness drives the system under test only through the `Gateway` interface: start it, inject a change, ask which link is active, send one probe packet. `BondingGateway` is its one implementation. A scenario's expectations can only refer to what this interface shows: the active link and what happened to each packet.

**The rules and the model choices.** [rules/RULES.csv](rules/RULES.csv) restates the active-backup rules of the Linux bonding HOWTO in this repo's own words, R01 to R18, each with the option or section it comes from. Where the HOWTO leaves something open, such as when the monitor polls or what runs first within one millisecond, the model makes a choice, and [ASSUMPTIONS.md](ASSUMPTIONS.md) lists each one as a model choice not stated in the HOWTO.

**Scenario files as tests.** [SCENARIO_FORMAT.md](SCENARIO_FORMAT.md) describes the plain text format. `ScenarioFactoryTest` turns every `expect` line of every shipped scenario into its own named JUnit test, so a new scenario file adds tests with no Java change.

**Replay and flakecheck.** Each run keeps an event log: the first choice of active link, every injection, every change in what the monitor sees, every change of the active link, every lost packet, then a summary line. Its SHA-256 is taken over those lines in memory, not over a file, so the line endings of a checkout do not change it. `ReplayDeterminismTest` runs every scenario twice in one JVM, `CrossJvmReplayTest` runs `replay` in a second JVM, and `GoldenHashTest` pins the `failback-trap` hash for seed 42. `ReplayDeterminismTest` and `GoldenHashTest` also run a test-only copy of the cut random-loss scenario in `src/test/scenarios/`, the one run whose log depends on the seed: twice with seed 42, against a pinned hash, and with two other seeds whose logs must differ. `flakecheck` runs every scenario three times with the same seed: a different event log makes a scenario FLAKY (a determinism bug), and an expectation not met makes it FAILING. It guards the harness's own determinism. It does not detect real-world flakiness. The approach follows FoundationDB's simulation testing, where a deterministic run in one thread can be repeated exactly. A failing run is replayed, not rerun until it passes.

## How the tests were checked

- Each rule has a contrast. [rules/RULES.csv](rules/RULES.csv) names the scenarios for each rule and says what one of them would show if the rule were ignored, usually by pointing at a paired scenario, such as `failback-trap` (up delay 200 ms) against `failback-trap-fixed` (600 ms). `CoverageTest` fails if a rule names no scenario or has no contrast, or if a shipped scenario is named by no rule.
- Contrasts are also run. Where one edited line of a scenario can stand in for its rule being ignored (every modelled rule except R11, R13 and R14), `RunnerTest` runs the edited file and checks that it gives the link changes and packets lost that the contrast column or section 5 of [oracle/NOTES.md](oracle/NOTES.md) gives (R07 shares R08's run), and that it fails at least one of the scenario's own expectations.
- Seeded invariants. `SeededInvariantsTest` draws schedules of random carrier, silence and loss changes on three links, with options from small fixed sets, each from its own seed. After each run it checks that every change of the active link starts from the link that was active, that packets sent equal delivered plus lost, and that event times do not go back. With monitoring on, it also checks that the active link has no carrier for at most the down delay plus one poll interval, and that there is no active link for at most one poll interval while some link has had carrier for longer than that. It is not property-based testing: there is no shrinking. The test fails if this README does not hold the line it printed, which on the run made for this README was: no violation found in 200 seeded runs (71 of them set a loss rate above 0 on a link, and 31 lost packets to random loss).
- A later test step compared the link changes, loss runs, packet totals and monitor views in the oracle's working with the code's runs, and logged the result in [DECISIONS.md](DECISIONS.md). The comparison program and the oracle's `work/` helper were scratch tools and are not in this repo. Section 3.17 of the oracle's notes, and its total of 95 expectations, include the random-loss scenario that was later cut for size.
- The expected outcomes in `scenarios/` were written by a separate agent from the HOWTO and the model choices, in a folder without the code. Its working for each expectation is in [oracle/NOTES.md](oracle/NOTES.md).
- When the model and an expected outcome disagree, the expectation is not edited to make a test pass. The disagreement and how it was settled go in the disagreement log in [DECISIONS.md](DECISIONS.md).
- Each of the rules R01 to R17 also has a unit test on hand-built link states, named after the HOWTO option or section it restates.

## Limits

- A model of the documented rules, not a kernel: nothing here has run against Linux, a switch or a modem.
- Active-backup mode and the MII monitor only. No ARP monitor, and no 802.3ad (LACP) or any other bonding mode.
- Virtual time leaves out interrupts, driver and NIC timing.
- Built and run on JDK 26 only, on Windows 11.
- The GitHub Actions workflow in `.github/workflows/ci.yml` has not been run.
- Cut for size: the sweep over many seeds and the scenario with random loss. `flakecheck` makes same-seed runs only, and no shipped scenario uses random loss, although the format and the model support it. A copy of that scenario is kept under `src/test/scenarios/` for the replay tests only.
- Every shipped scenario has `randomness no`, so it logs the same for any seed: `replay` with `--seed 7` prints the same hash as with `--seed 42`. The seed matters only to a scenario with `randomness yes` and to the schedules of `SeededInvariantsTest`.
- Within one poll the model examines the links one at a time (model choice 13 in [ASSUMPTIONS.md](ASSUMPTIONS.md)). So when two links change at once, a link the poll has not reached yet can still be put in use, and the active link can change twice in one millisecond, which counts as two changes.
- A primary that has no carrier when the links are first added is not put in use at t=0; when it comes back, its policy applies as usual (model choice 8).
- R18, a change of `primary_reselect` while running, is left as a hand-written extension: the model stores the new policy without choosing again, and its test is disabled.

## Next step

Run the same scenario files against a Linux bond in network namespaces under netem, as a second `Gateway` implementation. Not built. The files would not run unchanged: their `expect active` times and exact lost counts pin the model's poll times, which start at t=0 (model choice 1), so they would first need time windows or a tolerance.

## Licence and sources

MIT, see [LICENSE](LICENSE).

- Linux Ethernet Bonding Driver HOWTO, https://www.kernel.org/doc/html/latest/networking/bonding.html, as read on 2026-11-22. Cited by its option entries `miimon`, `downdelay`, `updelay`, `primary` and `primary_reselect`, and by sections 7.3 (MII Monitor Operation) and 13.1 (Link Establishment and Failover Delays). Its text is GPL-2.0 and is not copied here: the rules are restated in this repo's own words.
- FoundationDB, Simulation and Testing, https://apple.github.io/foundationdb/testing.html: a deterministic simulation in one thread lets a simulated run be repeated exactly.
- Maven Surefire, Rerun failing tests, https://maven.apache.org/surefire/maven-surefire-plugin/examples/rerun-failing-tests.html: the words flaky and failing. A test that fails and then passes on a rerun is counted as flaky, and by default the build still succeeds (its `failOnFlakeCount` setting can fail it).
