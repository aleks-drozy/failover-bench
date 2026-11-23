# Model choices

Last updated: 2026-11-23

The bonding model follows the rules in `rules/RULES.csv`, which restate the Linux Ethernet Bonding Driver HOWTO
(as read on 2026-11-22) in this repo's own words. Where the HOWTO does not say exactly what happens, the model
has to choose. Every choice is listed here. None of them is attributed to the HOWTO, and a Linux kernel may
behave differently.

Terms used below:

- Carrier: whether a link reports a connection. Scenario injections set it.
- Monitor view: what the MII monitor believes about a link. `UP` (enabled), `GOING_DOWN` (carrier loss seen,
  waiting out `downdelay`, still enabled), `DOWN` (disabled) or `GOING_UP` (carrier seen again, waiting out
  `updelay`, still disabled).
- Up link: a link whose monitor view is `UP`. A link in `GOING_DOWN` is still enabled, and stays active if it is
  the active link, but it is not picked as a new active link.
- Active link: the one link that carries the probe traffic, or none.
- Declaration order: the order of the `link` lines in the scenario file.
- Primary: the link named by `option primary`, if any (entry 20 covers a scenario with none).

## 1. Model choice, not stated in the HOWTO: when the monitor polls

MII polls happen at every positive multiple of `miimon` from t=0: at `miimon`, `2*miimon`, and so on, up to and
including `duration`. There is no poll at t=0. A poll reads each link's carrier as it is at that millisecond,
after that millisecond's injections (entry 5). So a carrier change is detected at the first poll at or after
it, and a change that is undone before the next poll is not seen at all.

## 2. Model choice, not stated in the HOWTO: effective delays

The effective `downdelay` and `updelay` are `floor(value / miimon) * miimon` (rules R04 and R06). With `miimon`
100, a `downdelay` of 250 acts as 200 and an `updelay` of 90 acts as 0. With `miimon` 0 both are unused. No
warning is printed. When the timeline mentions the rounding it calls it a "model note".

## 3. Model choice, not stated in the HOWTO: the downdelay wait

`downdelay` counts from the poll that first sees carrier gone; the view becomes `GOING_DOWN`. The link is
disabled (`DOWN`) at the poll at that time plus the effective `downdelay`, if that poll still sees carrier gone.
If a later poll, up to and including that one, sees carrier back, the view returns to `UP` and nothing else
changes, unless there is no active link at that moment: then entry 15 applies, and the link is enabled and made
active (rule R11). That case arises when the active link is disabled while every other link is waiting out
`downdelay`. With an effective `downdelay` of 0 the link is disabled at the poll that first sees carrier gone. While
a link waits in `GOING_DOWN` it stays enabled; if it is the active link it stays active, and its packets are
lost with reason `CARRIER_DOWN`.

## 4. Model choice, not stated in the HOWTO: the updelay wait

`updelay` counts from the first poll that sees carrier back; the view becomes `GOING_UP`. The link is enabled
(`UP`) at the poll at that time plus the effective `updelay`, if that poll still sees carrier. If a later poll,
up to and including that one, sees carrier gone, the wait is cancelled and the view returns to `DOWN`; a later
return of carrier starts a new wait. With an effective `updelay` of 0 the link is enabled at the poll that first
sees carrier back. Entries 15 and 16 (rules R13 and R14) override this when no link is active.

## 5. Model choice, not stated in the HOWTO: order within one millisecond

At any one millisecond: first the scenario's injections in file order, then the MII poll, then the probe packet.
Within one of those phases, events run in the order they were scheduled. At t=0 the initial enslave (entry 8)
comes before everything else.

## 6. Model choice, not stated in the HOWTO: the choice when the active link is disabled

When the active link is disabled, the new active link is the primary if it is up, else the first up link in
declaration order. If no link is up, entry 16 applies; if no link is waiting out `updelay` either, there is no
active link. Disabling a link that is not the active link changes nothing else.

## 7. Model choice, not stated in the HOWTO: "better" (rule R09)

A returning primary is better than the active link when its speed is higher, or when the speeds are equal and
the primary is full duplex while the active link is half duplex. Anything else is not better, and the active
link stays.

## 8. Model choice, not stated in the HOWTO: the initial enslave at t=0

At t=0, before any injection: a link declared with carrier up (the default) starts with view `UP`, a link
declared with carrier down starts with view `DOWN`, and no wait is in progress. The primary is made active if it
is up (R12), else the first up link in declaration order, else none. This first choice is not a link change
(entry 12). A primary declared with carrier down is therefore not made active at t=0. When it comes back it is
enabled like any other link (entry 14), so under `failure` it is not used while another link is active. The
model does not read rule R12 as forcing the primary in on its first return.

## 9. Model choice, not stated in the HOWTO: warm-up and silence

`carrier-up <link> warmup <ms>` sets carrier at once, but the link passes nothing until the warm-up ends: it
passes from the injection time plus the warm-up, that millisecond included. `carrier-up` with no warm-up passes
from the injection time. `silent <link> on` leaves carrier as it is, and the link passes nothing until
`silent <link> off`. Silence and carrier are separate: a carrier change does not end silence. An injection that
sets carrier to the state the link already has changes nothing, its warm-up included. Each `carrier-up` that
does change carrier sets a new passing time.

## 10. Model choice, not stated in the HOWTO: the probe

One packet is sent every `probe` ms from t=0 up to, not including, `duration`. A packet is delivered when the
active link has carrier, is not in warm-up, is not silent, and is not hit by random loss. Otherwise it is lost
with one reason, checked in this order: `NO_ACTIVE_LINK`, `CARRIER_DOWN`, `NOT_PASSING` (warm-up or silence),
`RANDOM_LOSS`.

## 11. Model choice, not stated in the HOWTO: random loss

There is one `java.util.Random(seed)` per run. Each link has a loss percent, 0 until a `loss` injection sets it.
A packet that passes the first three checks of entry 10, on an active link whose loss percent is above 0,
draws one `nextDouble()`; it is lost with reason `RANDOM_LOSS` when that value times 100 is below the percent.
Draws are made in packet order, and nothing else draws from the generator.

## 12. Model choice, not stated in the HOWTO: what counts as a link change

A link change is every change of the active link after the initial enslave, including a change to none and a
change from none. Two changes in the same millisecond count as two.

## 13. Model choice, not stated in the HOWTO: links within one poll

Within one poll the monitor examines the links one at a time in declaration order. Each link's view change, and
any change of the active link it causes, takes effect before the next link is examined.

## 14. Model choice, not stated in the HOWTO: the choice when a link is enabled

When a link is enabled (its `updelay` wait ends, or at once with an effective `updelay` of 0): if there is no
active link, it becomes active (R11). Otherwise, if it is the primary, `always` makes it active (R08), `better`
makes it active only if it is better than the active link (entry 7, R09), and `failure` leaves the active link
as it is (R10). Enabling a link that is not the primary changes nothing else.

## 15. Model choice, not stated in the HOWTO: carrier back while no link is active (rule R13)

When a poll sees a link's carrier back while there is no active link, the link is enabled at that poll and made
active, whatever its `updelay`.

## 16. Model choice, not stated in the HOWTO: links waiting when the active link is lost (rule R14)

When the active link is disabled and no other link is up, the link in `GOING_UP` that started waiting earliest
is enabled at once and made active, whatever is left of its `updelay`. Only a link that still has carrier at that
moment counts as waiting: a link in `GOING_UP` whose carrier has gone again, and which the poll has not reached
yet (entry 13), would have its wait cancelled by that poll (entry 4), so it is passed over. Equal start times go to declaration
order. Any other waiting links keep waiting.

## 17. Model choice, not stated in the HOWTO: monitoring off (rule R02)

With `miimon` 0 there are no polls. The views never change after t=0, and the active link chosen at t=0 stays
for the whole run, whatever happens to carrier.

## 18. Model choice, not stated in the HOWTO: a policy change at run time (rule R18, pending)

`set primary_reselect <value>` is allowed only in `scenarios/pending/`. It changes the policy at its
millisecond. Rule R18 says the bond then picks its best link at once under the new policy. The model reads this
as: in the same injection phase, if there is no active link, entry 6 applies; otherwise, if the primary is up
and is not the active link, `always` makes it active, `better` makes it active only if it is better (entry 7),
and `failure` changes nothing. This immediate choice is the hand-written extension and is not built yet; until
it is, the model only stores the new policy.

## 19. Model choice, not stated in the HOWTO: the length of a run

A run covers t=0 to `duration`, both included: injections and polls at `duration` happen, and packets stop
before it (entry 10). `expect active <link> at <ms>` reads the active link after everything at that
millisecond.

## 20. Model choice, not stated in the HOWTO: no primary

Without `option primary` there is no primary. Entries 6 and 8 then use the first up link in declaration order,
and `primary_reselect` has no effect.
