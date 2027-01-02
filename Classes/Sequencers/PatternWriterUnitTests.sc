PatternWriterTestDocument : SequencerDocument {
	var <>lastInserted;

	insertPattern {
		|string|
		lastInserted = string;
		^this;
	}

	*new {
		^super.newCopyArgs;
	}
}

PatternWriterUnitTests : BNUnitTest {
	var prSequencer;
	prNote {
		|startTime, stopTime, noteNumber, velocity = 127, partNumber = 1|
		^(
			startTime: startTime,
			stopTime: stopTime,
			noteNumber: noteNumber,
			velocity: velocity,
			partNumber: partNumber
		);
	}

	prSynth {
		^Config.hardwareSynthesizers.detect({
			|item|
			item.midiChannels.size > 0;
		});
	}

	prAssertStored {
		|id = \verse|
		this.assert(prSequencer.sequenceIds.includes(id), "the sequencer stores the written sequence");
	}

	prWriter {
		|document|
		prSequencer = Sequencer();
		^PatternWriter(document, prSequencer);
	}

	test_write_chord_sharedValue_isScalarInsidePseq {
		var config, document, notes, writer;
		config = this.prSynth;
		notes = [
			this.prNote(0.0, 0.5, 60, 127),
			this.prNote(1.0, 1.5, 67, 64),
			this.prNote(1.0, 2.0, 64, 64)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 3);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted.find("\\midinote, Pseq([60,[67,64]])").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\amp, Pseq([1,0.5])").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\dur, Pseq([1,2])").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\legato, Pseq([0.5,[0.25,0.5]])").notNil,
			true
		);
	}

	test_write_chord_sharesIndexAcrossKeys {
		var config, document, notes, writer;
		config = this.prSynth;
		notes = [
			this.prNote(0.0, 0.5, 60, 127),
			this.prNote(1.0, 1.2, 60, 0),
			this.prNote(1.0, 2.0, 67, 127),
			this.prNote(1.0, 1.5, 64, 64)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 2);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted,
			format(
				"Seq().addMidiSequence(\\verse,%,Pbind(\n    \\midinote, Pseq([60,[67,64,60]]),\n    \\amp, Pseq([1,[1,0.5,0]]),\n    \\dur, 1,\n    \\legato, Pseq([0.5,[1,0.5,0.2]])\n));",
				"\\" ++ config.id.asString
			)
		);
	}

	test_write_differentParts_insertsPpar {
		var config, document, notes, writer;
		config = this.prSynth;
		notes = [
			this.prNote(0.0, 1.0, 72, 127, 2),
			this.prNote(1.0, 2.0, 64, 127, 1),
			this.prNote(0.0, 0.5, 60, 127, 1)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 4);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted,
			format(
				"Seq().addMidiSequence(\\verse,%,Ppar([\n\tPbind(\n\t\t\\midinote, Pseq([60,64]),\n\t\t\\amp, 1,\n\t\t\\dur, Pseq([1,3]),\n\t\t\\legato, Pseq([0.5,0.33])\n\t),\n\tPbind(\n\t\t\\midinote, 72,\n\t\t\\amp, 1,\n\t\t\\dur, 4,\n\t\t\\legato, 0.25\n\t)\n])\n);",
				"\\" ++ config.id.asString
			)
		);
	}

	test_write_emptyNotes_insertsPbind {
		var config, document, writer;
		config = this.prSynth;
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, [], 0, 4);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted,
			format("Seq().addMidiSequence(\\verse,%,Pbind());", "\\" ++ config.id.asString)
		);
	}

	test_write_leadingRest_whenFirstNoteStartsAfterLoopStart {
		var config, document, notes, writer;
		config = this.prSynth;
		notes = [
			this.prNote(5.5, 6.0, 56)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 8);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted.find("\\midinote, Pseq([\\,56])").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\amp, Pseq([\\,1])").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\dur, Pseq([5.5,2.5])").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\legato, Pseq([\\,0.2])").notNil,
			true
		);
	}

	test_write_legato_canExceedOne {
		var config, document, notes, writer;
		config = this.prSynth;
		notes = [
			this.prNote(0.0, 1.5, 60),
			this.prNote(1.0, 2.0, 64)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 2);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted.find("\\legato, Pseq([1.5,1])").notNil,
			true
		);
	}

	test_write_nameWithSpace_usesQuotedSymbol {
		var config, document, writer;
		config = this.prSynth;
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("my verse", config.id, [], 0, 4);
		this.prAssertStored("my verse".asSymbol);
		this.assertEquals(
			document.lastInserted,
			format("Seq().addMidiSequence('my verse',%,Pbind());", "\\" ++ config.id.asString)
		);
	}

	test_write_nilDocument_doesNotError {
		var config, writer;
		config = this.prSynth;
		writer = PatternWriter(nil, Sequencer());
		this.assertNoException({
			writer.write("verse", config.id, [], 0, 4);
		});
	}

	test_write_omitsNotesOutsideLoop {
		var config, document, notes, writer;
		config = this.prSynth;
		notes = [
			this.prNote(-1.0, 0.0, 40),
			this.prNote(0.0, 2.5, 50),
			this.prNote(0.0, 1.0, 60),
			this.prNote(1.0, 2.0, 64)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 2);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted.find("\\midinote, Pseq([60,64])").notNil,
			true
		);
	}

	test_write_onePart_insertsPbind {
		var config, document, notes, writer;
		config = this.prSynth;
		this.assert(config.notNil, "config should contain a synthesizer with a MIDI channel", true);
		notes = [
			this.prNote(1.0, 1.25, 70),
			this.prNote(0.0, 0.25, 51),
			this.prNote(0.5, 0.75, 63),
			this.prNote(1.5, 1.75, 82)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 2);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted,
			format(
				"Seq().addMidiSequence(\\verse,%,Pbind(\n    \\midinote, Pseq([51,63,70,82]),\n    \\amp, 1,\n    \\dur, 0.5,\n    \\legato, 0.5\n));",
				"\\" ++ config.id.asString
			)
		);
	}

	test_write_repeatedChord_isSingleValue {
		var config, document, notes, writer;
		config = this.prSynth;
		notes = [
			this.prNote(0.0, 0.5, 1, 127),
			this.prNote(0.0, 0.5, 2, 127),
			this.prNote(0.0, 0.5, 3, 127),
			this.prNote(1.0, 1.5, 3, 127),
			this.prNote(1.0, 1.5, 1, 127),
			this.prNote(1.0, 1.5, 2, 127),
			this.prNote(2.0, 2.5, 2, 127),
			this.prNote(2.0, 2.5, 3, 127),
			this.prNote(2.0, 2.5, 1, 127)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 3);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted.find("\\midinote, [3,2,1],").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("Pseq([[3,2,1]]").isNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\amp, 1,").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\dur, 1,").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\legato, 0.5").notNil,
			true
		);
	}

	test_write_roundsToTwoDecimals {
		var config, document, notes, writer;
		config = this.prSynth;
		notes = [
			this.prNote(0.0, 0.1, 60, 13),
			this.prNote(1/3, 0.5, 62)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 1);
		this.prAssertStored;
		this.assertEquals(
			document.lastInserted.find("\\amp, Pseq([0.1,1])").notNil,
			true
		);
		this.assertEquals(
			document.lastInserted.find("\\dur, Pseq([0.33,0.67])").notNil,
			true
		);
	}

	test_write_roundedDurations_sumToLoopLength {
		var config, document, notes, pattern, placed, writer;
		config = this.prSynth;
		notes = [
			this.prNote(0.0, 0.2, 72, 127, 1),
			this.prNote(1/3, 0.5, 74, 127, 1),
			this.prNote(2/3, 0.8, 76, 127, 1),
			this.prNote(0.1, 0.3, 48, 127, 2),
			this.prNote(0.4, 0.6, 50, 127, 2)
		];
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("verse", config.id, notes, 0, 1);
		this.prAssertStored;
		pattern = prSequencer.prSequenceAt(\verse).pattern;
		pattern.list.do({
			|pbind, index|
			this.assertEquals(
				this.prDurSum(pbind).round(0.01),
				1,
				"part % lasts the loop length".format(index + 1)
			);
		});
		placed = PianoRollPattern.from(pattern);
		this.assertEquals(placed.duration.round(0.01), 1, "the written Ppar lasts the loop length");
	}

	test_write_undefinedLoop_warnsAndDoesNotInsert {
		var config, document, sequencer, writer;
		config = this.prSynth;
		document = PatternWriterTestDocument.new;
		sequencer = Sequencer();
		writer = PatternWriter(document, sequencer);
		this.assertNoException({
			writer.write("verse", config.id, [], nil, nil);
		});
		this.assertEquals(document.lastInserted, nil);
		this.assertEquals(sequencer.sequenceIds.size, 0, "a missing loop does not add a sequence");
	}

	test_write_unknownSynth_throws {
		var document, sequencer, writer;
		document = PatternWriterTestDocument.new;
		sequencer = Sequencer();
		writer = PatternWriter(document, sequencer);
		this.assertException({
			writer.write("verse", \notASynth, [], 0, 4);
		}, Error);
		this.assertEquals(document.lastInserted, nil);
		this.assertEquals(sequencer.sequenceIds.size, 0, "an unknown synth does not add a sequence");
	}

	test_write_nilSequencer_insertsWithoutApplying {
		var config, document, writer;
		config = this.prSynth;
		document = PatternWriterTestDocument.new;
		writer = PatternWriter(document, nil);
		writer.write("verse", config.id, [], 0, 4);
		this.assertEquals(
			document.lastInserted,
			format("Seq().addMidiSequence(\\verse,%,Pbind());", "\\" ++ config.id.asString)
		);
	}




	prDurSum {
		|pbind|
		var dur, stream, sum, value;
		dur = nil;
		pbind.patternpairs.pairsDo({
			|key, val|
			if (key == \dur, { dur = val });
		});
		if (dur.isNumber, { ^dur });
		stream = dur.asStream;
		sum = 0;
		value = stream.next;
		while { value.notNil } {
			sum = sum + value;
			value = stream.next;
		};
		^sum;
	}

	prChoiceNote {
		|start, noteNumber, partNumber = 1|
		^this.prNote(start, start + 0.5, noteNumber, 127, partNumber);
	}

	prSetNoteNumber {
		|note, noteNumber|
		note[\noteNumber] = noteNumber;
	}

	test_write_onePartSplitByAChoice {
		var choice, config, document, placed, tree, writer;
		config = this.prSynth;
		tree = PianoRollChoiceTree();
		tree.root.addNote(this.prChoiceNote(0, 75));
		tree.root.addNote(this.prChoiceNote(1, 75));
		tree.root.addNote(this.prChoiceNote(2, 75));
		tree.root.addNote(this.prChoiceNote(3, 74));
		tree.applySpan(3, 4);
		choice = tree.root.choices[0];
		this.prSetNoteNumber(choice.options[1].notes[0], 76);
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("plank", config.id, tree.allNotes, 0, 4, tree.root);
		this.assertEquals(prSequencer.sequenceIds.includes(\plank), true, "the choice pattern is stored");
		this.assertEquals(
			document.lastInserted.find(this.prOnePartChoiceText).notNil,
			true,
			"one part split by a choice is a Pseq of a Pbind and a Prand"
		);
		placed = PianoRollPattern.from(prSequencer.prSequenceAt(\plank).pattern);
		this.assertEquals(placed.duration, 4, "the phrase lasts four beats");
		this.assertEquals(
			placed.notes.collect({ |note| note[\noteNumber] }),
			[75, 75, 75, 74],
			"loading shows option 1"
		);
		this.assertEquals(placed.structure[\children][0][\at], 3, "the choice starts at beat 3");
		this.assertEquals(placed.structure[\children][0][\choice][\options].size, 2, "the choice has two options");
		this.assertEquals(
			placed.structure[\children][0][\choice][\options][1][\notes][0][\noteNumber],
			76,
			"option 2 keeps its pitch"
		);
	}

	test_write_twoPartsSplitByAChoice {
		var choice, config, document, tree, writer;
		config = this.prSynth;
		tree = PianoRollChoiceTree();
		[0, 1, 2].do({
			|beat|
			tree.root.addNote(this.prChoiceNote(beat, 75, 1));
			tree.root.addNote(this.prChoiceNote(beat, 78, 2));
		});
		tree.root.addNote(this.prChoiceNote(3, 74, 1));
		tree.root.addNote(this.prChoiceNote(3, 77, 2));
		tree.applySpan(3, 4);
		choice = tree.root.choices[0];
		choice.options[1].notes.do({
			|note|
			if (note[\partNumber] == 1, {
				this.prSetNoteNumber(note, 76);
			}, {
				this.prSetNoteNumber(note, 79);
			});
		});
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("pads", config.id, tree.allNotes, 0, 4, tree.root);
		this.assertEquals(
			document.lastInserted.find(this.prTwoPartChoiceText).notNil,
			true,
			"two parts split by a choice are a Pseq of a Ppar and a Prand of Ppars"
		);
	}

	test_write_wholePatternIsAChoice {
		var choice, config, document, placed, tree, writer;
		config = this.prSynth;
		tree = PianoRollChoiceTree();
		4.do({ |beat| tree.root.addNote(this.prChoiceNote(beat, 74)) });
		tree.applySpan(0, 4);
		choice = tree.root.choices[0];
		choice.options[1].notes.do({ |note| this.prSetNoteNumber(note, 75) });
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("plank", config.id, tree.allNotes, 0, 4, tree.root);
		this.assertEquals(
			document.lastInserted.find(this.prWholeChoiceText).notNil,
			true,
			"a pattern that is one choice is a bare Prand"
		);
		this.assertEquals(document.lastInserted.find(",Prand([\n").notNil, true, "the pattern argument is a Prand");
		this.assertEquals(document.lastInserted.find(",Pseq([\n").isNil, true, "the bare Prand is not wrapped in a Pseq");
		placed = PianoRollPattern.from(prSequencer.prSequenceAt(\plank).pattern);
		this.assertEquals(placed.structure[\kind], \choice, "loading rebuilds the choice");
		this.assertEquals(
			placed.notes.collect({ |note| note[\noteNumber] }),
			[74, 74, 74, 74],
			"option 1 is showing after load"
		);
		this.assertEquals(
			placed.structure[\options][1][\notes].collect({ |note| note[\noteNumber] }),
			[75, 75, 75, 75],
			"option 2 is kept"
		);
	}

	test_write_storesTheSourceOfEachWrittenChoice {
		var choices, config, tree, writer;
		config = this.prSynth;
		tree = PianoRollChoiceTree();
		4.do({ |beat| tree.root.addNote(this.prChoiceNote(beat, 74)) });
		tree.applySpan(2, 3);
		tree.applySpan(0, 1);
		choices = tree.root.choices.copy.sort({ |a, b| a.start < b.start });
		writer = this.prWriter(PatternWriterTestDocument.new);
		writer.write("plank", config.id, tree.allNotes, 0, 4, tree.root);
		this.assertEquals(choices[0].source, (id: \plank, index: 0, count: 2), "the earlier choice is the first Prand");
		this.assertEquals(choices[1].source, (id: \plank, index: 1, count: 2), "the later choice is the second Prand");
		writer.write("plank", config.id, tree.allNotes, 0, 2, tree.root);
		this.assertEquals(choices[0].source, (id: \plank, index: 0, count: 1), "a shorter loop writes one Prand");
		this.assertEquals(choices[1].source, nil, "a choice left out of the text has no source");
	}

	test_write_drumChoiceClippedByTheLoop {
		var config, document, placed, tree, writer;
		config = this.prSynth;
		tree = PianoRollChoiceTree(nil, 0.25);
		tree.root.addNote(this.prChoiceNote(0, 36, 36));
		tree.root.addNote(this.prChoiceNote(1, 36, 36));
		tree.root.addNote(this.prChoiceNote(2, 36, 36));
		tree.root.addNote(this.prChoiceNote(3.5, 36, 36));
		tree.applySpan(2, 4);
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("drums", config.id, tree.allNotes, 0, 3, tree.root);
		this.assertEquals(document.lastInserted.find("Prand(").notNil, true, "the in-loop part of the choice is written");
		placed = DrumPattern.from(prSequencer.prSequenceAt(\drums).pattern, UnoDrum.drumMappings);
		this.assert(placed.notNil, "the clipped choice reloads as a drum pattern", true);
		this.assertEquals(placed.duration, 3, "the written phrase stops at the loop");
		this.assertEquals(placed.structure[\children][0][\choice][\duration], 1, "the choice is written only up to the loop");
		this.assertEquals(
			placed.structure[\children][0][\choice][\options][0][\notes].collect({ |note| note[\startTime] }),
			[0],
			"the hit past the loop is left out of the written option"
		);
	}

	test_write_drumChoiceThatStartsAtTheLoopEndIsOmitted {
		var config, document, tree, writer;
		config = this.prSynth;
		tree = PianoRollChoiceTree(nil, 0.25);
		tree.root.addNote(this.prChoiceNote(0, 36, 36));
		tree.applySpan(4, 6);
		document = PatternWriterTestDocument.new;
		writer = this.prWriter(document);
		writer.write("drums", config.id, tree.allNotes, 0, 4, tree.root);
		this.assertEquals(document.lastInserted.find("Prand(").isNil, true, "a choice that starts at the loop end is not written");
	}

	prOnePartChoiceText {
		^(
			"Pseq([\n"
			++ "\tPbind(\n"
			++ "\t\t\\midinote, Pseq([75,75,75]),\n"
			++ "\t\t\\amp, 1,\n"
			++ "\t\t\\dur, 1,\n"
			++ "\t\t\\legato, 0.5\n"
			++ "\t),\n"
			++ "\tPrand([\n"
			++ "\t\tPbind(\n"
			++ "\t\t\t\\midinote, Pseq([74]),\n"
			++ "\t\t\t\\amp, 1,\n"
			++ "\t\t\t\\dur, 1,\n"
			++ "\t\t\t\\legato, 0.5\n"
			++ "\t\t),\n"
			++ "\t\tPbind(\n"
			++ "\t\t\t\\midinote, Pseq([76]),\n"
			++ "\t\t\t\\amp, 1,\n"
			++ "\t\t\t\\dur, 1,\n"
			++ "\t\t\t\\legato, 0.5\n"
			++ "\t\t)\n"
			++ "\t])\n"
			++ "])"
		);
	}

	prPbindBlock {
		|indent, midinote|
		var key;
		key = indent ++ "\t";
		^(
			indent ++ "Pbind(\n"
			++ key ++ "\\midinote, " ++ midinote ++ ",\n"
			++ key ++ "\\amp, 1,\n"
			++ key ++ "\\dur, 1,\n"
			++ key ++ "\\legato, 0.5\n"
			++ indent ++ ")"
		);
	}

	prTwoPartChoiceText {
		var deep, mid;
		mid = "\t\t";
		deep = "\t\t\t";
		^(
			"Pseq([\n"
			++ "\tPpar([\n"
			++ this.prPbindBlock(mid, "Pseq([75,75,75])") ++ ",\n"
			++ this.prPbindBlock(mid, "Pseq([78,78,78])") ++ "\n"
			++ "\t]),\n"
			++ "\tPrand([\n"
			++ "\t\tPpar([\n"
			++ this.prPbindBlock(deep, "Pseq([74])") ++ ",\n"
			++ this.prPbindBlock(deep, "Pseq([77])") ++ "\n"
			++ "\t\t]),\n"
			++ "\t\tPpar([\n"
			++ this.prPbindBlock(deep, "Pseq([76])") ++ ",\n"
			++ this.prPbindBlock(deep, "Pseq([79])") ++ "\n"
			++ "\t\t])\n"
			++ "\t])\n"
			++ "])"
		);
	}

	prWholeChoiceText {
		^(
			"Prand([\n"
			++ this.prPbindBlock("\t", "Pseq([74,74,74,74])") ++ ",\n"
			++ this.prPbindBlock("\t", "Pseq([75,75,75,75])") ++ "\n"
			++ "])"
		);
	}
}
