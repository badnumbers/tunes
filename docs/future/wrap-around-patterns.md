# Wrap-around patterns

This note records a discussion of future possible work. It is not a plan to implement.

A musical phrase can start near the end of a loop and continue past the loop point. In `how-to-wrap-around.scd`, `Seq().compose(\together, ...)` plays a 16-beat `Ppar`: `\mydrums` is 4 beats repeated 4 times, and `\bass` and `\jp` each last 16 beats. The phrase in question starts at the beginning of the final bar and continues for a beat over the beginning of the first bar.

The desired later behaviour is a parallel pattern that can delay one or more children, called delayed children here, and then finish while a delayed child is still playing. That child would continue across a loop of the parallel pattern, or over the next pattern if the parallel pattern sits in a sequence.

## How SuperCollider patterns keep time

A pattern is a stream of events. Time is the sum of `\delta` values. There is no loop length and no modular clock inside the pattern. `Ppar` and `Ptpar` merge children into one stream and end when the last child ends. If one child finishes early, a rest is inserted until the next event.

`Ptpar` starts each child after a beat offset. In a stream trace, a 16-beat bed with a 5-beat phrase delayed by 12 beats started the phrase at beat 12 and ended at beat 17. Repeating that `Ptpar` made each cycle 17 beats, so the second cycle started at beat 17. `Seq().play(..., loop: true)` has the same lifetime: `Pspawner` embeds the composition again only after the previous embedding has finished.

A negative `Ptpar` offset starts the child immediately. It does not pull events from before beat 0. A leading rest, and `Pspawner`'s `par(pattern, delta)`, are the same linear delay.

`Pseq`'s `offset` rotates list items. `Pwrap` wraps numbers into a numeric range. `\timingOffset` and `Quant` shift start or sounding time. `Pdrop` skips events. A long `\legato` can keep a note sounding past the next onset, and past the end of the stream. Those mechanisms change values, start time, or sustain. They do not fold later onsets onto the next cycle.

`Pfindur` and `Psync` can stop a delayed phrase at the loop length. In the same trace, `Pfindur(16, ...)` played the last-bar notes and dropped the overflow note at beat 16. `Pfindur` shortens the last event's `\delta`.

## Ways to make a wrap audible with existing patterns

Delay the phrase with `Ptpar` and let the composition grow. The phrase plays as performed, and a single play stops when the delayed child finishes. The overflow happens after the other parts have ended.

Delay the phrase, then cut at the loop length with `Pfindur` or `Psync`. The overflow onsets are dropped.

Fold the overflow onto the start of the same cycle: leftover notes at time 0, a rest, then the last-bar notes. The `Ppar` keeps the loop length. Looping sounds continuous from the second cycle onward. A single play starts with the leftover notes and stops at the loop end.

Loop the children independently, so the bed can restart while the delayed phrase is still playing. That keeps a fixed cycle, and the `inf` children never end.

Play a longer first pass, then loop a folded form. That is arrangement with `Pseq` and `Ppar`.

For a single play, `Ppar` and `Ptpar` stop when the last child has finished, including that child's final `\delta`. Held notes can still sound after the stream ends. `Seq().play` keeps the clock until those note-offs.

## Recording and writing in this project

On a used piano roll, recording onsets follow the looping playhead, and a held note may extend past the loop end. `WriteCommand` keeps notes whose start is inside the loop and whose stop is at or before the loop end. A take recorded that way is written as a linear pattern over the loop length, with wrapped onsets already sitting at the start. A note that crosses the loop end is left out of that written pattern.

`Seq().compose` stores the pattern it is given. The Arranger draws `Ppar` and `Ptpar` as stacked children. Playback still follows the pattern's own length.

## A parallel pattern that can finish early

The later requirement is a construct with `Ptpar`-like syntax, called `Poffsetpar` in the discussion:

```supercollider
Poffsetpar([
	0, pattern1,
	0, pattern2,
	12, pattern3
])
```

`pattern1` and `pattern2` run in parallel. At beat 12, `pattern3` is triggered once. `pattern3` continues until it finishes, including across a loop of this pattern, or over the next pattern in a sequence. `Poffsetpar` is finished even if `pattern3` is still running. The delayed child behaves as if it had been triggered outside the parent.

That behaviour is possible if the delayed child is started as its own player on the same clock. An embedded child cannot outlive the parent stream, because `Ppar`, `Ptpar`, and `Pspawner` all merge children into that stream and wait for the last child event. `Ptpar` is built to keep every child inside the parent until that child ends. `Pspawner` has the same lifetime: `par` starts a child, and the `Pspawner` still waits for it.

The workable shape is:

- Embed the undelayed children in the parent stream, as `Ptpar` does.
- At the delayed child's start beat, start that child with something equivalent to `pattern.play(thisThread.clock)`.
- Return from `embedInStream` when the undelayed children have finished.

From that point the delayed child is a separate `EventStreamPlayer` on the same `TempoClock`. A surrounding `Pseq` can start the next pattern, and looping play can start the next cycle, while the delayed child keeps going. SuperCollider already allows several players on one clock.

## What this sequencer would also have to do

`Seq().play` owns one `EventStreamPlayer`. When that stream ends, the `Pfset` cleanup marks playback finished and can release the shared clock. `releasePlaybackClock` stops the clock once nothing holds it. A detached child scheduled on that clock would be cut off unless playback stays alive until the detached child has finished.

`Seq().stop` stops that one player, releases sounding notes, and releases the clock. A detached player would also need to be stopped. Stopping the clock clears what is scheduled there, and that stop ends every player on the clock.

A MIDI leaf reached through `Seq().pat` is wrapped when it is embedded. A detached `SeqPat` would still go through that wrap if it is played as itself, so routing can stay intact. `PatternStructure` currently knows `Ppar` and `Ptpar`. A new class would need its own Arranger display rule if compositions should show it.

The musical behaviour is possible. The parent pattern can finish while the delayed child continues, including across a loop or into the next pattern in a sequence, by starting the delayed child outside the parent stream. Play, stop, and clock release would also have to treat that detached child as part of the same performance.
