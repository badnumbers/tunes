WriteCommand : Command {
	var prSequencer;
	var prSequencerDocument;
	var prWrittenChoices;

	execute {
		|args|
		var allNotes, line, loopEnd, loopStart, midiChannel, name, pattern, synth;
		if (prSequencerDocument.isNil, {
			^this;
		});
		loopStart = args[\loopStart];
		loopEnd = args[\loopEnd];
		if (loopStart.isNil || { loopEnd.isNil }, {
			"WriteCommand: loop markers are not defined, so no pattern was written.".warn;
			^this;
		});
		name = args[\name];
		allNotes = args[\allNotes] ? [];
		midiChannel = args[\midiChannel];
		synth = this.prMatchingSynthesizer(midiChannel);
		if (synth.isNil, {
			Error(format("WriteCommand.execute found no HardwareSynthesizerConfig whose first MIDI channel is %.", midiChannel)).throw;
		});
		prWrittenChoices = List.new;
		if (args[\root].notNil && { this.prRootHasChoice(args[\root], loopStart, loopEnd) }, {
			pattern = this.prOptionText(args[\root], loopStart, loopEnd, "", loopEnd);
		}, {
			if (args[\root].notNil, {
				pattern = this.prPatternText(args[\root].notes, loopStart, loopEnd);
			}, {
				pattern = this.prPatternText(allNotes, loopStart, loopEnd);
			});
		});
		line = format("Seq().addMidiSequence(%,%,%);", this.prSymbolText(name), this.prSymbolText(synth.id), pattern);
		prSequencerDocument.insertPattern(line);
		if (args[\root].notNil, {
			this.prStoreChoiceSources(args[\root], name.asSymbol);
		});
		if (prSequencer.notNil, {
			prSequencer.addMidiSequence(name.asSymbol, synth.id, pattern.interpret);
		});
	}

	isValid {
		|argsDict|
		if (argsDict.isNil, { ^false });
		^this.parameters.every({
			|param|
			var val = argsDict[param.name.asSymbol];
			if (val.isNil, {
				val = argsDict[param.name.asString];
			});
			if ((param.name == "loopStart") || (param.name == "loopEnd") || (param.name == "root"), {
				val.isNil || { param.validate(val) }
			}, {
				val.notNil && { param.validate(val) }
			});
		});
	}

	*new {
		|sequencerDocument, sequencer|
		var instance;
		Validator.validateMethodParameterType(sequencerDocument, SequencerDocument, "sequencerDocument", "WriteCommand", "new", allowNil: true);
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "WriteCommand", "new", allowNil: true);
		instance = super.new("write", [
			Parameter("name", String, constraint: { |v| v.size > 0 }),
			Parameter("allNotes", Array),
			Parameter("midiChannel", SimpleNumber),
			Parameter("loopStart", Number),
			Parameter("loopEnd", Number),
			Parameter("root", PianoRollOption)
		]);
		instance.prSetSequencerDocument(sequencerDocument);
		instance.prSetSequencer(sequencer);
		^instance;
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

	prRoundTime {
		|value|
		^value.round(0.01);
	}

	parameterIsOffered {
		|param, argsDict|
		if (param.name == "loopStart", { ^false });
		if (param.name == "loopEnd", { ^false });
		if (param.name == "root", { ^false });
		^true;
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

	prMatchingSynthesizer {
		|midiChannel|
		^Config.hardwareSynthesizers.detect({
			|config|
			config.midiChannels.size > 0 && { config.midiChannels[0] == midiChannel };
		});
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

	prSetSequencer {
		|sequencer|
		prSequencer = sequencer;
	}

	prSetSequencerDocument {
		|sequencerDocument|
		prSequencerDocument = sequencerDocument;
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

	prStoreChoiceSources {
		|root, id|
		this.prClearChoiceSources(root, id);
		prWrittenChoices.do({
			|choice, index|
			choice.source_((id: id, index: index, count: prWrittenChoices.size));
		});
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

	prRestText {
		|duration, indent|
		^indent ++ "Pbind(\n"
			++ indent ++ "\t\\midinote, Pseq([\\], 1),\n"
			++ indent ++ "\t\\amp, \\,\n"
			++ indent ++ "\t\\dur, " ++ this.prFormatNumber(duration) ++ ",\n"
			++ indent ++ "\t\\legato, \\\n"
			++ indent ++ ")";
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
}
