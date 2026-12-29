SequenceLengthControlUnitTests : BNUnitTest {
	test_isIntegerBeats {
		this.assert(SequenceLengthControl.isIntegerBeats(4), "4 is an integer beat count", true);
		this.assert(SequenceLengthControl.isIntegerBeats(4.0), "4.0 is an integer beat count", true);
		this.assert(SequenceLengthControl.isIntegerBeats(3.5).not, "3.5 is not an integer beat count", true);
		this.assert(SequenceLengthControl.isIntegerBeats(nil).not, "nil is not an integer beat count", true);
	}

	test_parseLength_acceptsIntegersInRange {
		this.assertEquals(SequenceLengthControl.parseLength("1", nil), 1, "1 is the minimum");
		this.assertEquals(SequenceLengthControl.parseLength("4", nil), 4, "a typical drum length is accepted");
		this.assertEquals(SequenceLengthControl.parseLength("256", 8), 256, "the typed maximum is accepted");
	}

	test_parseLength_rejectsInvalidText {
		this.assertEquals(SequenceLengthControl.parseLength("3.5", nil), nil, "a fraction is refused");
		this.assertEquals(SequenceLengthControl.parseLength("0", nil), nil, "0 is refused");
		this.assertEquals(SequenceLengthControl.parseLength("", nil), nil, "empty text is refused");
		this.assertEquals(SequenceLengthControl.parseLength("8 beats", nil), nil, "trailing words are refused");
	}

	test_parseLength_typedMaximum {
		this.assertEquals(SequenceLengthControl.parseLength("257", nil), nil, "a typed length above the maximum is refused");
		this.assertEquals(SequenceLengthControl.parseLength("300", 300), 300, "a loaded length above the maximum may stay");
		this.assertEquals(SequenceLengthControl.parseLength("280", 300), 280, "a loaded length above the maximum may be reduced");
		this.assertEquals(SequenceLengthControl.parseLength("301", 300), nil, "a loaded length above the maximum may not be increased");
	}
}
