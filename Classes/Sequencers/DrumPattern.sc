DrumPattern {
	var prDuration;
	var prNotes;
	var prStructure;

	duration {
		^prDuration;
	}

	*from {
		|pattern, drumMappings|
		var children, duration, notes;
		Validator.validateMethodParameterType(drumMappings, Dictionary, "drumMappings", "DrumPattern", "from");
		if (pattern.isKindOf(Pattern).not, { ^nil });
		if (ViewablePattern.isViewablePattern(pattern).not, { ^nil });
		if ((pattern.class == Prand) or: { pattern.class == Pseq }, {
			^this.prFromStructured(pattern, drumMappings);
		});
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
		|duration, notes, structure|
		prDuration = duration;
		prNotes = notes;
		prStructure = structure;
	}

	*new {
		|duration, notes, structure|
		Validator.validateMethodParameterType(duration, SimpleNumber, "duration", "DrumPattern", "new");
		Validator.validateMethodParameterType(notes, Array, "notes", "DrumPattern", "new");
		Validator.validateMethodParameterType(structure, Event, "structure", "DrumPattern", "new", allowNil: true);
		notes.do({
			|note|
			Validator.validateMethodParameterType(note, Event, "notes", "DrumPattern", "new");
		});
		^super.new.init(duration, notes, structure);
	}

	notes {
		^prNotes;
	}

	structure {
		^prStructure;
	}

	*prFromStructured {
		|pattern, drumMappings|
		var placed;
		if (this.prVoicesFit(pattern, drumMappings).not, { ^nil });
		placed = PianoRollPattern.from(pattern);
		if (placed.isNil, { ^nil });
		if (this.prWholeQuarters(placed.duration).not, { ^nil });
		if (this.prStructureFits(placed.structure, drumMappings).not, { ^nil });
		^this.new(placed.duration, placed.notes, placed.structure);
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

	*prOneDrumVoice {
		|pattern, drumMappings|
		var placed, sounded;
		placed = PianoRollPattern.from(pattern);
		if (placed.isNil, { ^false });
		sounded = nil;
		placed.notes.do({
			|note|
			if (sounded.isNil, {
				sounded = note[\noteNumber];
			}, {
				if (note[\noteNumber] != sounded, { ^false });
			});
		});
		if (sounded.isNil, { ^true });
		^drumMappings.includesKey(sounded);
	}

	*prStructureFits {
		|node, drumMappings|
		if (node.isNil, { ^false });
		if (node[\kind] == \choice, {
			var duration;
			duration = nil;
			node[\options].do({
				|option|
				if (duration.isNil, {
					duration = option[\duration];
				}, {
					if ((option[\duration] - duration).abs > 1e-8, { ^false });
				});
				if (this.prStructureFits(option, drumMappings).not, { ^false });
			});
			^true;
		});
		if (node[\kind] != \span, { ^false });
		if (this.prHitsFit(node[\notes], node[\duration]).not, { ^false });
		node[\notes].do({
			|note|
			if (drumMappings.includesKey(note[\noteNumber]).not, { ^false });
		});
		node[\children].do({
			|child|
			if (this.prStructureFits(child[\choice], drumMappings).not, { ^false });
		});
		^true;
	}

	*prVoicesFit {
		|pattern, drumMappings|
		if (pattern.class == Pbind, {
			^this.prOneDrumVoice(pattern, drumMappings);
		});
		if (pattern.class == Ppar, {
			var duration;
			duration = nil;
			pattern.list.do({
				|child|
				var placed;
				if (this.prVoicesFit(child, drumMappings).not, { ^false });
				placed = PianoRollPattern.from(child);
				if (placed.isNil, { ^false });
				if (duration.isNil, {
					duration = placed.duration;
				}, {
					if ((placed.duration - duration).abs > 1e-8, { ^false });
				});
			});
			^true;
		});
		if ((pattern.class == Pseq) or: { pattern.class == Prand }, {
			^pattern.list.every({ |child| this.prVoicesFit(child, drumMappings) });
		});
		^false;
	}

	*prWholeQuarters {
		|duration|
		if (duration <= 0, { ^false });
		^((duration - duration.round).abs < 1e-8);
	}
}
