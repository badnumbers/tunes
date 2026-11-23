DrumPattern {
	var prDuration;
	var prNotes;

	duration {
		^prDuration;
	}

	*from {
		|pattern, drumMappings|
		var children, duration, notes;
		Validator.validateMethodParameterType(drumMappings, Dictionary, "drumMappings", "DrumPattern", "from");
		if (pattern.isKindOf(Pattern).not, { ^nil });
		if (ViewablePattern.isViewablePattern(pattern).not, { ^nil });
		if (pattern.class == Pbind, {
			children = [pattern];
		}, {
			children = pattern.list;
		});
		notes = List.new;
		duration = nil;
		children.do({
			|child|
			var placed, sounded;
			placed = PianoRollPattern.from(child);
			if (placed.isNil, { ^nil });
			if (duration.isNil, {
				duration = placed.duration;
			}, {
				if ((placed.duration - duration).abs > 1e-8, { ^nil });
			});
			sounded = nil;
			placed.notes.do({
				|note|
				if (sounded.isNil, {
					sounded = note[\noteNumber];
				}, {
					if (note[\noteNumber] != sounded, { ^nil });
				});
			});
			if (sounded.isNil, { ^nil });
			if (drumMappings.includesKey(sounded).not, { ^nil });
			placed.notes.do({ |note| notes.add(note) });
		});
		if (duration.isNil, { ^nil });
		if (this.prWholeQuarters(duration).not, { ^nil });
		if (this.prHitsFit(notes, duration).not, { ^nil });
		^this.new(duration, notes.asArray);
	}

	init {
		|duration, notes|
		prDuration = duration;
		prNotes = notes;
	}

	*new {
		|duration, notes|
		Validator.validateMethodParameterType(duration, SimpleNumber, "duration", "DrumPattern", "new");
		Validator.validateMethodParameterType(notes, Array, "notes", "DrumPattern", "new");
		notes.do({
			|note|
			Validator.validateMethodParameterType(note, Event, "notes", "DrumPattern", "new");
		});
		^super.new.init(duration, notes);
	}

	notes {
		^prNotes;
	}

	*prHitsFit {
		|notes, duration|
		var seen;
		seen = Set.new;
		notes.do({
			|note|
			var key, start, step;
			start = note[\startTime];
			step = (start / 0.25).round;
			if (start < 0 or: { start >= duration }, { ^false });
			if ((start - (step * 0.25)).abs > 1e-8, { ^false });
			key = [note[\noteNumber], step.asInteger];
			if (seen.includes(key), { ^false });
			seen.add(key);
		});
		^true;
	}

	*prWholeQuarters {
		|duration|
		if (duration <= 0, { ^false });
		^((duration - duration.round).abs < 1e-8);
	}
}
