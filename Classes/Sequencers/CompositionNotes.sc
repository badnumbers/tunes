CompositionNotes {
	var prDuration;
	var prNotes;

	duration {
		^prDuration;
	}

	*from {
		|sequencer, id|
		var idPath, result, sequence;
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "CompositionNotes", "from");
		Validator.validateMethodParameterType(id, Symbol, "id", "CompositionNotes", "from");
		sequence = sequencer.prSequenceAt(id);
		if (sequence.isNil, {
			^this.prRefuse(format("The sequence % was not found, so it can't be stepped.", id));
		});
		idPath = IdentitySet.new;
		if (sequence.type == \midi, {
			if (this.prIsDrumLeaf(sequencer, id), {
				^this.prRefuse(format("The sequence % is a drum-machine sequence, so it can't be stepped.", id));
			});
			result = this.prMidiLeaf(sequencer, id, 0);
		}, {
			if (sequence.type != \composition, {
				^this.prRefuse(format("The sequence % is not a MIDI sequence or a composition, so it can't be stepped.", id));
			});
			idPath.add(id);
			result = this.prWalk(sequence.pattern, sequencer, idPath, 0);
		});
		if (result.isNil, { ^nil });
		^this.new(result[\duration], result[\notes]);
	}

	init {
		|duration, notes|
		prDuration = duration;
		prNotes = notes;
	}

	*new {
		|duration, notes|
		Validator.validateMethodParameterType(duration, SimpleNumber, "duration", "CompositionNotes", "new");
		Validator.validateMethodParameterType(notes, Array, "notes", "CompositionNotes", "new");
		if (duration < 0, {
			Error(format("The duration parameter provided to CompositionNotes.new must not be less than 0. The value % was provided.", duration)).throw;
		});
		notes.do({
			|note|
			Validator.validateMethodParameterType(note, Event, "notes", "CompositionNotes", "new");
			Validator.validateMethodParameterType(note[\playableNote], PlayableNote, "playableNote", "CompositionNotes", "new");
			Validator.validateMethodParameterType(note[\midiChannel], Integer, "midiChannel", "CompositionNotes", "new");
		});
		^super.new.init(duration, notes);
	}

	notes {
		^prNotes;
	}

	*prMidiLeaf {
		|sequencer, id, offset|
		var channel, notes, placed, refusal, sequence;
		sequence = sequencer.prSequenceAt(id);
		if (sequence.isNil, {
			^this.prRefuse(format("The sequence % was not found, so it can't be stepped.", id));
		});
		if (sequence.type != \midi, {
			^this.prRefuse(format("The sequence % is not a MIDI leaf, so it can't be stepped.", id));
		});
		refusal = ViewablePattern.refusal(sequence);
		if (refusal == \infinite, {
			^this.prRefuse(format("The sequence % does not end, so it can't be stepped.", id));
		});
		if (refusal.notNil, {
			^this.prRefuse(format("The sequence % is not a viewable MIDI pattern, so it can't be stepped.", id));
		});
		placed = PianoRollPattern.from(sequence.pattern);
		if (placed.isNil, {
			^this.prRefuse(format("The sequence % could not be expanded into notes, so it can't be stepped.", id));
		});
		channel = sequencer.midiChannelFor(id);
		if (channel.isNil, {
			^this.prRefuse(format("The sequence % has no MIDI channel, so it can't be stepped.", id));
		});
		notes = placed.notes.collect({
			|note|
			this.prPlacedNote(note, offset, channel, id);
		});
		^(duration: placed.duration, notes: notes);
	}

	*prPlacedNote {
		|note, offset, channel, sequenceId|
		var playableNote;
		playableNote = PlayableNote(
			note[\startTime] + offset,
			note[\noteNumber],
			note[\velocity]
		).stopTime_(note[\stopTime] + offset).partNumber_(note[\partNumber]);
		^(
			midiChannel: channel,
			noteNumber: playableNote.noteNumber,
			originalStartTime: playableNote.startTime,
			originalStopTime: playableNote.stopTime,
			partNumber: playableNote.partNumber,
			playableNote: playableNote,
			sequenceId: sequenceId,
			startTime: playableNote.startTime,
			stopTime: playableNote.stopTime,
			velocity: playableNote.velocity
		);
	}

	*prRefuse {
		|message|
		message.warn;
		^nil;
	}

	*prWalk {
		|pattern, sequencer, idPath, offset|
		var childResult, cursor, duration, id, inner, notes, repeats, sequence;
		if (pattern.isKindOf(SeqPat), {
			id = pattern.id;
			if (idPath.includes(id), {
				^this.prRefuse(format("The sequence % contains itself, so it can't be stepped.", id));
			});
			sequence = sequencer.prSequenceAt(id);
			if (sequence.isNil, {
				^this.prRefuse(format("The sequence % was not found, so it can't be stepped.", id));
			});
			if (sequence.type == \composition, {
				idPath.add(id);
				inner = this.prWalk(sequence.pattern, sequencer, idPath, offset);
				idPath.remove(id);
				^inner;
			});
			if (this.prIsDrumLeaf(sequencer, id), {
				^this.prDrumLeaf(sequencer, id);
			});
			^this.prMidiLeaf(sequencer, id, offset);
		});
		if (pattern.isKindOf(Ppar), {
			notes = List.new;
			duration = 0;
			pattern.list.do({
				|child|
				childResult = this.prWalk(child, sequencer, idPath, offset);
				if (childResult.isNil, { ^nil });
				childResult[\notes].do({ |note| notes.add(note) });
				duration = max(duration, childResult[\duration]);
			});
			^(duration: duration, notes: notes.asArray);
		});
		if (pattern.isKindOf(Pseq), {
			repeats = pattern.repeats;
			if (repeats == inf, {
				^this.prRefuse("This composition does not end, so it can't be stepped.");
			});
			if (repeats.isKindOf(Integer).not or: { repeats < 1 }, {
				^this.prRefuse("This composition is not a finite Pseq, Ppar, or named sequence, so it can't be stepped.");
			});
			if (pattern.list.size == 0, {
				^this.prRefuse("This composition is not a finite Pseq, Ppar, or named sequence, so it can't be stepped.");
			});
			notes = List.new;
			cursor = offset;
			repeats.do({
				pattern.list.do({
					|child|
					childResult = this.prWalk(child, sequencer, idPath, cursor);
					if (childResult.isNil, { ^nil });
					childResult[\notes].do({ |note| notes.add(note) });
					cursor = cursor + childResult[\duration];
				});
			});
			^(duration: cursor - offset, notes: notes.asArray);
		});
		^this.prRefuse("This composition is not a finite Pseq, Ppar, or named sequence, so it can't be stepped.");
	}

	*prDrumLeaf {
		|sequencer, id|
		var duration, placed, refusal, sequence, synthClass;
		sequence = sequencer.prSequenceAt(id);
		if (sequence.isNil, {
			^this.prRefuse(format("The sequence % was not found, so it can't be stepped.", id));
		});
		refusal = ViewablePattern.refusal(sequence);
		if (refusal == \infinite, {
			^this.prRefuse(format("The sequence % does not end, so it can't be stepped.", id));
		});
		placed = PianoRollPattern.from(sequence.pattern);
		if (placed.notNil, {
			^(duration: placed.duration, notes: []);
		});
		synthClass = sequencer.synthesizerClassFor(id);
		if (synthClass.notNil, {
			placed = DrumPattern.from(sequence.pattern, synthClass.drumMappings);
			if (placed.notNil, {
				^(duration: placed.duration, notes: []);
			});
		});
		duration = this.prStreamDuration(sequence.pattern);
		if (duration.isNil or: { duration == inf }, {
			^this.prRefuse(format("The sequence % does not end, so it can't be stepped.", id));
		});
		^(duration: duration, notes: []);
	}

	*prStreamDuration {
		|pattern|
		var count, delta, duration, event, stream;
		stream = pattern.asStream;
		duration = 0;
		count = 0;
		while ({
			event = stream.next(Event.default);
			event.notNil and: { count < 10000 }
		}, {
			delta = event.use({ ~delta });
			if (delta.isNil, { delta = event.use({ ~dur }) ? 0 });
			duration = duration + delta;
			count = count + 1;
		});
		if (event.notNil, { ^inf });
		^duration;
	}

	*prIsDrumLeaf {
		|sequencer, id|
		var synthClass;
		synthClass = sequencer.synthesizerClassFor(id);
		^(synthClass.notNil and: { synthClass.isDrumMachine });
	}
}
