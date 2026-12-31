CompositionNotesUnitTests : BNUnitTest {
	prSynthIds {
		var ids;
		ids = List.new;
		Config.hardwareSynthesizers.do({
			|item|
			if (item.midiChannels.size > 0, {
				ids.add(item.id);
			});
		});
		^ids.asArray;
	}

	prTwoChannels {
		var first, ids, second;
		ids = this.prSynthIds;
		first = Synths(ids[0]).midiChannel;
		if (ids.size > 1, {
			second = Synths(ids[1]).midiChannel;
		}, {
			second = first;
		});
		^[first, second];
	}

	test_from_pparKeepsChannelsAndParallelStarts {
		var channels, placed, sequencer, synthIds;
		synthIds = this.prSynthIds;
		channels = this.prTwoChannels;
		sequencer = Sequencer();
		sequencer.addMidiSequence(\bass, synthIds[0], Pbind(\midinote, Pseq([36], 1), \dur, 2, \legato, 1));
		if (synthIds.size > 1, {
			sequencer.addMidiSequence(\chords, synthIds[1], Pbind(\midinote, Pseq([60], 1), \dur, 1, \legato, 1));
		}, {
			sequencer.addMidiSequence(\chords, synthIds[0], Pbind(\midinote, Pseq([60], 1), \dur, 1, \legato, 1));
		});
		sequencer.compose(\song, Ppar([sequencer.pat(\bass), sequencer.pat(\chords)]));
		placed = CompositionNotes.from(sequencer, \song);
		this.assert(placed.notNil, "a finite Ppar of viewable leaves can be stepped");
		this.assertEquals(placed.duration, 2, "parallel duration is the longer leaf");
		this.assertEquals(placed.notes.size, 2, "each leaf contributes its notes");
		this.assertEquals(placed.notes[0][\startTime], 0, "the first leaf starts at 0");
		this.assertEquals(placed.notes[1][\startTime], 0, "the second leaf starts at 0");
		this.assertEquals(placed.notes[0][\midiChannel], channels[0], "the first leaf keeps its synth channel");
		this.assertEquals(placed.notes[1][\midiChannel], channels[1], "the second leaf keeps its synth channel");
		this.assertEquals(placed.notes[0][\noteNumber], 36, "the bass note is kept");
		this.assertEquals(placed.notes[1][\noteNumber], 60, "the chord note is kept");
	}

	test_from_pseqOffsetsLaterLeaves {
		var placed, sequencer, synthId;
		synthId = this.prSynthIds[0];
		sequencer = Sequencer();
		sequencer.addMidiSequence(\verse, synthId, Pbind(\midinote, Pseq([60], 1), \dur, 2, \legato, 0.5));
		sequencer.addMidiSequence(\chorus, synthId, Pbind(\midinote, Pseq([64], 1), \dur, 1, \legato, 1));
		sequencer.compose(\song, Pseq([sequencer.pat(\verse), sequencer.pat(\chorus)], 1));
		placed = CompositionNotes.from(sequencer, \song);
		this.assertEquals(placed.duration, 3, "sequential duration is the sum of the leaves");
		this.assertEquals(placed.notes[0][\startTime], 0, "the first leaf stays at 0");
		this.assertEquals(placed.notes[0][\stopTime], 1, "legato still ends the first note inside its leaf");
		this.assertEquals(placed.notes[1][\startTime], 2, "the second leaf is offset by the first duration");
		this.assertEquals(placed.notes[1][\stopTime], 3, "the second leaf stop time is offset too");
	}

	test_from_nestedCompositionAndMidiLeaf {
		var placed, sequencer, synthId;
		synthId = this.prSynthIds[0];
		sequencer = Sequencer();
		sequencer.addMidiSequence(\verse, synthId, Pbind(\midinote, Pseq([62], 1), \dur, 1, \legato, 1));
		sequencer.compose(\inner, Pseq([sequencer.pat(\verse)], 1));
		sequencer.compose(\song, Pseq([sequencer.pat(\inner)], 1));
		placed = CompositionNotes.from(sequencer, \song);
		this.assertEquals(placed.notes.size, 1, "a nested composition expands its MIDI leaf");
		this.assertEquals(placed.notes[0][\noteNumber], 62, "the nested leaf keeps its pitch");
		placed = CompositionNotes.from(sequencer, \verse);
		this.assertEquals(placed.notes.size, 1, "a MIDI leaf id can be stepped on its own");
		this.assertEquals(placed.notes[0][\midiChannel], sequencer.midiChannelFor(\verse), "the MIDI leaf uses its synth channel");
		this.assertEquals(placed.notes[0][\sequenceId], \verse, "the MIDI leaf keeps its sequence id");
	}

	test_from_refusesMissingInfiniteUnviewableAndCycle {
		var placed, sequencer, synthId;
		synthId = this.prSynthIds[0];
		sequencer = Sequencer();
		this.assertEquals(CompositionNotes.from(sequencer, \missing), nil, "a missing id is refused");
		sequencer.addMidiSequence(\forever, synthId, Pbind(\midinote, 60, \dur, 1));
		sequencer.compose(\infiniteSong, Pseq([sequencer.pat(\forever)], 1));
		placed = CompositionNotes.from(sequencer, \infiniteSong);
		this.assertEquals(placed, nil, "an infinite leaf is refused");
		sequencer.addMidiSequence(\shape, synthId, Pwhite(60, 72, 4));
		sequencer.compose(\shapeSong, Pseq([sequencer.pat(\shape)], 1));
		this.assertEquals(CompositionNotes.from(sequencer, \shapeSong), nil, "an unviewable leaf is refused");
		sequencer.compose(\cycle, Pseq([sequencer.pat(\cycle)], 1));
		this.assertEquals(CompositionNotes.from(sequencer, \cycle), nil, "a cycle is refused");
		sequencer.compose(\endless, Pseq([sequencer.pat(\verse)], inf));
		this.assertEquals(CompositionNotes.from(sequencer, \endless), nil, "an infinite Pseq is refused");
	}

	prDrumAndMelodicIds {
		var drumConfig, melodicConfig;
		drumConfig = Config.hardwareSynthesizers.detect({ |item|
			item.synthesizerClass.isDrumMachine;
		});
		melodicConfig = Config.hardwareSynthesizers.detect({ |item|
			item.synthesizerClass.isDrumMachine.not and: { item.midiChannels.size > 0 };
		});
		^[drumConfig, melodicConfig];
	}

	test_from_skipsDrumLeavesAndKeepsOriginalTimes {
		var configs, placed, sequencer;
		configs = this.prDrumAndMelodicIds;
		this.assert(configs[0].notNil, "the configuration includes a drum machine");
		this.assert(configs[1].notNil, "the configuration includes a melodic synth");
		sequencer = Sequencer();
		sequencer.addMidiSequence(\bass, configs[1].id, Pbind(\midinote, Pseq([36], 1), \dur, 2, \legato, 0.5));
		sequencer.addMidiSequence(\kit, configs[0].id, Pbind(\midinote, Pseq([36], 1), \dur, 1, \legato, 1));
		sequencer.compose(\song, Pseq([sequencer.pat(\kit), sequencer.pat(\bass)], 1));
		placed = CompositionNotes.from(sequencer, \song);
		this.assert(placed.notNil, "a composition with a drum leaf can still be stepped");
		this.assertEquals(placed.notes.size, 1, "the drum leaf contributes no notes");
		this.assertEquals(placed.notes[0][\noteNumber], 36, "the melodic leaf is kept");
		this.assertEquals(placed.notes[0][\startTime], 1, "the drum leaf still offsets the later melodic leaf");
		this.assertEquals(placed.duration, 3, "the skipped drum leaf still counts toward duration");
		this.assertEquals(placed.notes[0][\originalStartTime], 1, "the original onset is stored for resnap");
		this.assertEquals(placed.notes[0][\originalStopTime], 2, "the original stop is stored for resnap");
		this.assertEquals(CompositionNotes.from(sequencer, \kit), nil, "a drum leaf on its own is refused");
	}
}
