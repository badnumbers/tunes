DrumPatternUnitTests : BNUnitTest {
	prKit {
		^UnoDrum.drumMappings;
	}

	test_from_equalVoices {
		var hats, kicks, placed, quarterAndSixteenth;
		placed = DrumPattern.from(Ppar([
			Pbind(\midinote, Pseq([36, \], 8), \dur, 0.25, \amp, 1),
			Pbind(\midinote, Pseq([38, \, \, \], 4), \dur, 0.25, \amp, 0.5)
		]), this.prKit);
		this.assertEquals(placed.duration, 4, "both voices last four quarter notes");
		kicks = placed.notes.select({ |note| note[\noteNumber] == 36 });
		hats = placed.notes.select({ |note| note[\noteNumber] == 38 });
		this.assertEquals(kicks.size, 8, "rests in the kick voice emit no hit");
		this.assertEquals(kicks[1][\startTime], 0.5, "the second kick is one eighth later");
		this.assertEquals(kicks[0][\velocity], 127, "amp 1 is velocity 127");
		this.assertEquals(hats.size, 4, "the snare voice keeps its four hits");
		this.assertEquals(hats[0][\velocity], 64, "amp 0.5 is velocity 64");
		quarterAndSixteenth = DrumPattern.from(Ppar([
			Pbind(\midinote, Pseq([36], 4), \dur, 1, \amp, 1),
			Pbind(\midinote, Pseq([42], 16), \dur, 0.25, \amp, 1)
		]), this.prKit);
		this.assertEquals(quarterAndSixteenth.duration, 4, "a quarter-note voice matches sixteen 16ths");
		this.assertEquals(quarterAndSixteenth.notes.size, 20, "both voices are kept");
	}

	test_from_offGridOnset {
		var placed;
		placed = DrumPattern.from(Pbind(
			\midinote, Pseq([\, 36]),
			\dur, Pseq([0.125, 0.875]),
			\amp, 1
		), this.prKit);
		this.assertEquals(placed, nil, "an onset between 16ths is refused");
	}

	test_from_outsideTheKit {
		var placed;
		placed = DrumPattern.from(Pbind(\midinote, Pseq([60], 4), \dur, 1, \amp, 1), this.prKit);
		this.assertEquals(placed, nil, "a note that is not in the kit is refused");
	}

	test_from_changesNoteNumber {
		var placed;
		placed = DrumPattern.from(Pbind(\midinote, Pseq([36, 38], 2), \dur, 1, \amp, 1), this.prKit);
		this.assertEquals(placed, nil, "one voice that changes drum is refused");
	}

	test_from_notAWholeNumberOfQuarterNotes {
		var placed;
		placed = DrumPattern.from(Pbind(\midinote, Pseq([36], 6), \dur, 0.25, \amp, 1), this.prKit);
		this.assertEquals(placed, nil, "a phrase of six 16ths is refused");
	}

	test_from_choiceKeepsBothOptions {
		var kicks, placed, snares;
		placed = DrumPattern.from(Prand([
			Pbind(\midinote, Pseq([36, 36, 36, 36], 1), \dur, 1, \amp, 1),
			Pbind(\midinote, Pseq([38, 38, 38, 38], 1), \dur, 1, \amp, 1)
		], 1), this.prKit);
		this.assert(placed.notNil, "a choice of two whole-quarter voices is accepted", true);
		this.assertEquals(placed.duration, 4, "the choice lasts four beats");
		this.assertEquals(placed.structure[\kind], \choice, "the structure is a choice");
		this.assertEquals(placed.structure[\options].size, 2, "both options are kept");
		kicks = placed.notes.select({ |note| note[\noteNumber] == 36 });
		snares = placed.structure[\options][1][\notes].select({ |note| note[\noteNumber] == 38 });
		this.assertEquals(kicks.size, 4, "the showing option is option 1");
		this.assertEquals(snares.size, 4, "option 2 keeps its hits");
	}

	test_from_nestedChoice {
		var placed;
		placed = DrumPattern.from(Pseq([
			Pbind(\midinote, Pseq([36], 4), \dur, 1, \amp, 1),
			Prand([
				Pbind(\midinote, Pseq([42], 4), \dur, 1, \amp, 1),
				Pbind(\midinote, Pseq([46], 4), \dur, 1, \amp, 1)
			], 1)
		], 1), this.prKit);
		this.assert(placed.notNil, "a phrase split by a choice is accepted", true);
		this.assertEquals(placed.duration, 8, "the two spans add up to eight beats");
		this.assertEquals(placed.structure[\kind], \span, "the root is a span");
		this.assertEquals(placed.structure[\children].size, 1, "the second span is a child choice");
		this.assertEquals(placed.structure[\children][0][\at], 4, "the choice starts at beat 4");
		this.assertEquals(placed.notes.size, 8, "option 1 contributes the kick and the closed hat");
	}

	test_from_choiceThatChangesDrum {
		var placed;
		placed = DrumPattern.from(Prand([
			Pbind(\midinote, Pseq([36, 38], 2), \dur, 1, \amp, 1),
			Pbind(\midinote, Pseq([42], 4), \dur, 1, \amp, 1)
		], 1), this.prKit);
		this.assertEquals(placed, nil, "a choice option that changes drum is refused");
	}

	test_from_choiceOffTheGrid {
		var placed;
		placed = DrumPattern.from(Prand([
			Pbind(\midinote, Pseq([\, 36]), \dur, Pseq([0.125, 3.875]), \amp, 1),
			Pbind(\midinote, Pseq([38], 4), \dur, 1, \amp, 1)
		], 1), this.prKit);
		this.assertEquals(placed, nil, "a choice onset between 16ths is refused");
	}

	test_from_shortVoice {
		var placed;
		placed = DrumPattern.from(Ppar([
			Pbind(\midinote, Pseq([36], 2), \dur, 1, \amp, 1),
			Pbind(\midinote, Pseq([38], 4), \dur, 1, \amp, 1)
		]), this.prKit);
		this.assertEquals(placed, nil, "a shorter parallel voice is refused");
	}
}
