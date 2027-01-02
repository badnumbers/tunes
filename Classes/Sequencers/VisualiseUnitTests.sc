VisualiseUnitTests : BNUnitTest {
	prSortedSynths {
		var configs;
		configs = Config.hardwareSynthesizers.asArray;
		^configs.sort({ |left, right|
			left.lowerMidiChannel <= right.lowerMidiChannel;
		});
	}

	prUnmatchedChannel {
		^(0..15).detect({ |chan|
			Config.hardwareSynthesizerForChannel(chan).isNil;
		});
	}

	test_channelHolds_helixKeepsLastNoteOn {
		var first, second, synths, view;
		synths = this.prSortedSynths;
		this.assertEquals(synths.size >= 2, true, "the configuration has at least two hardware synths");
		first = synths[0];
		second = synths[1];
		view = Visualise();
		view.showing_(true);
		view.noteOn(60, first.midiChannels[0]);
		this.assertEquals(view.prHelixLitColour(60), first.colour, "the first holder colours the helix bead");
		view.noteOn(60, second.midiChannels[0]);
		this.assertEquals(view.prHelixLitColour(60), second.colour, "the most recent note-on colours the helix bead");
		view.noteOff(60, second.midiChannels[0]);
		this.assertEquals(view.prHelixLitColour(60), first.colour, "releasing the latest holder falls back to the remaining holder");
		view.showing_(false);
		0.05.wait;
		view.freeMidi;
		view.view.remove;
	}

	test_channelHolds_secondChannelUsesTheSameSynthColour {
		var synth, view;
		synth = Config.hardwareSynthesizers.detect({ |config| config.midiChannels.size > 1 });
		this.assertEquals(synth.notNil, true, "the configuration has a synth with more than one MIDI channel");
		view = Visualise();
		view.showing_(true);
		view.noteOn(60, synth.midiChannels[1]);
		this.assertEquals(view.prSliceColours(60), [synth.colour], "a note on the second channel uses that synth's colour");
		view.showing_(false);
		0.05.wait;
		view.freeMidi;
		view.view.remove;
	}

	test_channelHolds_slicesFollowLowerMidiChannel {
		var first, second, synths, unmatched, view;
		synths = this.prSortedSynths;
		this.assertEquals(synths.size >= 2, true, "the configuration has at least two hardware synths");
		first = synths[0];
		second = synths[1];
		unmatched = this.prUnmatchedChannel;
		this.assertEquals(unmatched.notNil, true, "the configuration leaves one MIDI channel unmatched");
		view = Visualise();
		view.showing_(true);
		view.noteOn(60, second.midiChannels[0]);
		view.noteOn(60, first.midiChannels[0]);
		view.noteOn(60, unmatched);
		this.assertEquals(
			view.prSliceColours(60),
			[first.colour, second.colour, Color.fromHexString("#e39b2b")],
			"grid and spiral slices follow lower MIDI channel, then unmatched amber"
		);
		view.noteOff(60, first.midiChannels[0]);
		this.assertEquals(
			view.prSliceColours(60),
			[second.colour, Color.fromHexString("#e39b2b")],
			"releasing one synth leaves the remaining slices in channel order"
		);
		view.showing_(false);
		this.assertEquals(view.prSliceColours(60), [], "hiding clears every slice");
		0.05.wait;
		view.freeMidi;
		view.view.remove;
	}

	test_hidden_ignoresNoteOnAndClearsOnHide {
		var view;
		view = Visualise();
		this.assertEquals(view.prHold(60), 0, "a new page is dark");
		view.noteOn(60);
		this.assertEquals(view.prHold(60), 0, "a hidden page ignores note-on");
		view.showing_(true);
		view.noteOn(60);
		view.noteOn(64);
		this.assertEquals(view.prHold(60), 1, "a note-on while showing lights that key");
		this.assertEquals(view.prSliceColours(60), [Color.fromHexString("#e39b2b")], "a note-on with no channel stays amber");
		view.noteOn(60);
		this.assertEquals(view.prHold(60), 2, "overlapping note-ons accumulate");
		view.noteOff(60);
		this.assertEquals(view.prHold(60), 1, "one note-off leaves the key lit");
		view.noteOn(200);
		this.assertEquals(view.prHold(60), 1, "a note outside the range is ignored");
		view.showing_(false);
		this.assertEquals(view.prHold(60), 0, "hiding clears lit keys");
		this.assertEquals(view.prHold(64), 0, "hiding clears every lit key");
		view.noteOn(60);
		this.assertEquals(view.prHold(60), 0, "a note-on after hiding stays dark");
		0.05.wait;
		view.freeMidi;
		view.view.remove;
	}
}
