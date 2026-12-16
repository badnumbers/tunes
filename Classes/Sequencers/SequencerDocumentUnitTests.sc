SequencerDocumentUnitTests : BNUnitTest {
	test_prTextWithPattern_empty_createsSectionAtStart {
		var call, result;
		call = "Seq().addMidiSequence(\\a, ~x, Pbind(\\dur, 1));";
		result = SequencerDocument.prTextWithPattern("", "note patterns", call);
		this.assertEquals(
			result,
			"( // note patterns\n" ++ call ++ "\n)\n",
			"an empty file starts with the note patterns section"
		);
	}

	test_prTextWithPattern_headerAfterNewline_appendsInsideThatSection {
		var first, result, second, text;
		first = "Seq().addMidiSequence(\\a, ~x, Pbind(\\dur, 1));";
		second = "Seq().addMidiSequence(\\b, ~y, Pbind(\\dur, 2));";
		text = "// tempo\n\n( // note patterns\n" ++ first ++ "\n)\n";
		result = SequencerDocument.prTextWithPattern(text, "note patterns", second);
		this.assertEquals(
			result,
			"// tempo\n\n( // note patterns\n" ++ first ++ "\n" ++ second ++ "\n)\n",
			"a header after a newline is the section, and the new call follows with one newline"
		);
	}

	test_prTextWithPattern_afterPrecedingSection_oneBlankLine {
		var call, compose, note, result;
		call = "Seq().addMidiSequence(\\a, ~x, Pbind(\\dur, 1));";
		compose = "Seq().compose(\\song, Pseq([Seq().pat(\\a)]));";
		note = "( // note patterns\n" ++ call ++ "\n)\n";
		result = SequencerDocument.prTextWithPattern(note, "composed patterns", compose);
		this.assertEquals(
			result,
			note ++ "\n( // composed patterns\n" ++ compose ++ "\n)\n",
			"a missing section is created after the preceding section, with one blank line"
		);
	}

	test_prTextWithPattern_beforeFollowingSection_oneBlankLine {
		var compose, fx, result;
		compose = "Seq().compose(\\song, Pseq([1]));";
		fx = "( // fx\n)\n";
		result = SequencerDocument.prTextWithPattern(fx, "composed patterns", compose);
		this.assertEquals(
			result,
			"\n( // composed patterns\n" ++ compose ++ "\n)\n\n" ++ fx,
			"a missing section is created before the following section, with one blank line on each side"
		);
	}

	test_prTextWithPattern_notePatterns_beforeComposedPatterns {
		var call, composed, result;
		call = "Seq().addMidiSequence(\\a, ~x, Pbind(\\dur, 1));";
		composed = "( // composed patterns\nSeq().compose(\\song, Pseq([1]));\n)\n";
		result = SequencerDocument.prTextWithPattern(composed, "note patterns", call);
		this.assertEquals(
			result,
			"\n( // note patterns\n" ++ call ++ "\n)\n\n" ++ composed,
			"note patterns are inserted before composed patterns when setup is absent"
		);
	}

	test_prTextWithPattern_appendsAtEndWhenNeighboursAreMissing {
		var call, result;
		call = "Seq().addMidiSequence(\\a, ~x, Pbind(\\dur, 1));";
		result = SequencerDocument.prTextWithPattern("// tempo\n", "note patterns", call);
		this.assertEquals(
			result,
			"// tempo\n\n( // note patterns\n" ++ call ++ "\n)\n",
			"with neither neighbour present, the section is appended after one blank line"
		);
	}

	test_prTextWithPattern_appendsWithoutABlankLine {
		var first, result, second;
		first = "Seq().addMidiSequence(\\a, ~x, Pbind(\\dur, 1));";
		second = "Seq().addMidiSequence(\\b, ~y, Pbind(\\dur, 2));";
		result = SequencerDocument.prTextWithPattern("", "note patterns", first);
		result = SequencerDocument.prTextWithPattern(result, "note patterns", second);
		this.assertEquals(
			result,
			"( // note patterns\n" ++ first ++ "\n" ++ second ++ "\n)\n",
			"a new call follows the previous one with a single newline"
		);
	}

	test_prTextWithPattern_commentParensDoNotEndTheSection {
		var call, result, second;
		call = "Seq().addMidiSequence(\\main1, ~rev2, Pbind(\n\t\\dur, 1 // (comment)\n));";
		second = "Seq().addMidiSequence(\\b, ~y, Pbind(\\dur, 2));";
		result = SequencerDocument.prTextWithPattern("", "note patterns", call);
		result = SequencerDocument.prTextWithPattern(result, "note patterns", second);
		this.assertEquals(
			result,
			"( // note patterns\n" ++ call ++ "\n" ++ second ++ "\n)\n",
			"a parenthesis inside a comment does not close the section"
		);
	}

	test_prTextWithPattern_replacesSameIdInsideSectionOnly {
		var fresh, inside, outside, result, text;
		outside = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 1));\n";
		inside = "Seq().addMidiSequence(\\arp, ~x, Pbind(\\dur, 2));";
		fresh = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 9));";
		text = outside ++ "( // note patterns\n" ++ inside ++ "\n)\n";
		result = SequencerDocument.prTextWithPattern(text, "note patterns", fresh);
		this.assertEquals(
			result,
			outside ++ "( // note patterns\n" ++ inside ++ "\n" ++ fresh ++ "\n)\n",
			"an id outside the section is left in place and the new call is appended"
		);
	}

	test_prTextWithPattern_replacesOnlyTheMatchingCall {
		var fresh, kept, old, result;
		old = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 1));";
		kept = "Seq().addMidiSequence(\\arp, ~x, Pbind(\\dur, 2));";
		fresh = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 9));";
		result = SequencerDocument.prTextWithPattern(
			"( // note patterns\n" ++ old ++ "\n" ++ kept ++ "\n)\n",
			"note patterns",
			fresh
		);
		this.assertEquals(
			result,
			"( // note patterns\n" ++ fresh ++ "\n" ++ kept ++ "\n)\n",
			"replacing one id leaves the other call in the section"
		);
	}

	test_prTextWithPattern_replacesTheLaterCallWithTheSameId {
		var first, fresh, result, second, text;
		first = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 1));";
		second = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 2));";
		fresh = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 9));";
		text = "( // note patterns\n" ++ first ++ "\n" ++ second ++ "\n)\n";
		result = SequencerDocument.prTextWithPattern(text, "note patterns", fresh);
		this.assertEquals(
			result,
			"( // note patterns\n" ++ first ++ "\n" ++ fresh ++ "\n)\n",
			"the later call with that id inside the section is replaced"
		);
	}

	test_prTextWithPattern_replacesQuotedId {
		var fresh, old, result;
		old = "Seq().addMidiSequence('my verse', ~rev, Pbind(\\dur, 1));";
		fresh = "Seq().addMidiSequence('my verse', ~rev, Pbind(\\dur, 9));";
		result = SequencerDocument.prTextWithPattern(
			"( // note patterns\n" ++ old ++ "\n)\n",
			"note patterns",
			fresh
		);
		this.assertEquals(
			result,
			"( // note patterns\n" ++ fresh ++ "\n)\n",
			"a quoted id matches the symbol inside the section"
		);
	}

	test_prPatternCallRange_composeAndAddMidiSequence_laterCallWins {
		var add, compose, range, text;
		add = "Seq().addMidiSequence(\\song, ~x, Pbind(\\dur, 1));";
		compose = "Seq().compose(\\song, Pseq([Seq().pat(\\a)]));";
		text = add ++ "\n" ++ compose;
		range = SequencerDocument.prPatternCallRange(text, \song);
		this.assertEquals(range, [add.size + 1, text.size], "a later compose call wins");
		text = compose ++ "\n" ++ add;
		range = SequencerDocument.prPatternCallRange(text, \song);
		this.assertEquals(range, [compose.size + 1, text.size], "a later addMidiSequence call wins");
	}

	test_prPatternCallRange_lastCallWinsAndQuotedIdMatches {
		var first, range, second, text;
		first = "Seq().addMidiSequence(\\arp, ~x, Pbind(\\dur, 1));";
		second = "Seq().addMidiSequence('arp', ~y, Pbind(\\dur, 2));";
		text = first ++ "\n" ++ second;
		range = SequencerDocument.prPatternCallRange(text, \arp);
		this.assertEquals(range, [first.size + 1, text.size], "the later call for that id is the one selected");
		text = "Seq().addMidiSequence('my verse', ~x, Pbind(\\dur, 1));";
		this.assertEquals(SequencerDocument.prPatternCallRange(text, 'my verse'), [0, text.size], "a quoted id matches the symbol");
		text = "Seq().addMidiSequence(\\arpeggio, ~x, Pbind(\\dur, 1));";
		this.assertEquals(SequencerDocument.prPatternCallRange(text, \arp), nil, "a longer id is not a match");
	}

	test_prPatternCallRange_selectsMatchingCall {
		var first, range, second, text;
		first = "Seq().addMidiSequence(\\arp, ~x, Pbind(\\dur, 1));";
		second = "Seq().addMidiSequence(\\verse, ~y, Ppar([\n\tPbind(\\dur, 2)\n]));";
		text = first ++ "\n" ++ second ++ "\n// keep";
		range = SequencerDocument.prPatternCallRange(text, \verse);
		this.assertEquals(range, [first.size + 1, first.size + 1 + second.size], "the range covers that call, including its semicolon");
		this.assertEquals(SequencerDocument.prPatternCallRange(text, \missing), nil, "an unknown id has no range");
	}

	test_prPatternNotFoundWarning_namesTheId {
		this.assertEquals(
			SequencerDocument.prPatternNotFoundWarning(\verse),
			"The pattern with ID verse was not found in the sequencer's document."
		);
		this.assertEquals(
			SequencerDocument.prPatternNotFoundWarning('my verse'),
			"The pattern with ID my verse was not found in the sequencer's document."
		);
	}

	test_prTextWithChipOrigins_appendsTrailer {
		var call, result, text, trailer;
		call = "Seq().arrange((\n\t\\arp: 40@30,\n\t\\verse: 180@90\n));";
		trailer = "// arranger layout\n(\n" ++ call ++ "\n)\n";
		text = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 1));\n";
		result = SequencerDocument.prTextWithChipOrigins(text, (\verse: 180@90, \arp: 40@30));
		this.assertEquals(result, text ++ trailer, "a file that already ends in a newline gets the trailer after it");
		this.assert(result.contains("\\arp: 40@30,\n\t\\verse:"), "keys are sorted by their string");
		text = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 1));";
		result = SequencerDocument.prTextWithChipOrigins(text, (\arp: 40@30, \verse: 180@90));
		this.assertEquals(result, text ++ "\n" ++ trailer, "a file that does not end in a newline gets one before the trailer");
		result = SequencerDocument.prTextWithChipOrigins(nil, (\arp: 40@30, \verse: 180@90));
		this.assertEquals(result, trailer, "nil text becomes the trailer with no leading newline");
	}

	test_prTextWithChipOrigins_quotesIdWithSpace {
		var result;
		result = SequencerDocument.prTextWithChipOrigins("", ('my verse': 10@20));
		this.assertEquals(
			result,
			"// arranger layout\n(\nSeq().arrange((\n\t'my verse': 10@20\n));\n)\n",
			"an id with a space is written in single quotes"
		);
	}

	test_prTextWithChipOrigins_replacesExistingCall {
		var call, old, pattern, result, text;
		pattern = "Seq().addMidiSequence(\\verse, ~rev, Pbind(\\dur, 1));\n";
		old = "Seq().arrange((\n\t\\old: 1@1\n));";
		call = "Seq().arrange((\n\t\\arp: 40@30,\n\t\\verse: 180@90\n));";
		text = pattern ++ "\n" ++ old ++ "\n// keep\n";
		result = SequencerDocument.prTextWithChipOrigins(text, (\verse: 180@90, \arp: 40@30));
		this.assertEquals(result, pattern ++ "\n" ++ call ++ "\n// keep\n", "only the arrange call is replaced");
		this.assert(result.beginsWith(pattern), "pattern text in front is unchanged");
	}
}
