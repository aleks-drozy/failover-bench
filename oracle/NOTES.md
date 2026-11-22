# Oracle notes: failover-bench

Last updated: 2026-11-22

These notes hold the working behind every expectation in `scenarios/*.txt` and
`scenarios/pending/runtime-reselect-change.txt`, and behind the `scenarios` and `contrast` columns of
`rules/RULES.csv`. If the code disagrees with a scenario, the entry here says which poll, which delay after
rounding, which packet count and which model choice the expected value rests on.

All expectations were worked by hand first. They were then run through a helper in `work/` that reads the
model choices literally (section 6). The helper agrees with every value below.

## 1. Sources and how they are cited

Only the four files beside the brief were used. The HOWTO is cited by option name or section number and is
never quoted; what each reference says is given below in my own words. Model choices are cited as "entry N",
meaning the numbered entry in `ASSUMPTIONS.md`.

What each HOWTO reference says, in short:

| Reference | Content relied on (paraphrase) | Rules |
|---|---|---|
| option `miimon` | How often, in ms, each link's state is checked for failure; 0 turns MII monitoring off. | R01, R02 |
| option `downdelay` | Time in ms to wait, once a link failure is seen, before the link is disabled; MII monitor only; a value that is not a multiple of `miimon` is rounded down to one. | R03, R04 |
| option `updelay` | Time in ms to wait, once a link recovery is seen, before the link is enabled; MII monitor only; rounded down to a multiple of `miimon` in the same way. | R05, R06 |
| option `primary` | The named link is the active one whenever it is available; the others are used only while it is off line. | R07 |
| option `primary_reselect` | `always` (default): the primary becomes active each time it comes back. `better`: only if its speed and duplex beat the active link's. `failure`: only when the active link fails and the primary is up. The policy is not applied when no link is active (the first link to recover is used) or at first enslave (the primary is used). Changing the policy at run time makes the bond choose again at once under the new policy. | R08 to R12, R18 |
| section 7.3 | The MII monitor looks only at the carrier state of the local interface. | R17 |
| section 13.1 | Some switches report a link up before it passes traffic, and some bounce the link state while it comes up; `updelay` helps with both. With no active link, the first link to come up is used at once and `updelay` is not applied; if links are waiting out `updelay`, the one that began waiting first is used at once. | R13 to R16 |

Not taken from the HOWTO, and cited only as model choices: when polls happen (entry 1), how a delay is cut and
that no warning is printed (entry 2), the shape of the down and up waits (entries 3, 4), the order inside one
millisecond (entry 5), every tie or order rule (entries 6, 13, 16), what "better" means (entry 7), the first
enslave (entry 8), warm-up and silence (entry 9), the probe and loss reasons (entry 10), random loss
(entry 11), what a link change is (entry 12), and entries 14 to 20.

## 2. Common working

### 2.1 Poll times (entry 1)

With `miimon` 100 the polls are at 100, 200, 300, ... up to and including `duration`. There is no poll at
t=0. A carrier change at time c is first seen at the poll ceil(c / 100) * 100, which is c itself when c is a
multiple of 100 (entry 5 puts injections before the poll in the same millisecond). With `miimon` 0 there are
no polls (entry 17).

### 2.2 Effective delays (entry 2, options `downdelay` and `updelay`)

effective = floor(value / miimon) * miimon, with `miimon` 100:

| Value | Effective | Used in |
|---|---|---|
| 0 | 0 | defaults |
| 200 | 200 | downdelay-wait, tunnel-random-loss (down); failback-always, failback-better-faster, failback-better-equal, failback-failure, failback-trap, all-down-first-up, runtime-reselect-change (up) |
| 250 | 200 | downdelay-rounding (down) |
| 290 | 200 | updelay-rounding (up) |
| 300 | 300 | bouncing-link (up) |
| 500 | 500 | waiting-links-reuse (up) |
| 600 | 600 | failback-trap-fixed (up) |

A down wait that starts at poll P disables the link at poll P + effective downdelay if carrier is still gone
(entry 3). An up wait that starts at poll P enables it at poll P + effective updelay if carrier is still there
(entry 4). With an effective delay of 0 the change happens at P.

### 2.3 Order inside one millisecond (entry 5) and reading an expectation (entries 19, 5)

Injections in file order, then the poll, then the probe packet. `expect active X at T` reads the active link
after all of that. So a change made by the poll at T shows at T, and the packet sent at T goes on the new link.

### 2.4 Packets (entries 10, 19)

One packet every 10 ms from t=0 up to, not including, `duration`: packets at 0, 10, ..., duration - 10. The
number of packets from a to b inclusive, both multiples of 10, is (b - a) / 10 + 1. Totals: duration 3000 gives
300 packets, 3500 gives 350, 4000 gives 400, 5000 gives 500, 6000 gives 600. A lost packet has one reason,
checked in the order `NO_ACTIVE_LINK`, `CARRIER_DOWN`, `NOT_PASSING`, `RANDOM_LOSS`. `expect lost` counts all
reasons together.

### 2.5 A figure that recurs: 5 packets

A carrier loss on the active link at 1050, with an effective downdelay of 0, is seen and acted on at the 1100
poll. The packets at 1050, 1060, 1070, 1080 and 1090 go on a link without carrier: (1090 - 1050) / 10 + 1 = 5,
reason `CARRIER_DOWN`. The packet at 1050 is lost because the injection at 1050 runs before the probe at 1050
(entry 5). The packet at 1100 goes on the new link after the poll.

### 2.6 Link changes (entry 12)

Every change of the active link after the first enslave counts, including a change to or from none. The
first choice at t=0 is not a change (entry 8).

## 3. Scenario working

Links, unless a scenario says otherwise: `eth0` 1000 Mbps full duplex, `cell0` and `cell1` 50 Mbps full duplex,
all with carrier up at t=0, declared in that order. "Delivered" means sent on an active link that has
carrier, is past any warm-up, is not silent and is not hit by random loss.

### 3.1 clean-failover (R01)

Options: `miimon` 100, downdelay 0, no primary. Duration 3000, 300 packets.

Timeline:
- t=0: no primary, so the first up link in declaration order, `eth0`, is made active (entries 8, 20).
- 1050: `carrier-down eth0`.
- 1100 poll: `eth0` is UP with carrier gone; effective downdelay 0, so it is disabled at this poll (entry 3).
  It was active, there is no primary, the first up link in declaration order is `cell0` (entry 6). Change 1.
- Polls 1200 to 3000: no carrier change, nothing happens.

Packets: 0 to 1040 on `eth0`, 105 delivered. 1050 to 1090 on `eth0` without carrier, 5 `CARRIER_DOWN`.
1100 to 2990 on `cell0`, 190 delivered. 105 + 5 + 190 = 300.

| Expectation | Working |
|---|---|
| `expect active eth0 at 1099` | No poll between 1050 and 1099 (entry 1), so `eth0` is still active. |
| `expect active cell0 at 1100` | The 1100 poll disables `eth0` and picks `cell0` (entries 3, 6). |
| `expect no-change between 1100 3000` | The only change is at 1100, which is not after 1100. |
| `expect changes 1` | One change, `eth0` to `cell0` at 1100. |
| `expect lost 5` | Section 2.5. |

HOWTO: option `miimon` (carrier checked each `miimon` ms).

### 3.2 monitoring-off (R02)

Options: `miimon` 0. Same links and injection as clean-failover. Duration 3000, 300 packets.

Timeline: t=0 `eth0` active (entries 8, 20). 1050 `carrier-down eth0`. With `miimon` 0 there are no polls and
the views never change, so `eth0` stays active to the end (entry 17).

Packets: 0 to 1040 delivered, 105. 1050 to 2990 on `eth0` without carrier: (2990 - 1050) / 10 + 1 = 195
`CARRIER_DOWN`. 105 + 195 = 300.

| Expectation | Working |
|---|---|
| `expect active eth0 at 1100` | No poll at 1100 with `miimon` 0 (entry 17). This is where clean-failover shows `cell0`. |
| `expect active eth0 at 3000` | Entry 17: the t=0 choice stays for the whole run. |
| `expect no-change between 0 3000` | No change can happen without polls. |
| `expect changes 0` | As above. |
| `expect lost 195` | Every packet from 1050 to 2990. |

HOWTO: option `miimon` (0 turns MII monitoring off).

### 3.3 downdelay-wait (R03)

Options: `miimon` 100, downdelay 200 (effective 200). Duration 3000, 300 packets.

Timeline:
- t=0 `eth0` active.
- 1050 `carrier-down eth0`.
- 1100 poll: `eth0` carrier gone, view becomes GOING_DOWN, wait starts at 1100, disable due at 1100 + 200 =
  1300 (entry 3). `eth0` stays active.
- 1200 poll: carrier still gone, still waiting.
- 1300 poll: carrier still gone, `eth0` disabled; `cell0` is the first up link (entry 6). Change 1.

Packets: 0 to 1040 delivered, 105. 1050 to 1290 on `eth0` without carrier: (1290 - 1050) / 10 + 1 = 25
`CARRIER_DOWN` (entry 3: a waiting active link stays active and its packets are lost). 1300 to 2990 on
`cell0`, 170 delivered. 105 + 25 + 170 = 300.

| Expectation | Working |
|---|---|
| `expect active eth0 at 1100` | At 1100 `eth0` only enters GOING_DOWN and stays active (entry 3). |
| `expect active eth0 at 1299` | Disable is due at the 1300 poll. |
| `expect active cell0 at 1300` | 1100 + 200 = 1300, carrier still gone, entry 6 picks `cell0`. |
| `expect no-change between 1300 3000` | No change after 1300. |
| `expect changes 1` | One change at 1300. |
| `expect lost 25` | 1050 to 1290. |

HOWTO: option `downdelay`. Model: entries 1, 3, 6.

### 3.4 downdelay-rounding (R04)

Options: `miimon` 100, downdelay 250, effective floor(250 / 100) * 100 = 200 (entry 2). Everything else as in
downdelay-wait, so the working is the same: GOING_DOWN at 1100, disabled at 1300, `cell0` active from 1300,
25 packets lost (1050 to 1290), 300 packets in all.

| Expectation | Working |
|---|---|
| `expect active eth0 at 1299` | Disable due at 1100 + 200 = 1300. |
| `expect active cell0 at 1300` | Effective downdelay 200, not 250. |
| `expect no-change between 1300 3000` | Also fails if the change came at 1400 (unrounded). |
| `expect changes 1` | One change at 1300. |
| `expect lost 25` | (1290 - 1050) / 10 + 1 = 25. |

HOWTO: option `downdelay` (rounded down to a multiple of `miimon`). Model: entry 2 (no warning).

### 3.5 updelay-rounding (R06)

Options: `miimon` 100, updelay 290, effective floor(290 / 100) * 100 = 200 (entry 2), primary `eth0`, policy
`always`. Duration 3500, 350 packets.

Timeline:
- t=0 primary `eth0` active (entry 8).
- 1050 `carrier-down eth0`; 1100 poll disables it, `cell0` active (primary not up, first up link; entry 6).
  Change 1.
- 2030 `carrier-up eth0`, passes from 2030 (entry 9).
- 2100 poll: `eth0` carrier back, a link is active, so view GOING_UP, wait starts 2100, enable due at
  2100 + 200 = 2300 (entry 4).
- 2200 poll: still waiting.
- 2300 poll: `eth0` enabled; it is the primary and the policy is `always`, so it is made active (entry 14).
  Change 2.

Packets: 0 to 1040 delivered (105); 1050 to 1090 lost (5); 1100 to 2290 on `cell0` (120); 2300 to 3490 on
`eth0` (120). 105 + 5 + 120 + 120 = 350.

| Expectation | Working |
|---|---|
| `expect active cell0 at 1100` | Failover at the 1100 poll. |
| `expect active cell0 at 2299` | The up wait from 2100 is not over. |
| `expect active eth0 at 2300` | 2100 + 200; a 290 ms wait or a 300 ms rounding would give 2400. |
| `expect changes 2` | 1100 and 2300. |
| `expect lost 5` | Section 2.5; no loss on return since `eth0` passes from 2030. |

HOWTO: option `updelay` (rounded down). Model: entries 2, 4, 14.

### 3.6 failback-always (R05, R07, R08)

Options: `miimon` 100, updelay 200 (effective 200), primary `eth0`, policy `always`. Duration 5000, 500 packets.

Timeline:
- t=0 primary `eth0` active (entry 8).
- 1050 `carrier-down eth0`; 1100 poll: disabled, `cell0` active (entry 6). Change 1.
- 2030 `carrier-up eth0`; 2100 poll: GOING_UP, due 2300; 2300 poll: enabled, primary under `always`, made
  active (entry 14). Change 2.
- 3000 `carrier-down eth0`. The injection runs before the 3000 poll (entry 5), so the 3000 poll sees carrier
  gone and disables `eth0` (downdelay 0); `cell0` active. Change 3.
- 4000 `carrier-up eth0`. The 4000 poll sees it: GOING_UP from 4000, due 4200. 4100 poll: waiting.
  4200 poll: enabled, made active. Change 4.

Packets: 0 to 1040 on `eth0` (105); 1050 to 1090 lost `CARRIER_DOWN` (5); 1100 to 2290 on `cell0` (120);
2300 to 2990 on `eth0` (70); 3000 to 4190 on `cell0` (120; the packet at 3000 is sent after the 3000 poll, on
`cell0`, so the second cable loss costs nothing); 4200 to 4990 on `eth0` (80). 105 + 5 + 120 + 70 + 120 + 80 =
500, of which 5 lost.

| Expectation | Working |
|---|---|
| `expect active eth0 at 1099` | Primary active from t=0 (R07); no poll between 1050 and 1099. |
| `expect active cell0 at 1100` | First failover. |
| `expect no-change between 1100 2299` | The up wait runs from 2100 to 2300 (R05). |
| `expect active eth0 at 2300` | Primary back under `always` (R08). |
| `expect active cell0 at 3000` | Injection then poll in the same millisecond (entry 5). |
| `expect active cell0 at 4199` | Second up wait from 4000, due 4200. |
| `expect active eth0 at 4200` | Primary back again (R08, "each time"). |
| `expect changes 4` | 1100, 2300, 3000, 4200. |
| `expect lost 5` | Only 1050 to 1090; none at 3000 (see above). |

HOWTO: options `updelay`, `primary`, `primary_reselect` (always). Model: entries 1, 3, 4, 5, 6, 8, 14.

### 3.7 failback-better-faster (R09)

Options as updelay-rounding but updelay 200 and policy `better`. Duration 3500, 350 packets.

Timeline as in 3.5: `cell0` active at 1100; `eth0` GOING_UP at 2100, enabled at 2300. Entry 7: `eth0` 1000 Mbps
is higher than `cell0` 50 Mbps, so it is better; entry 14 makes it active at 2300. Change 2.

Packets: 105 + 5 lost + 120 on `cell0` + 120 on `eth0` = 350; lost 5.

| Expectation | Working |
|---|---|
| `expect active cell0 at 1100` | Failover. |
| `expect active cell0 at 2299` | Up wait 2100 to 2300. |
| `expect active eth0 at 2300` | 1000 > 50, better (entry 7). |
| `expect changes 2` | 1100, 2300. |
| `expect lost 5` | Section 2.5. |

HOWTO: option `primary_reselect` (better). Model: entries 7, 14.

### 3.8 failback-better-equal (R09)

Options as 3.7, policy `better`, but `eth0` is declared `speed 50 duplex full`, the same as `cell0`.
Duration 3500, 350 packets.

Timeline: `cell0` active at 1100; `eth0` enabled at 2300. Entry 7: speeds equal (50 = 50) and both full
duplex, so not better; the active link stays (entry 14). Nothing else happens.

Packets: 105 + 5 lost + 1100 to 3490 on `cell0` (240) = 350; lost 5.

| Expectation | Working |
|---|---|
| `expect active cell0 at 1100` | Failover. |
| `expect active cell0 at 2300` | `eth0` enabled but not better. |
| `expect no-change between 1100 3500` | No change after the failover. |
| `expect changes 1` | Only 1100. |
| `expect lost 5` | Section 2.5. |

HOWTO: option `primary_reselect` (better). Model: entry 7 (the equal case is "not better").

### 3.9 failback-failure (R10)

Options: updelay 200, primary `eth0`, policy `failure`. Duration 4000, 400 packets.

Timeline:
- 1100: `eth0` disabled, `cell0` active. Change 1.
- 2030 `carrier-up eth0`; 2100 GOING_UP; 2300 enabled; policy `failure` leaves `cell0` (entry 14).
- 3050 `carrier-down cell0`; 3100 poll: `eth0` (examined first, entry 13) is UP with carrier, nothing;
  `cell0` carrier gone, downdelay 0, disabled; it was active, the primary `eth0` is up, so `eth0` is made
  active (entry 6). Change 2.

Packets: 0 to 1040 (105); 1050 to 1090 lost (5); 1100 to 3040 on `cell0` (195); 3050 to 3090 on `cell0`
without carrier, lost `CARRIER_DOWN` (5); 3100 to 3990 on `eth0` (90). 105 + 5 + 195 + 5 + 90 = 400; lost 10.

| Expectation | Working |
|---|---|
| `expect active cell0 at 1100` | Failover. |
| `expect active cell0 at 2300` | `eth0` enabled at 2300 but `failure` keeps `cell0`. |
| `expect no-change between 1100 3099` | No change between the failover and the modem failure. |
| `expect active eth0 at 3100` | Active link fails while the primary is up (entry 6). |
| `expect changes 2` | 1100, 3100. |
| `expect lost 10` | 5 + 5. |

HOWTO: option `primary_reselect` (failure). Model: entries 6, 13, 14.

### 3.10 failback-trap (R15)

Options: updelay 200, primary `eth0`, `always`. Duration 3500, 350 packets.
Injections: 1050 `carrier-down eth0`; 2030 `carrier-up eth0 warmup 500`.

Timeline:
- 1100: `eth0` disabled, `cell0` active. Change 1.
- 2030: carrier back, but `eth0` passes only from 2030 + 500 = 2530, that millisecond included (entry 9).
- 2100 poll: GOING_UP, due 2300. 2300 poll: enabled and made active under `always`. Change 2.

Packets: 0 to 1040 (105); 1050 to 1090 lost `CARRIER_DOWN` (5); 1100 to 2290 on `cell0` (120); 2300 to 2520
on `eth0` in warm-up, lost `NOT_PASSING`: (2520 - 2300) / 10 + 1 = 23; 2530 to 3490 on `eth0` (97).
105 + 5 + 120 + 23 + 97 = 350; lost 5 + 23 = 28. The demo figure for this file: 23 packets lost with reason
`NOT_PASSING`.

| Expectation | Working |
|---|---|
| `expect active cell0 at 1100` | Failover. |
| `expect active cell0 at 2299` | Up wait 2100 to 2300. |
| `expect active eth0 at 2300` | Enabled after 200 ms although it passes nothing until 2530. |
| `expect no-change between 2300 3500` | Carrier stays; the model does not watch traffic (entry 9 keeps carrier and passing apart). |
| `expect changes 2` | 1100, 2300. |
| `expect lost 28` | 5 `CARRIER_DOWN` + 23 `NOT_PASSING`. |

HOWTO: section 13.1 (a link that reports up before passing traffic; updelay as the remedy). Model: entries 4, 9,
10, 14.

### 3.11 failback-trap-fixed (R15)

As failback-trap but updelay 600 (effective 600).

Timeline: 1100 failover to `cell0`. 2030 carrier back, passes from 2530. 2100 poll: GOING_UP, due
2100 + 600 = 2700. Polls 2200 to 2600: waiting, carrier stays. 2700 poll: enabled, made active. Change 2.

Packets: 0 to 1040 (105); 1050 to 1090 lost (5); 1100 to 2690 on `cell0` (160); 2700 to 3490 on `eth0` (80),
all delivered since 2700 is after 2530. 105 + 5 + 160 + 80 = 350; lost 5, of which 0 `NOT_PASSING`. The demo
figure for this file: 0 packets lost with reason `NOT_PASSING`, against 23 in failback-trap. The longer delay
does not make the run lossless: the 5 packets lost before the failover remain.

| Expectation | Working |
|---|---|
| `expect active cell0 at 1100` | Failover. |
| `expect no-change between 1100 2699` | Up wait 2100 to 2700. |
| `expect active eth0 at 2700` | 2100 + 600. |
| `expect changes 2` | 1100, 2700. |
| `expect lost 5` | Only the `CARRIER_DOWN` packets before failover. |

HOWTO: section 13.1. Model: entries 4, 9, 14.

### 3.12 bouncing-link (R16)

Options: updelay 300 (effective 300), primary `eth0`, `always`. Duration 3500, 350 packets.
Injections on `eth0`: down 1050; up 2030; down 2150; up 2230; down 2350; up 2430.

Timeline:
- 1100: `eth0` disabled, `cell0` active. Change 1.
- 2100 poll: carrier up (since 2030): GOING_UP from 2100, due 2400.
- 2200 poll: carrier gone (2150): wait cancelled, view DOWN (entry 4).
- 2300 poll: carrier up (2230): new wait from 2300, due 2600.
- 2400 poll: carrier gone (2350): cancelled, DOWN.
- 2500 poll: carrier up (2430): new wait from 2500, due 2800.
- 2600, 2700 polls: carrier up, waiting.
- 2800 poll: enabled, made active under `always`. Change 2.

Packets: 0 to 1040 (105); 1050 to 1090 lost (5); 1100 to 2790 on `cell0` (170); 2800 to 3490 on `eth0` (70;
carrier up and passing since 2430). 105 + 5 + 170 + 70 = 350; lost 5.

| Expectation | Working |
|---|---|
| `expect active cell0 at 1100` | Failover. |
| `expect no-change between 1100 2799` | Each bounce cancels the wait; the third wait ends at 2800. |
| `expect active cell0 at 2500` | In the updelay 0 run `eth0` would be active here (section 5). |
| `expect active eth0 at 2800` | 2500 + 300. |
| `expect changes 2` | 1100, 2800. |
| `expect lost 5` | Section 2.5; the bounces happen while `cell0` carries traffic. |

HOWTO: section 13.1 (bouncing link state; updelay may help). Model: entries 1, 4, 14.

### 3.13 all-down-first-up (R11, R13)

Options: updelay 200, primary `eth0`, `always`. Duration 3500, 350 packets.
Injections: 1030 `carrier-down cell0`; 1040 `carrier-down cell1`; 1150 `carrier-down eth0`; 2030
`carrier-up cell1`; 2150 `carrier-up cell0`; 2250 `carrier-up eth0`.

Timeline:
- t=0 `eth0` active.
- 1100 poll: `eth0` fine; `cell0` and `cell1` disabled (not active, nothing else; entry 6).
- 1200 poll: `eth0` disabled. No link is up, none is waiting (entry 16), so no active link (entry 6).
  Change 1 (to none).
- 2100 poll: `cell1` carrier back while no link is active: enabled at this poll and made active, whatever its
  updelay (entry 15). `cell1` is not the primary, the policy is `always`, and it is still used. Change 2.
- 2200 poll: `cell0` carrier back, a link is active: GOING_UP from 2200, due 2400.
- 2300 poll: `eth0` carrier back: GOING_UP from 2300, due 2500.
- 2400 poll: `cell0` enabled; not the primary, nothing else (entry 14).
- 2500 poll: `eth0` enabled; primary under `always`, made active. Change 3.

Packets: 0 to 1140 on `eth0` (115); 1150 to 1190 on `eth0` without carrier, `CARRIER_DOWN` (5); 1200 to 2090
no active link, `NO_ACTIVE_LINK`: (2090 - 1200) / 10 + 1 = 90; 2100 to 2490 on `cell1` (40); 2500 to 3490 on
`eth0` (100). 115 + 5 + 90 + 40 + 100 = 350; lost 95.

| Expectation | Working |
|---|---|
| `expect active none at 1200` | Last active link lost with nothing up or waiting. |
| `expect active none at 2099` | Nothing seen back before the 2100 poll. |
| `expect active cell1 at 2100` | First link back, used at once (R11, R13; entry 15). |
| `expect no-change between 2100 2499` | `cell0` enabled at 2400 changes nothing. |
| `expect active eth0 at 2500` | Primary enabled 2300 + 200 under `always`. |
| `expect changes 3` | 1200, 2100, 2500. |
| `expect lost 95` | 5 + 90. |

HOWTO: option `primary_reselect` (first case where the policy is not applied); section 13.1 (updelay not applied
with no active link). Model: entries 6, 14, 15, 16.

### 3.14 waiting-links-reuse (R14)

Options: updelay 500 (effective 500), no primary. Duration 3000, 300 packets.
Links: `eth0` carrier up; `cell0` and `cell1` declared `carrier down` (views DOWN at t=0, entry 8).
Injections: 1030 `carrier-up cell1`; 1130 `carrier-up cell0`; 1250 `carrier-down eth0`.

Timeline:
- t=0 `eth0` active (only up link).
- 1100 poll: `cell1` carrier back, `eth0` active: GOING_UP from 1100, due 1600.
- 1200 poll: `cell0` carrier back: GOING_UP from 1200, due 1700.
- 1300 poll: `eth0` (examined first) carrier gone, disabled. No link is up; the waiting links are `cell1`
  (from 1100) and `cell0` (from 1200). The earliest, `cell1`, is enabled at once and made active (entry 16),
  although it is declared after `cell0`. `cell0` keeps waiting. Change 1.
- 1700 poll: `cell0` enabled; there is an active link and no primary, nothing else (entry 14).

Packets: 0 to 1240 on `eth0` (125); 1250 to 1290 lost `CARRIER_DOWN` (5); 1300 to 2990 on `cell1` (170, passing
since 1030). 125 + 5 + 170 = 300; lost 5.

| Expectation | Working |
|---|---|
| `expect active eth0 at 1299` | Carrier loss at 1250 is seen at 1300. |
| `expect active cell1 at 1300` | Earliest waiting link reused at once (R14, entry 16). |
| `expect no-change between 1300 3000` | `cell0` enabled at 1700 changes nothing. |
| `expect changes 1` | 1300 only. |
| `expect lost 5` | 1250 to 1290. |

HOWTO: section 13.1 (reuse of the link that began waiting first). Model: entries 8, 13, 14, 16.

### 3.15 depot-boot (R12)

Options: `miimon` 100, primary `eth0`, policy `failure`. Links declared `cell0`, `eth0`, `cell1` (primary
second). Duration 3000, 300 packets.

Timeline:
- t=0: the primary `eth0` is up, so it is made active, under any policy (entry 8). Not a change.
- 1050 `carrier-down eth0`; 1100 poll: `cell0` (first, fine), then `eth0` disabled; primary not up, first up
  link in declaration order is `cell0` (entry 6). Change 1.

Packets: 0 to 1040 on `eth0` (105); 1050 to 1090 lost (5); 1100 to 2990 on `cell0` (190). Lost 5.

| Expectation | Working |
|---|---|
| `expect active eth0 at 0` | Primary at first enslave although declared second and policy `failure` (R12). |
| `expect active eth0 at 1099` | Still the primary until the 1100 poll. |
| `expect active cell0 at 1100` | First up link in declaration order. |
| `expect changes 1` | 1100 only; t=0 is not a change (entry 12). |
| `expect lost 5` | Section 2.5. |

HOWTO: option `primary_reselect` (second case where the policy is not applied). Model: entries 6, 8, 12.

### 3.16 silent-link (R17)

Options: `miimon` 100, no primary. Links `cell0`, `cell1` only. Duration 4000, 400 packets.
Injections: 1050 `silent cell0 on`; 3050 `silent cell0 off`.

Timeline: t=0 `cell0` active. Silence leaves carrier up (entry 9), so every poll sees carrier on both links and
nothing changes for the whole run.

Packets: 0 to 1040 on `cell0` (105); 1050 to 3040 silent, `NOT_PASSING`: (3040 - 1050) / 10 + 1 = 200; 3050 to
3990 on `cell0` (95). 105 + 200 + 95 = 400; lost 200.

| Expectation | Working |
|---|---|
| `expect active cell0 at 1100` | The 1100 poll sees carrier; no failover. |
| `expect active cell0 at 3049` | Still silent, still active. |
| `expect no-change between 0 4000` | Carrier never changes. |
| `expect changes 0` | As above. |
| `expect lost 200` | 1050 to 3040. |

HOWTO: section 7.3 (the MII monitor looks only at carrier). Model: entries 9, 10.

### 3.17 tunnel-random-loss (R01, R03)

Options: `miimon` 100, downdelay 200 (effective 200), no primary, `randomness yes`. Links `cell0`, `cell1`.
Duration 6000, 600 packets.
Injections: 1000 `loss cell0 30` and `loss cell1 20`; 3050 `carrier-down cell0`; 5000 `loss cell0 0` and
`loss cell1 0`.

Timeline (random loss does not touch carrier or polls, so it is the same for every seed):
- t=0 `cell0` active.
- 3100 poll: `cell0` carrier gone, GOING_DOWN, due 3300 (entry 3).
- 3200 poll: waiting.
- 3300 poll: disabled; `cell1` is the first up link (entry 6). Change 1.

Packets:
- 0 to 990 on `cell0`, loss 0, no draw, delivered: 100.
- 1000 to 3040 on `cell0`, loss 30: each draws once (entry 11): (3040 - 1000) / 10 + 1 = 205 draws. The loss
  injection at 1000 runs before the packet at 1000 (entry 5).
- 3050 to 3290 on `cell0` without carrier, `CARRIER_DOWN`, no draw: 25.
- 3300 to 4990 on `cell1`, loss 20, one draw each: (4990 - 3300) / 10 + 1 = 170 draws.
- 5000 to 5990 on `cell1`, loss 0, no draw, delivered: 100.
- 100 + 205 + 25 + 170 + 100 = 600.

The number lost is 25 plus the draws that hit, between 25 and 25 + 205 + 170 = 400.

| Expectation | Working |
|---|---|
| `expect active cell0 at 3299` | Down wait from 3100 is not over. |
| `expect active cell1 at 3300` | 3100 + 200 (R03); detection at the first poll after 3050 (R01). |
| `expect no-change between 3300 6000` | `cell1` keeps carrier to the end. |
| `expect changes 1` | 3300 only. |
| `expect lost at-most 400` | Every packet that can be lost: 205 + 25 + 170 (see Gaps, item 5). |

HOWTO: options `miimon`, `downdelay`. Model: entries 1, 3, 5, 6, 10, 11.

### 3.18 pending/runtime-reselect-change (R18)

Options: updelay 200, primary `eth0`, policy `failure` at start. Duration 3500, 350 packets.
Injections: 1050 `carrier-down eth0`; 2030 `carrier-up eth0`; 2550 `set primary_reselect always`.

Timeline as entry 18 reads R18:
- 1100: `eth0` disabled, `cell0` active. Change 1.
- 2100: `eth0` GOING_UP, due 2300. 2300: enabled; `failure` leaves `cell0` (entry 14).
- 2550, injection phase: policy becomes `always`. There is an active link (`cell0`); the primary `eth0` is up
  (view UP since 2300) and not active, so `always` makes it active at once (entry 18). Change 2. 2550 is not a
  poll time; the packet at 2550 is sent after the injection and goes on `eth0`.

Packets: 0 to 1040 (105); 1050 to 1090 lost (5); 1100 to 2540 on `cell0` (145); 2550 to 3490 on `eth0` (95).
105 + 5 + 145 + 95 = 350; lost 5.

| Expectation | Working |
|---|---|
| `expect active cell0 at 2300` | `failure` keeps `cell0` when `eth0` is enabled. |
| `expect active cell0 at 2549` | Nothing changes before the policy change. |
| `expect active eth0 at 2550` | Immediate choice under `always` (entry 18). |
| `expect changes 2` | 1100, 2550. |
| `expect lost 5` | Section 2.5; the switch itself loses nothing. |

With the model as built (it only stores the new policy, entry 18), `cell0` stays active after 2550 and there is
1 change: `expect active eth0 at 2550` and `expect changes 2` fail, the other three hold. The brief says this
is expected until the hand-written extension exists.

HOWTO: option `primary_reselect` (run time change). Model: entries 14, 18.

## 4. Expectation count

| File | Expectations |
|---|---|
| clean-failover | 5 |
| monitoring-off | 5 |
| downdelay-wait | 6 |
| downdelay-rounding | 5 |
| updelay-rounding | 5 |
| failback-always | 9 |
| failback-better-faster | 5 |
| failback-better-equal | 5 |
| failback-failure | 6 |
| failback-trap | 6 |
| failback-trap-fixed | 5 |
| bouncing-link | 6 |
| all-down-first-up | 7 |
| waiting-links-reuse | 5 |
| depot-boot | 5 |
| silent-link | 5 |
| tunnel-random-loss | 5 |
| Total outside `pending/` | 95 (the test plan asks for at least 40) |
| pending/runtime-reselect-change | 5 |

## 5. Contrast working (the `contrast` column of `rules/RULES.csv`)

"If the rule were ignored" is read as follows for each row (Gaps, item 7). Each outcome was worked by hand and
then run through the helper with the rule switched off.

| Rule | Contrast | Working of the outcome with the rule ignored |
|---|---|---|
| R01 | monitoring-off | No carrier reads: clean-failover keeps `eth0` to the end; lost 1050 to 2990 = 195; 0 changes. |
| R02 | clean-failover | `miimon` 0 still polling: monitoring-off fails over at 1100; 1 change; lost 5. |
| R03 | clean-failover | downdelay-wait with downdelay 0: change at 1100, lost 5 (not 1300 and 25). |
| R04 | downdelay-wait | 250 not cut: wait 1100 + 250 = 1350, first poll at or after it 1400; lost 1050 to 1390 = 35. |
| R05 | run of failback-always with updelay 0 | `eth0` enabled at the first poll seeing carrier: 2100 and 4000; still 4 changes and 5 lost. |
| R06 | failback-always | 290 not cut: 2100 + 290 = 2390, first poll at or after it 2400. |
| R07 | failback-failure | No preferred link: `cell0` kept after 2300 and 4200; the second cable loss at 3000 hits a link not in use; 1 change, 5 lost. |
| R08 | failback-failure | Same outcome as R07, seen from the policy side: 1 change instead of 4. |
| R09 | failback-better-faster / failback-better-equal | Speed ignored, `eth0` in failback-better-equal taken at 2300: 2 changes instead of 1. |
| R10 | failback-always | `always` in place of `failure`: `eth0` at 2300; the `cell0` loss at 3050 is then on a link not in use; lost 5 instead of 10; 2 changes either way. |
| R11 | failback-always | A non-primary that returns with no active link is not taken: `cell1` goes into a normal up wait and is not made active; `eth0` is seen at 2300 with no active link and taken at once (entry 15); lost 5 + (2290 - 1200) / 10 + 1 = 5 + 110 = 115; changes 1200 and 2300 = 2. |
| R12 | failback-failure | Policy applied at boot: `cell0`, first declared, active from t=0; the cable loss of `eth0` at 1050 hits a link not in use; 0 changes, 0 lost. |
| R13 | failback-always | No skip of updelay: `cell1` waits 2100 to 2300, then is taken as the only link (entry 14, no active link); lost 5 + 110 = 115; changes 1200, 2300, 2500 = 3. |
| R14 | all-down-first-up | No reuse: at 1300 no active link; `cell1` wait ends at 1600 and it is taken (entry 14); lost 5 + (1590 - 1300) / 10 + 1 = 5 + 30 = 35; changes 1300, 1600 = 2. |
| R15 | failback-trap-fixed / failback-trap | updelay 200 does not cover the 500 ms warm-up: 23 `NOT_PASSING`, 28 in all; updelay 600 covers it: 0 `NOT_PASSING`, 5 in all. |
| R16 | run of bouncing-link with updelay 0 | Every carrier return seen is acted on: `eth0` active at 2100, 2300, 2500; dropped at 2200, 2400; lost 1050 to 1090, 2150 to 2190, 2350 to 2390 = 15; 6 changes. |
| R17 | clean-failover | Silence read as carrier loss: `cell0` dropped at 1100, `cell1` active; lost 1050 to 1090 = 5 `NOT_PASSING`; 1 change. |
| R18 | failback-failure | Policy change only stored: `cell0` stays after 2550; 1 change; lost 5. |

## 6. Cross-check

`work/Sim.java` is a literal reading of entries 1 to 20 (with entry 18 behind a switch, and switches that turn
single rules off for section 5). `work/Check.java` checks `rules/RULES.csv` against its original columns and the
wording rules on every file written. Results on 2026-11-22:

- The 17 shipped files: 95 of 95 expectations hold, and no file has a format problem.
- `pending/runtime-reselect-change`: 3 of 5 hold with the model as built, 5 of 5 with entry 18 switched on.
- `tunnel-random-loss` over seeds 0 to 4999: lost between 83 and 152, every expectation holds for every one of
  those seeds.
- Each rule-ignored run in section 5 gives the outcome written there, and fails at least one expectation of its
  scenario.
- `RULES.csv`: `id`, `howto_ref`, `statement` and `status` unchanged; every name in `scenarios` is a file; every
  scenario file is named in at least one row; each contrast is one quoted sentence naming a scenario.

The helper is a working aid in `work/` and is not part of the expected results.

## Gaps and ambiguities

`ASSUMPTIONS.md` was not edited. Each point below is a reading I chose and applied the same way in every file.

1. Several links seen down at one poll. Entry 13 examines links one at a time, and entry 6 picks the "first up
   link" when the active one is disabled. A link later in declaration order whose carrier is already gone but
   which has not been examined yet still has view UP at that moment. Reading: it counts as up and can be picked,
   then be disabled when it is examined in the same poll, each change counted (entry 12). No scenario relies on
   this: in all-down-first-up the two modems are seen down at 1100 while `eth0` is active and fine, and `eth0`
   is seen down alone at 1200.
2. "Started waiting earliest" (entry 16). Reading: the poll at which the link's current GOING_UP wait began; a
   cancelled wait (entry 4) does not count, and the new wait starts at the poll that sees carrier again. Only
   waiting-links-reuse relies on entry 16, and there each modem waits once (from 1100 and 1200).
3. A link in GOING_UP while no link is active. Entry 15 covers a poll that sees carrier back while no link is
   active, entry 16 covers the moment the last active link is lost. Reading: under entries 6, 15 and 16 this
   state cannot arise (a waiting link is taken at once when the last active link goes, and a link seen back with
   no active link is taken at once), so no rule was needed. The helper reports the state if it occurs; it does
   not occur in any scenario file.
4. "Carrier back" in entry 15 is read as a link whose view is DOWN seen with carrier at a poll.
5. "Expectations hold for every seed" (brief, tunnel-random-loss). A bound below the number of packets that can
   be lost cannot be shown for every seed without trying every seed, so the at-most value is the count of
   packets that draw (205 + 170) plus the losses that do not depend on the seed (25): 400. The timing
   expectations do not depend on the seed because random loss does not touch carrier (entries 10, 11).
6. "Bounces twice" (brief, bouncing-link). Reading: carrier comes up, drops, comes up, drops, and comes up to
   stay: two drops during the return, each seen by a poll, each shorter than the 300 ms updelay.
7. Meaning of "if the rule were ignored" in the contrast column. For R04 and R06: the full value in ms is waited
   from the poll that saw the change and the change happens at the first poll at or after that time. For R05
   and R16: a run with updelay 0. For R11: a non-primary link that returns while no link is active is not made
   active, the primary still is. For R12: the first enslave uses the first up link in declaration order. For
   R13: entry 15 is not applied and the link waits out updelay, then entry 14 (no active link) applies. For R14:
   entry 16 is not applied. For R17: silence is read by the monitor as carrier loss. For R18: the policy is
   stored only, as in the model before the extension.
8. Contrast per rule where the brief gives one per scenario. failback-always (R05, R07, R08) has failback-failure
   as its contrast, which fits R07 and R08. For R05 failback-failure says nothing about updelay, so the R05 row
   names a run of failback-always with updelay 0, in the same way the brief asks for bouncing-link. R01 and R03
   are also shown by tunnel-random-loss, which has no contrast; their rows name the contrast of their other
   scenario (monitoring-off, clean-failover).
9. failback-better-equal: the brief says the primary returns at the same speed and duplex as the active modem.
   Reading: `eth0` is declared `speed 50 duplex full` and keeps the label "wired uplink"; `cell0` and `cell1`
   keep their defaults.
10. Links outside the default set. silent-link and tunnel-random-loss declare only `cell0` and `cell1`, since
    the story is about the modems and 2 links are allowed. depot-boot declares `cell0`, `eth0`, `cell1` so that
    the primary is second. waiting-links-reuse declares both modems with carrier down at t=0.
11. Primary only where the rule needs it. clean-failover, monitoring-off, downdelay-wait, downdelay-rounding,
    waiting-links-reuse, silent-link and tunnel-random-loss have no `option primary`, so entry 20 applies and
    the first up link in declaration order is used. With `eth0` first, the outcome would be the same with a
    primary in all of them.
12. Defaults written out. `option miimon 100` and `probe every 10` are written in every file even where they are
    the defaults, and `option primary_reselect always` wherever a primary is set, so no figure depends on a
    reader knowing the defaults.
13. A carrier change at a poll millisecond (failback-always at 3000 and 4000). Entry 5 runs the injection
    before the poll, and the poll before the probe, so the 3000 poll already fails over and the packet at 3000
    is delivered on `cell0`. The second cable loss therefore costs no packet. This is a model choice (entry 5),
    not a HOWTO statement.
14. failback-trap-fixed and the brief's warning. Worked from the model: 5 packets lost in all (before the
    failover), 0 of them `NOT_PASSING`. With `miimon` 100 and a carrier return at time c, the first poll that
    sees it is at or after c, so an effective updelay of 600 always ends after a 500 ms warm-up in this model.
15. Entry 18 timing. "In the same injection phase" is read as: the choice is made when the `set` line runs,
    before any later injection, the poll and the probe of that millisecond. At 2550 there is no poll; the packet
    at 2550 goes on `eth0`.
16. Stories mention times and delays in ms and the word "poll"; this is story text only and no expectation names
    a poll or a timer.
