HardwareSynthesizerConfigUnitTests : BNUnitTest {
	prConfig {
		|id, midiChannels, colour|
		^HardwareSynthesizerConfig(id, Dx7, midiChannels, [0], colour);
	}

	test_colour_hexOverrideWins {
		var config, override;
		override = Color.fromHexString("c45c26");
		config = this.prConfig(\jx03, [5], override);
		this.assertEquals(config.colour, override, "a stored hex colour is used instead of the palette rotation");
	}

	test_colour_invalidHexIsNil {
		this.assertEquals(HardwareSynthesizerConfig.colourFromHex("not-a-colour"), nil, "an invalid hex string is refused");
		this.assertEquals(HardwareSynthesizerConfig.colourFromHex("12345"), nil, "a short hex string is refused");
		this.assertEquals(HardwareSynthesizerConfig.colourFromHex(12), nil, "a non-string colour is refused");
	}

	test_colour_omittedUsesLowerChannelRotation {
		var palette;
		palette = GuiPalette.default;
		this.assertEquals(this.prConfig(\td3, [0]).colour, palette.colour1, "1-based channel 1 is colour1");
		this.assertEquals(this.prConfig(\jp08, [4]).colour, palette.colour5, "1-based channel 5 is colour5");
		this.assertEquals(this.prConfig(\jx03, [5]).colour, palette.colour1, "1-based channel 6 is colour1");
		this.assertEquals(this.prConfig(\rev2, [13, 12]).colour, palette.colour3, "the lower of two channels chooses the rotation");
	}

	test_colourFromHex_acceptsEightDigitHex {
		var colour;
		colour = HardwareSynthesizerConfig.colourFromHex("ffc534ff");
		this.assertEquals(colour.red, Color.fromHexString("ffc534").red, "an eight-digit colour keeps the red channel");
		this.assertEquals(colour.green, Color.fromHexString("ffc534").green, "an eight-digit colour keeps the green channel");
		this.assertEquals(colour.blue, Color.fromHexString("ffc534").blue, "an eight-digit colour keeps the blue channel");
		this.assertEquals(colour.alpha, 1, "a trailing ff alpha is fully opaque");
		this.assertEquals(HardwareSynthesizerConfig.colourFromHex("#006a8aff").blue, Color.fromHexString("006a8a").blue, "an eight-digit colour may start with a hash");
	}

	test_colourFromHex_acceptsHashPrefix {
		var colour;
		colour = HardwareSynthesizerConfig.colourFromHex("#c45c26");
		this.assertEquals(colour, Color.fromHexString("c45c26"), "a leading hash is accepted");
		this.assertEquals(HardwareSynthesizerConfig.colourFromHex("c45c26"), colour, "a hex string without a hash is accepted");
	}

	test_hardwareSynthesizerForChannel_findsASecondChannel {
		var found, synth;
		synth = Config.hardwareSynthesizers.detect({ |config| config.midiChannels.size > 1 });
		this.assertEquals(synth.notNil, true, "the configuration has a synth with more than one MIDI channel");
		found = Config.hardwareSynthesizerForChannel(synth.midiChannels[1]);
		this.assertEquals(found.id, synth.id, "lookup by the second MIDI channel finds that synth");
		this.assertEquals(found.colour, synth.colour, "the second channel uses the same synth colour");
	}

	test_lowerMidiChannel_isTheLowestStoredChannel {
		this.assertEquals(this.prConfig(\rev2, [13, 12]).lowerMidiChannel, 12, "the lower stored channel is returned");
	}
}
