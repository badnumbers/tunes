StepByStepPlayer {
	var prDuration = 0;
	var prHasStarted = false;
	var prMidiOut;
	var prNotes;
	var prPlayheadTime = 0;
	var prSounding;
	var prStepMode = \grid;
	var prStepSize = 0.25;

	duration {
		^prDuration;
	}

	duration_ {
		|newDuration|
		Validator.validateMethodParameterType(newDuration, SimpleNumber, "newDuration", "StepByStepPlayer", "duration_");
		if (newDuration < 0, {
			Error(format("The newDuration parameter provided to StepByStepPlayer.duration_ must not be less than 0. The value % was provided.", newDuration)).throw;
		});
		prDuration = newDuration;
	}

	init {
		|midiOut|
		if (midiOut.isNil, {
			prMidiOut = Setup.midi;
		}, {
			prMidiOut = midiOut;
		});
		prNotes = [];
		prSounding = List.new;
	}

	*new {
		|midiOut = nil|
		^super.new.init(midiOut);
	}

	notes {
		^prNotes;
	}

	notes_ {
		|newNotes|
		Validator.validateMethodParameterType(newNotes, Array, "newNotes", "StepByStepPlayer", "notes_");
		newNotes.do({
			|note, index|
			if (note.isKindOf(Event).not, {
				Error(format("Not all elements of the 'newNotes' parameter passed into StepByStepPlayer.notes_ were Events. Found an instance of % at index %.", note.class, index)).throw;
			});
			Validator.validateMethodParameterType(note[\playableNote], PlayableNote, "playableNote", "StepByStepPlayer", "notes_");
			Validator.validateMethodParameterType(note[\midiChannel], Integer, "midiChannel", "StepByStepPlayer", "notes_");
			if (note[\playableNote].isPlayable.not, {
				Error(format("The note at index % passed into StepByStepPlayer.notes_ has no stop time.", index)).throw;
			});
		});
		this.stop;
		prNotes = newNotes;
		prPlayheadTime = 0;
		prHasStarted = false;
	}

	isPlaying {
		^prHasStarted;
	}

	playheadTime {
		^prPlayheadTime;
	}

	prEventTimes {
		var times;
		times = Set.new;
		prNotes.do({
			|note|
			times.add(note[\playableNote].startTime);
		});
		^times.asArray.sort;
	}

	prFireHarmony {
		|beat|
		var keep;
		keep = List.new;
		prSounding.copy.do({
			|note|
			if (note[\playableNote].shouldBePlaying(beat), {
				keep.add(note);
			}, {
				this.prNoteOff(note);
			});
		});
		prSounding = keep;
		prNotes.do({
			|note|
			if (note[\playableNote].shouldBePlaying(beat) and: { this.prIsSounding(note).not }, {
				this.prNoteOn(note);
			});
		});
	}

	prFireOffs {
		|select|
		prSounding.copy.do({
			|note|
			if (select.value(note), {
				this.prNoteOff(note);
			});
		});
	}

	prFireOns {
		|select|
		prNotes.do({
			|note|
			if (select.value(note) and: { this.prIsSounding(note).not }, {
				this.prNoteOn(note);
			});
		});
	}

	prFireSlice {
		|sliceStart, sliceStop|
		var items;
		items = List.new;
		prNotes.do({
			|note, index|
			var playableNote;
			playableNote = note[\playableNote];
			if (playableNote.startsInSlice(sliceStart, sliceStop), {
				items.add((action: \start, index: index, note: note, time: playableNote.startTime));
			});
			if (playableNote.stopsInSlice(sliceStart, sliceStop), {
				items.add((action: \stop, index: index, note: note, time: playableNote.stopTime));
			});
		});
		items.asArray.sort({
			|a, b|
			if (a[\time] != b[\time], {
				a[\time] < b[\time];
			}, {
				if (a[\action] != b[\action], {
					a[\action] == \stop;
				}, {
					a[\index] < b[\index];
				});
			});
		}).do({
			|item|
			if (item[\action] == \start, {
				if (this.prIsSounding(item[\note]).not, {
					this.prNoteOn(item[\note]);
				});
			}, {
				if (this.prIsSounding(item[\note]), {
					this.prNoteOff(item[\note]);
				});
			});
		});
	}

	prIsSounding {
		|note|
		^prSounding.any({
			|sounding|
			sounding[\playableNote] === note[\playableNote];
		});
	}

	prNoteOff {
		|note|
		var playableNote;
		playableNote = note[\playableNote];
		prMidiOut.noteOff(chan: note[\midiChannel], note: playableNote.noteNumber, veloc: playableNote.velocity);
		this.prRemoveSounding(note);
	}

	prNoteOn {
		|note|
		var playableNote;
		playableNote = note[\playableNote];
		prMidiOut.noteOn(chan: note[\midiChannel], note: playableNote.noteNumber, veloc: playableNote.velocity);
		prSounding.add(note);
	}

	prRemoveSounding {
		|note|
		var kept;
		kept = List.new;
		prSounding.do({
			|sounding|
			if ((sounding[\playableNote] === note[\playableNote]).not, {
				kept.add(sounding);
			});
		});
		prSounding = kept;
	}

	prStepEvent {
		var nextTime, times;
		times = this.prEventTimes;
		if (prHasStarted.not, {
			prHasStarted = true;
			if (prPlayheadTime == 0 and: { this.prTimeHasEvents(0) }, {
				this.prReleaseEnded(0);
				this.prFireOns({
					|note|
					note[\playableNote].startTime == 0;
				});
				prPlayheadTime = 0;
				^this;
			});
		});
		nextTime = times.detect({ |time| time > prPlayheadTime });
		if (nextTime.isNil, {
			if (times.isEmpty, { ^this });
			this.stop;
			prPlayheadTime = 0;
			^this.prStepEvent;
		});
		this.prReleaseEnded(nextTime);
		this.prFireOns({
			|note|
			note[\playableNote].startTime == nextTime;
		});
		prPlayheadTime = nextTime;
	}

	prStepGrid {
		var sliceStop;
		if (prDuration <= 0, { ^this });
		if (prPlayheadTime >= prDuration, {
			this.stop;
			prPlayheadTime = 0;
		});
		sliceStop = min(prPlayheadTime + prStepSize, prDuration);
		this.prFireSlice(prPlayheadTime, sliceStop);
		prPlayheadTime = sliceStop;
		prHasStarted = true;
	}

	prTimeHasEvents {
		|time|
		^prNotes.any({
			|note|
			note[\playableNote].startTime == time;
		});
	}

	prReleaseEnded {
		|time|
		this.prFireOffs({
			|note|
			note[\playableNote].stopTime <= time;
		});
	}

	seek {
		|beat|
		Validator.validateMethodParameterType(beat, SimpleNumber, "beat", "StepByStepPlayer", "seek");
		if (beat < 0, {
			Error(format("The beat parameter provided to StepByStepPlayer.seek must not be less than 0. The value % was provided.", beat)).throw;
		});
		if (beat > prDuration, {
			Error(format("The beat parameter provided to StepByStepPlayer.seek must not be later than the duration of %. The value % was provided.", prDuration, beat)).throw;
		});
		this.prFireHarmony(beat);
		prPlayheadTime = beat;
		prHasStarted = true;
	}

	step {
		if (prStepMode == \event, {
			^this.prStepEvent;
		});
		^this.prStepGrid;
	}

	stepBack {
		var dest;
		if (prDuration <= 0, { ^this });
		if (prPlayheadTime <= 0, {
			^this.seek(this.prLastGridLine);
		});
		dest = (prPlayheadTime - prStepSize).max(0);
		^this.seek(dest);
	}

	prLastGridLine {
		var line;
		if (prDuration <= 0, { ^0 });
		line = ((prDuration / prStepSize).ceil - 1) * prStepSize;
		if (line < 0, { ^0 });
		^line;
	}

	stepMode {
		^prStepMode;
	}

	stepMode_ {
		|newMode|
		Validator.validateMethodParameterType(newMode, Symbol, "newMode", "StepByStepPlayer", "stepMode_");
		if ((newMode == \grid or: { newMode == \event }).not, {
			Error(format("The newMode parameter provided to StepByStepPlayer.stepMode_ must be \\grid or \\event. The value % was provided.", newMode)).throw;
		});
		prStepMode = newMode;
	}

	stepSize {
		^prStepSize;
	}

	stepSize_ {
		|newSize|
		Validator.validateMethodParameterType(newSize, SimpleNumber, "newSize", "StepByStepPlayer", "stepSize_");
		if (newSize <= 0, {
			Error(format("The newSize parameter provided to StepByStepPlayer.stepSize_ must be greater than 0. The value % was provided.", newSize)).throw;
		});
		prStepSize = newSize;
	}

	stop {
		prSounding.copy.do({
			|note|
			this.prNoteOff(note);
		});
		prSounding = List.new;
		prHasStarted = false;
	}

	load {
		|compositionNotes, snap = 4, clipLegato = true|
		var notes;
		Validator.validateMethodParameterType(compositionNotes, CompositionNotes, "compositionNotes", "StepByStepPlayer", "load");
		Validator.validateMethodParameterType(snap, SimpleNumber, "snap", "StepByStepPlayer", "load", allowNil: true);
		Validator.validateMethodParameterType(clipLegato, Boolean, "clipLegato", "StepByStepPlayer", "load");
		if (snap.notNil and: { snap <= 0 }, {
			Error(format("The snap parameter provided to StepByStepPlayer.load must be greater than 0, or nil. The value % was provided.", snap)).throw;
		});
		notes = compositionNotes.notes.collect({ |note| this.prCopyNote(note) });
		if (snap.notNil, {
			notes = this.prSnapNotes(notes, 1 / snap);
		});
		if (clipLegato, {
			notes = this.prClipLegato(notes, 0.99);
		});
		this.duration_(compositionNotes.duration);
		this.notes_(notes);
	}

	prClipLegato {
		|notes, maxLegato|
		var groups;
		groups = Dictionary.new;
		notes.do({
			|note|
			var key;
			key = this.prPartKey(note);
			if (groups[key].isNil, { groups[key] = List.new });
			groups[key].add(note);
		});
		groups.do({
			|group|
			var ordered;
			ordered = group.asArray.sort({ |a, b| a.playableNote.startTime < b.playableNote.startTime });
			ordered.do({
				|note|
				var nextOnset, maxStop, startTime;
				startTime = note.playableNote.startTime;
				nextOnset = ordered.detect({ |other| other.playableNote.startTime > startTime });
				if (nextOnset.notNil, {
					maxStop = startTime + ((nextOnset.playableNote.startTime - startTime) * maxLegato);
					if (note.playableNote.stopTime > maxStop, {
						note.playableNote.stopTime_(maxStop);
						note[\stopTime] = maxStop;
					});
				});
			});
		});
		^notes;
	}

	prCopyNote {
		|note|
		var playableNote, partNumber;
		partNumber = note.partNumber ? note.playableNote.partNumber;
		playableNote = PlayableNote(
			note.playableNote.startTime,
			note.playableNote.noteNumber,
			note.playableNote.velocity
		).stopTime_(note.playableNote.stopTime).partNumber_(partNumber);
		^(
			midiChannel: note.midiChannel,
			noteNumber: playableNote.noteNumber,
			originalStartTime: note.originalStartTime ? note.playableNote.startTime,
			originalStopTime: note.originalStopTime ? note.playableNote.stopTime,
			partNumber: partNumber,
			playableNote: playableNote,
			sequenceId: note.sequenceId,
			startTime: playableNote.startTime,
			stopTime: playableNote.stopTime,
			velocity: playableNote.velocity
		);
	}

	prPartKey {
		|note|
		var partNumber, source;
		partNumber = note.partNumber ? 1;
		source = note.sequenceId;
		if (source.isNil, { source = note.midiChannel });
		^(source.asString ++ ":" ++ partNumber.asString);
	}

	prSnapNotes {
		|notes, spacing|
		^notes.collect({
			|note|
			var snappedStart, shift, startTime, stopTime;
			startTime = note.playableNote.startTime;
			stopTime = note.playableNote.stopTime;
			snappedStart = (startTime / spacing).round * spacing;
			shift = snappedStart - startTime;
			note.playableNote.startTime_(snappedStart);
			note.playableNote.stopTime_(stopTime + shift);
			note[\startTime] = snappedStart;
			note[\stopTime] = stopTime + shift;
			note;
		});
	}
}
