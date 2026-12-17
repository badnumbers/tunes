FxBankEffectUnitTests : BNUnitTest {
	test_mapsSynthValue_acceptsNumbersInsideAKnobRange {
		this.assert(FxBankGain.mapsSynthValue(\gain, 0.25), "the bottom of the range maps");
		this.assert(FxBankGain.mapsSynthValue(\gain, 1.5), "a value inside the range maps");
		this.assert(FxBankGain.mapsSynthValue(\gain, 4), "the top of the range maps");
		this.assertEquals(FxBankGain.mapsSynthValue(\gain, 0.2), false, "a value below the range does not map");
		this.assertEquals(FxBankGain.mapsSynthValue(\gain, 5), false, "a value above the range does not map");
		this.assertEquals(FxBankGain.mapsSynthValue(\missing, 1), false, "an unknown name does not map");
	}

	test_mapsSynthValue_acceptsOnlyRealDelayChoices {
		var spec;
		spec = FxBankDelay.controlProperties.detect({ |prop| prop[0] == \leftdelay })[2];
		this.assert(FxBankDelay.mapsSynthValue(\leftdelay, 0.5), "menu 2 is the synth value 0.5");
		this.assert(FxBankDelay.mapsSynthValue(\leftdelay, 2), "menu 8 is the synth value 2");
		this.assertEquals(FxBankDelay.mapsSynthValue(\leftdelay, 0.51), false, "a near miss does not snap to a choice");
		this.assertEquals(spec.map(8), 0.5, "menu index 8 maps to 0.5");
		this.assertEquals(spec.map(14), 2, "the last menu index maps to 2");
	}
}
