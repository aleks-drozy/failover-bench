# Scenario format

Last updated: 2026-11-23

A scenario file describes one run of the gateway: its links, the options of the bonding model, what happens to
the links and when, and what the run is expected to show. The behaviour behind each directive is in
`ASSUMPTIONS.md`, and the rules it exercises are in `rules/RULES.csv`.

Where the files live:

- `scenarios/<name>.txt`: the shipped scenarios. Each one runs as JUnit tests, one test per expectation.
- `scenarios/pending/<name>.txt`: the scenario for the hand-written extension (rule R18). It is the only place
  where `set primary_reselect` is allowed.
- `src/test/scenarios/<name>.txt`: test-only files (malformed inputs, and one scenario whose expectation is
  wrong on purpose). Line 1 of each is a comment that says it is test-only.

## Lines

- Plain ASCII text, one directive per line, LF line endings. A carriage return before the line feed is ignored.
- A line whose first non-space character is `#` is a comment. Blank lines are ignored. A directive line has no
  comment at its end.
- Tokens are separated by single spaces. The parser also accepts runs of spaces and ignores leading and
  trailing spaces. Keywords are lower case and match exactly.
- Numbers are whole numbers written with the digits 0 to 9 only: no sign, no decimal point. Times and delays
  are in milliseconds, speeds in Mbps, loss in percent.
- Directives may come in any order. Two orders matter: the order of the `link` lines is the declaration order,
  and injections at the same millisecond run in file order.

## Directives

```
name <id>                                   required; equals the file name without .txt
story <plain English, one line>             required; civilian (train, depot, vehicle gateway)
duration <ms>                               required; at most 100000
randomness yes|no                           required; yes only if a loss line is present
option miimon <ms>                          default 100
option updelay <ms>                         default 0
option downdelay <ms>                       default 0
option primary <link>                       optional
option primary_reselect always|better|failure   default always
probe every <ms>                            default 10
link <name> speed <mbps> duplex full|half [carrier up|down] [label <plain words>]   2 or 3 links; order matters
at <ms> carrier-down <link>
at <ms> carrier-up <link> [warmup <ms>]
at <ms> silent <link> on|off
at <ms> loss <link> <percent>               only with randomness yes
at <ms> set primary_reselect <value>        only in scenarios/pending/
expect active <link>|none at <ms>           the active link after everything at that ms
expect changes <n>                          link changes, as in model choice 12
expect lost <n>                             only with randomness no
expect lost at-most <n>
expect no-change between <ms> <ms>          no link change in (first, second]
```

Details:

- `story` and `label` take the rest of the line as their text. In a `link` line, `carrier` (default `up`) comes
  before `label`, and `label` is last. Without a label, the timeline uses the link name.
- `name`, `story`, `duration`, `randomness`, `probe every` and each `option` appear at most once.
- A file is UTF-8 text. Spaces and control characters at the start and end of a line are ignored; anywhere else
  a line holds printable ASCII characters only (space to `~`), so a tab or a terminal escape code is refused.
- `duration`, `probe every` and `speed` are above 0, and `duration` is at most 100000 (20 times the longest
  shipped scenario). `miimon`, `updelay`, `downdelay`, `warmup` and every time are 0 or more. A loss percent
  is from 0 to 100; 0 turns random loss off for that link.
- A link name is one token, and `none` is not allowed as a link name.
- Every time in an `at` or `expect` line is at most `duration`.
- A file has at least one `expect` line. The shipped scenarios have at least two each.

## Expectations

Expectations refer only to what the `Gateway` interface exposes: the active link and the outcome of each probe
packet. No keyword names a timer, a poll or any other part of the model.

- `expect active <link> at <ms>` holds when that link is active after everything at that millisecond.
  `expect active none at <ms>` holds when no link is active then.
- `expect changes <n>` holds when the run has exactly `n` link changes (model choice 12).
- `expect lost <n>` holds when exactly `n` probe packets are lost, whatever the reason.
- `expect lost at-most <n>` holds when at most `n` probe packets are lost.
- `expect no-change between <a> <b>` holds when no link change happens at a time after `a` and up to and
  including `b`.

## Errors

The parser reports a problem as `scenario <file> line <n>: <message>`, and the command line exits with code 2.
`<file>` is the path the parser was given, printed with forward slashes. A problem with one line is reported at
that line. A problem with the file as a whole (a missing directive, the number of links) is reported at the
last line of the file, or line 0 for an empty file. A file with more than one problem reports one of them; each
test-only malformed file has exactly one problem.

| Problem | Message |
|---|---|
| A directive the format does not have | `unknown directive <word>` |
| An option the format does not have | `unknown option <word>` |
| A known directive with the wrong number or order of tokens | `malformed <directive> line` |
| A required directive is missing (`name`, `story`, `duration`, `randomness`) | `missing directive <word>` |
| No `expect` line | `missing directive expect` |
| A directive or option given twice | `duplicate directive <directive>`, for example `duplicate directive option miimon` |
| Fewer than 2 or more than 3 links | `need 2 or 3 links, found <n>` |
| A link declared twice | `link <name> declared twice` |
| A link named `none` | `link name none is reserved` |
| A link used but not declared | `link <name> is not declared` |
| A number that is not a whole number | `not a whole number: <token>` |
| A word that is not one of the allowed values | `<token> is not one of: <allowed values, space separated>` |
| `duration`, `probe every` or `speed` of 0 | `<duration, probe every or speed> must be above 0` |
| A `duration` over 100000 | `duration must be at most 100000` |
| A line with a character outside printable ASCII, such as a tab or an escape code | `only printable ASCII characters are allowed` (the message does not repeat the line) |
| A file that is not valid UTF-8 text or cannot be read, reported at line 0 | `cannot read the file as UTF-8 text` |
| A loss percent over 100 | `loss percent must be 0 to 100` |
| A time beyond `duration` | `time <t> is after duration <d>` |
| `no-change between` with the first time not before the second | `no-change between needs the first time before the second` |
| A `loss` line with `randomness no` | `loss needs randomness yes` |
| `randomness yes` with no `loss` line | `randomness yes needs a loss line` |
| `expect lost <n>` with `randomness yes` | `expect lost <n> needs randomness no` |
| `set primary_reselect` outside `scenarios/pending/` | `set primary_reselect is only allowed in scenarios/pending/` |
| A `name` that does not match the file name | `name <name> does not match the file name <file name without .txt>` |

A file counts as being in `scenarios/pending/` when the folder that holds it is named `pending`.

## How scenarios are tied to rules

`rules/RULES.csv` has the columns `id,howto_ref,statement,scenarios,contrast,status`, one row per rule, R01 to
R18 in order. The `statement` and `contrast` fields are always wrapped in double quotes and may hold commas. The
other fields are never quoted and hold no comma. No field holds a double quote or a line break.

- `scenarios`: the scenarios that show the rule, by name (the file name without `.txt`, with `pending/` in front
  for a file in `scenarios/pending/`), separated by single spaces.
- `contrast`: one sentence that names the contrast scenario (or the contrast run) and says what the expected
  outcome would be if the rule were ignored.
- `status`: `MODELLED`, or `PENDING_HAND_WRITTEN` for R18 only.

A scenario file has no rule directive. Its rule ids are the ids of the rows whose `scenarios` field names it,
so every scenario appears in at least one row.
