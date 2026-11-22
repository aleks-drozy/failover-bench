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
