PatternWriter {
	var prSequencer;
	var prSequencerDocument;
	var prWrittenChoices;

	init {
		|sequencerDocument, sequencer|
		prSequencerDocument = sequencerDocument;
		prSequencer = sequencer;
	}

	*matchingSynthesizerForChannel {
		|midiChannel|
		Validator.validateMethodParameterType(midiChannel, SimpleNumber, "midiChannel", "PatternWriter", "matchingSynthesizerForChannel");
		^Config.hardwareSynthesizers.detect({
			|config|
			config.midiChannels.size > 0 && { config.midiChannels[0] == midiChannel };
		});
	}

	*new {
		|sequencerDocument, sequencer|
		Validator.validateMethodParameterType(sequencerDocument, SequencerDocument, "sequencerDocument", "PatternWriter", "new", allowNil: true);
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "PatternWriter", "new", allowNil: true);
		^super.new.init(sequencerDocument, sequencer);
	}

	prChoiceText {
		|choice, cutStart, cutEnd, indent, loopEnd|
		var blocks;
		// Added before the options are written, so the list follows the order of the Prands in the text.
		prWrittenChoices.add(choice);
		blocks = choice.options.collect({
			|option|
			this.prOptionText(option, cutStart, cutEnd, indent ++ "\t", loopEnd);
		});
		^indent ++ "Prand([\n" ++ blocks.join(",\n") ++ "\n" ++ indent ++ "])";
	}

	prClearChoiceSources {
		|option, id|
		option.choices.do({
			|choice|
			if (choice.source.notNil and: { choice.source[\id] == id }, {
				choice.source_(nil);
			});
			choice.options.do({ |child| this.prClearChoiceSources(child, id) });
		});
	}

	prDurs {
		|groups, loopEnd|
		^groups.collect({
			|group, index|
			var startTime;
			startTime = this.prRoundTime(group[0].startTime);
			if (index < (groups.size - 1), {
				this.prRoundTime(groups[index + 1][0].startTime) - startTime
			}, {
				loopEnd - startTime
			});
		});
	}

	prFormatNumber {
		|value|
		var frac, scaled, sign, whole;
		scaled = (value.round(0.01) * 100).round.asInteger;
		sign = "";
		if (scaled < 0, {
			sign = "-";
			scaled = scaled.neg;
		});
		whole = (scaled / 100).asInteger;
		frac = scaled % 100;
		if (frac == 0, {
			^sign ++ whole.asString;
		});
		if ((frac % 10) == 0, {
			^sign ++ whole.asString ++ "." ++ (frac / 10).asInteger.asString;
		});
		^sign ++ whole.asString ++ "." ++ frac.asString.padLeft(2, "0");
	}

	prIndentedPpar {
		|notes, loopStart, loopEnd, indent|
		var blocks, partNumbers;
		partNumbers = notes.collect({ |note| this.prPartNumber(note) }).as(Set).asArray.sort;
		blocks = partNumbers.collect({
			|partNumber|
			var partNotes;
			partNotes = notes.select({ |note| this.prPartNumber(note) == partNumber });
			this.prPbindText(partNotes, loopEnd, indent ++ "\t", indent ++ "\t\t", loopStart, true);
		});
		^indent ++ "Ppar([\n" ++ blocks.join(",\n") ++ "\n" ++ indent ++ "])";
	}

	prKeyLine {
		|groups, durs, key, valueFunc, indent = "    ", restDur, forcePseq = false|
		var steps;
		steps = groups.collect({
			|group, index|
			var texts;
			texts = group.collect({
				|note|
				this.prFormatNumber(valueFunc.value(note, durs[index]));
			});
			if (texts.every({ |text| text == texts[0] }), {
				texts[0]
			}, {
				"[" ++ texts.join(",") ++ "]"
			});
		});
		if (restDur.notNil, {
			if (key == "dur", {
				steps = [this.prFormatNumber(restDur)] ++ steps;
			}, {
				steps = ["\\"] ++ steps;
			});
		});
		if (forcePseq.not && { steps.every({ |step| step == steps[0] }) }, {
			^indent ++ "\\" ++ key ++ ", " ++ steps[0];
		});
		^indent ++ "\\" ++ key ++ ", Pseq([" ++ steps.join(",") ++ "])";
	}

	prNotesPattern {
		|notes, segStart, segEnd, indent|
		var partCount;
		if (notes.size == 0, {
			^this.prRestText(segEnd - segStart, indent);
		});
		partCount = notes.collect({ |note| this.prPartNumber(note) }).as(Set).size;
		if (partCount > 1, {
			^this.prIndentedPpar(notes, segStart, segEnd, indent);
		});
		^this.prPbindText(notes, segEnd, indent, indent ++ "\t", segStart, true);
	}

	prOnsets {
		|notes|
		var current, groups, indexed;
		indexed = notes.collect({ |note, index| [note, index] });
		indexed = indexed.sort({
			|a, b|
			var noteA, noteB;
			noteA = a[0];
			noteB = b[0];
			if (noteA.startTime != noteB.startTime, {
				noteA.startTime < noteB.startTime
			}, {
				if (noteA.noteNumber != noteB.noteNumber, {
					noteA.noteNumber > noteB.noteNumber
				}, {
					a[1] < b[1]
				});
			});
		});
		groups = [];
		current = [];
		indexed.do({
			|pair|
			var note;
			note = pair[0];
			if (current.size > 0 && { current.last.startTime != note.startTime }, {
				groups = groups.add(current);
				current = [];
			});
			current = current.add(note);
		});
		if (current.size > 0, {
			groups = groups.add(current);
		});
		^groups;
	}

	prOptionText {
		|option, rangeStart, rangeEnd, indent, loopEnd|
		var segments;
		segments = this.prSegments(option, rangeStart, rangeEnd, loopEnd);
		if (segments.size == 0, {
			^this.prRestText(rangeEnd - rangeStart, indent);
		});
		if (segments.size == 1, {
			^this.prSegmentText(segments[0], indent, loopEnd);
		});
		^this.prSequenceText(segments, indent, loopEnd);
	}

	prPartNumber {
		|note|
		var part;
		part = note.partNumber;
		if (part.isNil, { ^1 });
		^part;
	}

	prPatternText {
		|allNotes, loopStart, loopEnd|
		var notes, partCount;
		notes = allNotes.select({
			|note|
			note.startTime.notNil && { note.stopTime.notNil } && { note.startTime >= loopStart } && { note.stopTime <= loopEnd };
		});
		partCount = notes.collect({ |note| this.prPartNumber(note) }).as(Set).size;
		if (partCount > 1, {
			^this.prPparText(notes, loopStart, loopEnd);
		});
		if (notes.size == 0, {
			^"Pbind()";
		});
		^this.prPbindText(notes, loopEnd, loopStart: loopStart);
	}

	prPbindText {
		|notes, loopEnd, blockIndent = "", keyIndent = "    ", loopStart, forceMidinotePseq = false|
		var durs, groups, lines, restDur;
		groups = this.prOnsets(notes);
		durs = this.prDurs(groups, loopEnd);
		if (loopStart.notNil && { this.prRoundTime(groups[0][0].startTime) != loopStart }, {
			restDur = this.prRoundTime(groups[0][0].startTime) - loopStart;
		});
		lines = [
			this.prKeyLine(groups, durs, "midinote", { |note| note.noteNumber }, keyIndent, restDur, forceMidinotePseq),
			this.prKeyLine(groups, durs, "amp", { |note| note.velocity.linlin(0, 127, 0, 1) }, keyIndent, restDur),
			this.prKeyLine(groups, durs, "dur", { |note, dur| dur }, keyIndent, restDur),
			this.prKeyLine(groups, durs, "legato", { |note, dur| (note.stopTime - note.startTime) / dur }, keyIndent, restDur)
		];
		^blockIndent ++ "Pbind(\n" ++ lines.join(",\n") ++ "\n" ++ blockIndent ++ ")";
	}

	prPparText {
		|notes, loopStart, loopEnd|
		var blocks, partNumbers;
		partNumbers = notes.collect({ |note| this.prPartNumber(note) }).as(Set).asArray.sort;
		blocks = partNumbers.collect({
			|partNumber|
			var partNotes;
			partNotes = notes.select({ |note| this.prPartNumber(note) == partNumber });
			this.prPbindText(partNotes, loopEnd, "\t", "\t\t", loopStart);
		});
		^"Ppar([\n" ++ blocks.join(",\n") ++ "\n])\n";
	}

	prRestText {
		|duration, indent|
		^indent ++ "Pbind(\n"
			++ indent ++ "\t\\midinote, Pseq([\\], 1),\n"
			++ indent ++ "\t\\amp, \\,\n"
			++ indent ++ "\t\\dur, " ++ this.prFormatNumber(duration) ++ ",\n"
			++ indent ++ "\t\\legato, \\\n"
			++ indent ++ ")";
	}

	prRootHasChoice {
		|root, rangeStart, rangeEnd|
		var found;
		found = false;
		root.choices.do({
			|choice|
			if ((choice.end > rangeStart) && (choice.start < rangeEnd), { found = true });
		});
		^found;
	}

	prRoundTime {
		|value|
		^value.round(0.01);
	}

	prSegmentNotes {
		|option, segStart, segEnd, loopEnd|
		^option.notes.select({
			|note|
			note.startTime.notNil && { note.stopTime.notNil } && { note.startTime >= segStart } && { note.startTime < segEnd } && { note.stopTime <= loopEnd };
		});
	}

	prSegmentText {
		|segment, indent, loopEnd|
		if (segment[\kind] == \choice, {
			^this.prChoiceText(segment[\choice], segment[\start], segment[\end], indent, loopEnd);
		});
		^this.prNotesPattern(
			this.prSegmentNotes(segment[\option], segment[\start], segment[\end], loopEnd),
			segment[\start],
			segment[\end],
			indent
		);
	}

	prSegments {
		|option, rangeStart, rangeEnd, loopEnd|
		var choices, cursor, segments;
		choices = option.choices.select({
			|choice|
			(choice.end > rangeStart) && (choice.start < rangeEnd);
		}).sort({ |a, b| a.start < b.start });
		cursor = rangeStart;
		segments = [];
		choices.do({
			|choice|
			var cutEnd, cutStart;
			cutStart = choice.start.max(rangeStart);
			cutEnd = choice.end.min(rangeEnd);
			if (cursor < cutStart, {
				segments = segments.add((kind: \plain, option: option, start: cursor, end: cutStart));
			});
			if (cutEnd > cutStart, {
				segments = segments.add((kind: \choice, choice: choice, start: cutStart, end: cutEnd));
				cursor = cutEnd;
			});
		});
		if (cursor < rangeEnd, {
			segments = segments.add((kind: \plain, option: option, start: cursor, end: rangeEnd));
		});
		^segments;
	}

	prSequenceText {
		|segments, indent, loopEnd|
		var blocks;
		blocks = segments.collect({
			|segment|
			this.prSegmentText(segment, indent ++ "\t", loopEnd);
		});
		^indent ++ "Pseq([\n" ++ blocks.join(",\n") ++ "\n" ++ indent ++ "])";
	}

	prStoreChoiceSources {
		|root, id|
		this.prClearChoiceSources(root, id);
		prWrittenChoices.do({
			|choice, index|
			choice.source_((id: id, index: index, count: prWrittenChoices.size));
		});
	}

	prSymbolText {
		|value|
		var text;
		text = value.asString;
		if (text.includes($ ), {
			^"'" ++ text ++ "'";
		});
		^"\\" ++ text;
	}

	*synthIdForChannel {
		|midiChannel|
		var config;
		config = this.matchingSynthesizerForChannel(midiChannel);
		if (config.isNil, { ^nil });
		^config.id;
	}

	write {
		|name, synthId, allNotes, loopStart, loopEnd, root|
		var line, pattern;
		Validator.validateMethodParameterType(name, String, "name", "PatternWriter", "write");
		Validator.validateMethodParameterType(synthId, Symbol, "synthId", "PatternWriter", "write");
		Validator.validateMethodParameterType(allNotes, Array, "allNotes", "PatternWriter", "write");
		Validator.validateMethodParameterType(loopStart, Number, "loopStart", "PatternWriter", "write", allowNil: true);
		Validator.validateMethodParameterType(loopEnd, Number, "loopEnd", "PatternWriter", "write", allowNil: true);
		Validator.validateMethodParameterType(root, PianoRollOption, "root", "PatternWriter", "write", allowNil: true);
		if (name.size == 0, {
			Error("The name parameter provided to PatternWriter.write must not be empty.").throw;
		});
		if (prSequencerDocument.isNil, {
			^false;
		});
		if (loopStart.isNil || { loopEnd.isNil }, {
			"PatternWriter: loop markers are not defined, so no pattern was written.".warn;
			^false;
		});
		if (Config.hasHardwareSynthesizer(synthId).not, {
			Error(format("PatternWriter.write found no hardware synthesizer named %.", synthId)).throw;
		});
		prWrittenChoices = List.new;
		if (root.notNil && { this.prRootHasChoice(root, loopStart, loopEnd) }, {
			pattern = this.prOptionText(root, loopStart, loopEnd, "", loopEnd);
		}, {
			if (root.notNil, {
				pattern = this.prPatternText(root.notes, loopStart, loopEnd);
			}, {
				pattern = this.prPatternText(allNotes, loopStart, loopEnd);
			});
		});
		line = format("Seq().addMidiSequence(%,%,%);", this.prSymbolText(name), this.prSymbolText(synthId), pattern);
		prSequencerDocument.insertPattern(line);
		if (root.notNil, {
			this.prStoreChoiceSources(root, name.asSymbol);
		});
		if (prSequencer.notNil, {
			prSequencer.addMidiSequence(name.asSymbol, synthId, pattern.interpret);
		});
		^true;
	}
}
