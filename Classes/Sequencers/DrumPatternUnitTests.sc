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

	test_from_shortVoice {
		var placed;
		placed = DrumPattern.from(Ppar([
			Pbind(\midinote, Pseq([36], 2), \dur, 1, \amp, 1),
			Pbind(\midinote, Pseq([38], 4), \dur, 1, \amp, 1)
		]), this.prKit);
		this.assertEquals(placed, nil, "a shorter parallel voice is refused");
	}
}
