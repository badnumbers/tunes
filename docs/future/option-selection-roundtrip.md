# Option selection across load and write

This note records a discussion of future possible work. It is not a plan to implement.

The piano roll and drum programmer treat a **choice** as a beat span of two or more **options**. Playback and editing use the option that is showing. How one option is picked lives only in the written pattern. Today `WriteCommand` always writes that pick as `Prand`, and load accepts only `Prand`. A hand-edited `Pswitch`, `Pwrand`, or similar wrapper is lost if the pattern is opened and written again.

The document remains the saved record. Write regenerates the whole `Seq().addMidiSequence` call from the editor tree. Preservation therefore has to live on each choice for the life of the editor session.

## Approach

Load uses a **closed list of extraction shapes**: classes whose option subpatterns the loader knows how to find. For each such class, load pulls the options out, expands them as it already expands `Prand` options, and keeps the wrapper. It does not interpret or check the selection rule.

Write regenerates each option body from the editor notes, as it does now, puts those bodies back into the same slots, and prints the stored wrapper with its non-option arguments.

A choice created in the editor has no loaded wrapper. It still writes as `Prand`.

## Extraction shapes

Load has to know where the children sit. That knowledge is a closed list, because a pattern whose children the loader cannot find is refused.

The useful split is:

- **Closed** on where the option subpatterns live
- **Open** on how one of them is chosen, and on the extra arguments that drive that choice

`Pseq` and `Ppar` are already claimed for concatenation and parallel parts. After those, and after `Pbind`, a recognised choice class yields its options from a known slot:

- `Prand`, `Pxrand`, `Pwrand`, `Pshuf`: options in `list`
- `Pswitch`: options in `list`, even though `Pswitch` is not a `ListPattern`
- `Pif`, if it is added to the list: options in `iftrue` and `iffalse`

`Pswitch([option1, option2], which)` is acceptable to this loader. The options are the first argument. `which` can stay unread.

Being a `ListPattern` is not enough on its own. `Ppar` and `Pseq` are list patterns with other meanings, and classes such as `Ptuple` and `Pslide` keep children in `list` without treating them as alternatives.

Equal option duration and a finite phrase remain editor constraints. A choice is one span. Those checks are about length and layout. They do not require understanding `Pwrand` weights or a `Pswitch` index pattern.

## What is stored on the choice

Each loaded choice keeps an opaque recipe:

- the wrapper class
- `storeArgs`, with the option slots left empty
- the expanded options

`Pwrand.storeArgs` is `[list, weights, repeats]`. `Pswitch.storeArgs` is `[list, which]`. `Pif.storeArgs` is `[condition, iftrue, iffalse, default]`. Write fills the option slots and prints the class with the stored arguments.

The recipe belongs on the choice, including nested choices. Writing under a new sequence name still keeps the wrapper. A choice the loop cuts can keep the same wrapper over the clipped options.

## What survives writeback

Writeback uses SuperCollider's `storeOn` / `asCompileString` for the opaque arguments. That path prints compileable pattern objects, including infix sugar.

These survive:

- `Pkey(\embedCount)`
- constants, arrays, and ordinary patterns such as `Pseq([0, 1, 0], 4)`
- pattern expressions such as `(Pkey(\embedCount) % 4) == 3`
- wrapper classes whose decision is the class itself: `Pswitch`, `Pif`, `Pwrand`

`(Pkey(\embedCount) % 4) == 3` is a tree of `Pbinop` objects. `Pbinop.storeOn` writes the operators back as infix, with parentheses. The written text stays sugary. Small spelling changes are normal: `\embedCount` may print as `'embedCount'`.

These do not survive as source:

- `Pfunc({ |ev| ... })`
- `Pcollect` or any other pattern that stores a `Function`

After evaluation, a `Function` no longer holds the text that created it. A custom pattern helps only when its constructor arguments are compileable values, such as a key name and a repeat count. A wrapper that still stores a `Function` has the same writeback limit as `Pfunc`. `Pkey` already covers "read this key from the event."

`Pswitch` reads `which` on the event that enters the `Pswitch`. For a MIDI sequence, `Sequencer` applies pre-keys first, so those keys are present. Keys that exist only inside an option `Pbind` are not. A key such as `\embedCount` is present only if something puts it on the event before the choice runs.

## Exposing the embed count with `Pseqc`

A fill on every fourth play of a bar needs the play number of the repeating pattern that embeds that bar. `Pseq` already has that number: `embedInStream` loops `repeats` times and keeps the pass index in a local variable. The child never sees it.

`Pseqc` would be a `Pseq` that publishes that index as `\embedCount`. The first pass writes `0`, the second writes `1`, and so on. A composition can then repeat a named leaf and leave the choice inside the leaf:

```
Seq().compose(\section1, Ppar([
	Pseq([Seq().pat(\horses)], 8),
	Pseqc([Seq().pat(\drums)], 32)
]));
```

`SeqPat` forwards the incoming event into the named sequence, so a count stamped by `Pseqc` reaches the drums leaf. Each `Pseqc` keeps its own count. A parallel `Pseq` of `\horses` has a separate pass index.

The player copies its proto event on every pull. A stamp made only when the child starts would be present on the first event of that play and absent on later pulls. A choice on the last two beats of the bar runs after those later pulls, so `\embedCount` has to be written on every event of the current pass.

`Pseq` hands each child the stream with `embedInStream`, then waits until that child ends. The yielded events go straight to the parent. SuperCollider's pattern guide already names the other path for a parent that must act on each child event: make a stream with `asStream` and pull it with `next`. `Pseqc` uses that path. On each pull it copies the incoming event, writes `\embedCount` for the current pass, and calls `next` with that copy. The child `Pbind` copies that input, so the key is present while the event is built.

That pull is already how several library classes stamp or read keys on every event.

`Psetpre` writes a key onto the event, then passes that event into the child:

```
evtStream = pattern.asStream;
loop {
	val = valStream.next(event);
	event = event.copy;
	filteredEvent = this.filterEvent(event, val);
	inevent = evtStream.next(filteredEvent);
	event = yield(inevent);
}
```

`Pfset` copies its stored values onto `inevent` before the same `next`:

```
stream = pattern.asStream;
loop {
	inevent.putAll(envir);
	event = stream.next(inevent);
	inevent = yield(event);
}
```

`Pset` and `Pbindf` pull the child first, then write keys on the event that came back. `Pset` is the after-the-child form of the same loop:

```
evtStream = pattern.asStream;
loop {
	inEvent = evtStream.next(event);
	val = valStream.next(inEvent);
	this.filterEvent(inEvent, val);
	event = inEvent.yield;
}
```

`Pbindf` does that for several keys, still with `eventStream.next(event)` on each pull. `Plambda` copies the incoming event, installs a nested scope, pulls with `stream.next(inval)`, then restores the outer scope on the yielded event. `Ppar` turns every child into a stream up front and calls `stream.next(inval)` whenever that child is due. `Pchain` likewise keeps one stream per chained pattern and pulls each of them with `next` for every event.

`Psetpre` and `Pfset` are the closest models for `Pseqc`: both put keys on the event that enters the child, and both do that on every pull. A choice inside that child then reads `\embedCount` from the same incoming event.

A choice over the last two beats can then pick with a compileable index pattern:

```
Pseq([
	firstTwoBeats,
	Pswitch(
		[normalLastTwo, fillLastTwo],
		(Pkey(\embedCount, 1) % 4) == 3
	)
])
```

`Pswitch` takes one value from `which` and embeds that option to its end. The comparison yields `false` or `true`, and `Pswitch` uses that as index `0` or `1`. Plays `0`, `1`, and `2` take the normal ending; play `3` takes the fill; the cycle then repeats. That `which` pattern is the `Pbinop` tree this note already treats as writable.

`Pswitch` has no `repeats` argument. It keeps asking `which` for another index, and embedding another option, until `which` returns `nil`. `Pkey`'s default `repeats` is `nil`, which makes that stream infinite for as long as the key is present. A `which` of `(Pkey(\embedCount) % 4) == 3` therefore never ends, the last-two-beats choice never finishes, and the bar never returns to the outer `Pseqc`. The second argument of `Pkey` is the yield count, so `Pkey(\embedCount, 1)` reads the count once and stops. `Pfin(1, (Pkey(\embedCount) % 4) == 3)` is the same limit written around the comparison. A choice that should pick one option per play needs that finite `which`.

`Pseqc.storeArgs` can stay `[list, repeats, offset]`, matching `Pseq`. The Arranger already draws a `ListPattern` as a row of children with the class name and the repeat count.

Two `Pseqc` wrappers on the same path would both write `\embedCount`, and the inner pass would replace the outer one. Nested counts would need distinct keys, or a stack of counts. A single repeating wrapper around the leaf that holds the choice is enough for the every-fourth-play fill.

## Editor behaviour that stays the same

The roll and drum programmer still show numbered options and play the option that is showing. The stored wrapper is write-time data. Adding an option in the editor changes the list and leaves extra arguments such as `weights` or `which` as they were. Repair of that mismatch stays a document edit, which matches the plan to change selection logic by hand.

## Out of scope for this note

Load-time validation of selection logic, and reporting a line number for a failed check, were set aside.
