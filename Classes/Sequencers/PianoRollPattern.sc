PianoRollPattern {
	var prDuration;
	var prNotes;
	var prStructure;

	duration {
		^prDuration;
	}

	*from {
		|pattern|
		var built;
		if (ViewablePattern.isViewablePattern(pattern).not, { ^nil });
		built = this.prBuild(pattern);
		^this.new(built[\duration], built[\notes], built[\structure]);
	}

	init {
		|duration, notes, structure|
		prDuration = duration;
		prNotes = notes;
		prStructure = structure;
	}

	*new {
		|duration, notes, structure|
		Validator.validateMethodParameterType(duration, SimpleNumber, "duration", "PianoRollPattern", "new");
		Validator.validateMethodParameterType(notes, Array, "notes", "PianoRollPattern", "new");
		Validator.validateMethodParameterType(structure, Event, "structure", "PianoRollPattern", "new", allowNil: true);
		notes.do({
			|note|
			Validator.validateMethodParameterType(note, Event, "notes", "PianoRollPattern", "new");
		});
		^super.new.init(duration, notes, structure);
	}

	notes {
		^prNotes;
	}

	structure {
		^prStructure;
	}

	*prBuild {
		|pattern|
		var node, prands;
		prands = List.new;
		this.prCollectPrands(pattern, prands);
		node = this.prBuildNode(pattern, 1, prands);
		^(
			duration: node[\duration],
			notes: this.prFlattenShowing(node, 0),
			structure: node
		);
	}

	*prChordValue {
		|streams, key, index, chordIndex, default|
		var item;
		if (streams[key].isNil, { ^default });
		item = this.prValueAt(streams[key], index);
		if (item.isKindOf(Array), { ^item[chordIndex] });
		^item;
	}

	*prEmit {
		|streams, index, time, stepLength, partNumber|
		var notes, pitches;
		notes = List.new;
		pitches = this.prPitches(streams, index);
		pitches.do({
			|pitch, chordIndex|
			var amp, eventKeys, legato, notePart, stop;
			if (pitch.isRest.not, {
				amp = this.prChordValue(streams, \amp, index, chordIndex, 0.5);
				legato = this.prChordValue(streams, \legato, index, chordIndex, 0.8);
				notePart = partNumber;
				if (streams[\part].notNil, {
					notePart = this.prChordValue(streams, \part, index, chordIndex, partNumber);
				});
				amp = amp.clip(0, 1);
				stop = time + (legato * stepLength);
				eventKeys = Event.new;
				streams.keysValuesDo({
					|key, stored|
					var chosen, raw;
					if ([\dur, \stretch, \legato, \amp, \midinote, \part].includes(key).not, {
						raw = this.prValueAt(stored, index);
						chosen = if (raw.isKindOf(Array), { raw[chordIndex] }, { raw });
						if (chosen.isRest.not, { eventKeys[key] = chosen });
					});
				});
				notes.add((
					startTime: time,
					stopTime: stop,
					noteNumber: pitch.round.asInteger.clip(0, 127),
					velocity: amp.linlin(0, 1, 0, 127).round.asInteger,
					partNumber: notePart,
					amp: amp,
					legato: legato,
					eventKeys: eventKeys
				));
			});
		});
		^(notes.asArray);
	}

	*prFiniteLength {
		|streams|
		var finite;
		finite = nil;
		streams.keysValuesDo({
			|key, value|
			var length;
			if (value.class == Pseq and: { value.repeats != inf }, {
				length = value.list.size * value.repeats;
				if (finite.isNil or: { length < finite }, { finite = length });
			});
		});
		^finite;
	}

	*prNotesForPbind {
		|pattern, partNumber|
		var duration, finite, notes, streams, time;
		streams = this.prStreams(pattern);
		finite = this.prFiniteLength(streams);
		notes = List.new;
		time = 0;
		duration = 0;
		finite.do({
			|index|
			var stepDur, stepLength, stepStretch;
			stepDur = if (streams[\dur].isNil, { 1 }, { this.prValueAt(streams[\dur], index) });
			stepStretch = if (streams[\stretch].isNil, { 1 }, { this.prValueAt(streams[\stretch], index) });
			stepLength = stepDur * stepStretch;
			if (this.prStepIsRest(streams, index).not, {
				this.prEmit(streams, index, time, stepLength, partNumber).do({
					|note|
					notes.add(note);
				});
			});
			time = time + stepLength;
		});
		duration = time;
		^(notes: notes.asArray, duration: duration);
	}

	*prPitches {
		|streams, index|
		var event, raw, resolved;
		if (streams[\midinote].notNil, {
			raw = this.prValueAt(streams[\midinote], index);
			if (raw.isKindOf(Array), { ^raw });
			^[raw];
		});
		event = Event.default;
		streams.keysValuesDo({
			|key, stored|
			if ([\dur, \stretch, \legato, \amp, \part].includes(key).not, {
				event[key] = this.prValueAt(stored, index);
			});
		});
		resolved = event.use { ~midinote.value };
		if (resolved.isKindOf(Array), { ^resolved });
		^[resolved];
	}

	*prStepIsRest {
		|streams, index|
		var midinote, rest;
		rest = false;
		streams.keysValuesDo({
			|key, stored|
			var item;
			item = this.prValueAt(stored, index);
			if (item.isRest, { rest = true });
		});
		if (rest, { ^true });
		midinote = nil;
		if (streams[\midinote].notNil, {
			midinote = this.prValueAt(streams[\midinote], index);
		});
		if (midinote.isNil and: { streams[\note].notNil }, {
			midinote = this.prValueAt(streams[\note], index);
		});
		if (midinote.isNil and: { streams[\degree].notNil }, {
			midinote = this.prValueAt(streams[\degree], index);
		});
		if (midinote.isKindOf(Array) and: { midinote.every({ |element| element.isRest }) }, { ^true });
		^false;
	}

	*prStreams {
		|pattern|
		var i, pairs, streams;
		streams = Dictionary.new;
		pairs = pattern.patternpairs;
		i = 0;
		while { i < pairs.size } {
			streams[pairs[i]] = pairs[i + 1];
			i = i + 2;
		};
		^streams;
	}

	*prValueAt {
		|value, index|
		if (value.class == Pseq, {
			^(value.list.wrapAt(index + value.offset));
		});
		^value;
	}

	*prBuildNode {
		|pattern, partNumber, prands|
		if (pattern.class == Pbind, {
			^this.prSpanFromPbind(pattern, partNumber);
		});
		if (pattern.class == Ppar, {
			^this.prSpanFromPpar(pattern);
		});
		if (pattern.class == Pseq, {
			^this.prSpanFromPseq(pattern, partNumber, prands);
		});
		^this.prChoiceFromPrand(pattern, partNumber, prands);
	}

	*prChoiceFromPrand {
		|pattern, partNumber, prands|
		var children, choice, duration, options;
		options = pattern.list.collect({ |child| this.prBuildNode(child, partNumber, prands) });
		duration = options[0][\duration];
		choice = (
			kind: \choice,
			duration: duration,
			options: options,
			sourceIndex: prands.indexOf(pattern),
			sourceCount: prands.size
		);
		if (pattern.repeats == 1, { ^choice });
		children = List.new;
		pattern.repeats.do({
			|index|
			children.add((at: duration * index, choice: choice));
		});
		^(kind: \span, duration: duration * pattern.repeats, notes: [], children: children.asArray);
	}

	// Lists each Prand once, in the order the source text names them.
	*prCollectPrands {
		|pattern, prands|
		if (pattern.isKindOf(ListPattern).not, { ^this });
		if (pattern.class == Prand, {
			if (prands.includes(pattern), { ^this });
			prands.add(pattern);
		});
		pattern.list.do({ |child| this.prCollectPrands(child, prands) });
	}

	*prFlattenShowing {
		|node, offset|
		var notes;
		notes = List.new;
		if (node[\kind] == \choice, {
			^this.prFlattenShowing(node[\options][0], offset);
		});
		node[\notes].do({ |note| notes.add(this.prShiftNote(note, offset)) });
		node[\children].do({
			|child|
			this.prFlattenShowing(child[\choice], offset + child[\at]).do({ |note| notes.add(note) });
		});
		^notes.asArray;
	}

	*prShiftNote {
		|note, delta|
		var shifted;
		if (delta == 0, { ^note });
		shifted = note.copy;
		shifted[\startTime] = note[\startTime] + delta;
		shifted[\stopTime] = note[\stopTime] + delta;
		^shifted;
	}

	*prSpanFromPbind {
		|pattern, partNumber|
		var built;
		built = this.prNotesForPbind(pattern, partNumber);
		^(kind: \span, duration: built[\duration], notes: built[\notes], children: []);
	}

	*prSpanFromPpar {
		|pattern|
		var duration, notes;
		notes = List.new;
		duration = 0;
		pattern.list.do({
			|child, index|
			var result;
			result = this.prNotesForPbind(child, index + 1);
			result[\notes].do({ |note| notes.add(note) });
			duration = max(duration, result[\duration]);
		});
		^(kind: \span, duration: duration, notes: notes.asArray, children: []);
	}

	*prSpanFromPseq {
		|pattern, partNumber, prands|
		var children, cursor, notes;
		children = List.new;
		notes = List.new;
		cursor = 0;
		pattern.repeats.do({
			pattern.list.do({
				|child|
				var built;
				built = this.prBuildNode(child, partNumber, prands);
				if (built[\kind] == \choice, {
					children.add((at: cursor, choice: built));
				}, {
					built[\notes].do({ |note| notes.add(this.prShiftNote(note, cursor)) });
					built[\children].do({
						|item|
						children.add((at: cursor + item[\at], choice: item[\choice]));
					});
				});
				cursor = cursor + built[\duration];
			});
		});
		^(kind: \span, duration: cursor, notes: notes.asArray, children: children.asArray);
	}
}
