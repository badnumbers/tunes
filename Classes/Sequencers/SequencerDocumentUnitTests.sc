SequencerDocumentUnitTests : BNUnitTest {

	test_prChoiceRange_countsPrandsInsideTheNamedCall {
		var inner, last, other, outer, select, text;
		other = "Seq().addMidiSequence(\\other, \\x, Prand([Pbind(), Pbind()]));";
		inner = "Prand([Pbind(), Pbind()])";
		outer = "Prand([\n\t\tPbind(\\dur, 1), // Prand([\n\t\tPseq([" ++ inner ++ "])\n\t])";
		last = "Prand([Pbind(\\midinote, Pseq([\\])), Pbind()])";
		text = other ++ "\nSeq().addMidiSequence(\\drums, \\x, Pseq([\n\t" ++ outer ++ ",\n\t" ++ last ++ "\n]));";
		select = {
			|index|
			var range;
			range = SequencerDocument.prChoiceRange(text, \drums, index, 3);
			text.copyRange(range[0], range[1] - 1);
		};
		this.assertEquals(select.value(0), outer, "the first Prand includes the one nested in it");
		this.assertEquals(select.value(1), inner, "a nested Prand comes before the next sibling, and a comment is not counted");
		this.assertEquals(select.value(2), last, "the sibling is last");
	}

	test_prChoiceRange_isNilWhenTheTextDoesNotMatch {
		var text;
		text = "Seq().addMidiSequence(\\drums, \\x, Prand([Pbind(), Pbind()]));";
		this.assertEquals(SequencerDocument.prChoiceRange(text, \drums, 0, 2), nil, "a different number of Prands has no range");
		this.assertEquals(SequencerDocument.prChoiceRange(text, \missing, 0, 1), nil, "an unknown id has no range");
	}

	test_prFormatFxNumber_printsIntegersAndDecimals {
		this.assertEquals(SequencerDocument.prFormatFxNumber(1), "1", "a whole number has no decimal");
		this.assertEquals(SequencerDocument.prFormatFxNumber(1.5), "1.5", "a decimal keeps its digits");
		this.assertEquals(SequencerDocument.prFormatFxNumber(-0.5), "-0.5", "a negative decimal keeps its sign");
		this.assertEquals(SequencerDocument.prFormatFxNumber(0.02), "0.02", "leading zeros after the point are kept");
		this.assertEquals(SequencerDocument.prFormatFxNumber(150.71318589), "150.71318589", "a frequency above 21 stays positive");
		this.assertEquals(SequencerDocument.prFormatFxNumber(3785.74406688), "3785.74406688", "a larger frequency keeps its digits");
		this.assertEquals(SequencerDocument.prFormatFxNumber(48000), "48000", "a whole frequency has no decimal");
		this.assert(FxBankNHHall.mapsSynthValue(\lowfreq, SequencerDocument.prFormatFxNumber(150.71318589).interpret), "the printed low frequency is a control value");
		this.assert(FxBankNHHall.mapsSynthValue(\hifreq, SequencerDocument.prFormatFxNumber(3785.74406688).interpret), "the printed high frequency is a control value");
	}

	test_prFormatFxNumber_roundTripsDelayChoices {
		var spec;
		spec = FxBankDelay.controlProperties.detect({ |prop| prop[0] == \leftdelay })[2];
		15.do({
			|index|
			var choice, parsed, printed;
			choice = spec.map(index);
			printed = SequencerDocument.prFormatFxNumber(choice);
			parsed = printed.interpret;
			this.assert(spec.mapsValue(parsed), "printed choice " ++ printed ++ " still maps");
			this.assert(FxBankDelay.mapsSynthValue(\leftdelay, parsed), "printed choice " ++ printed ++ " is a delay control value");
		});
	}

	test_prFxChainCall_writesHardwareAndMaster {
		var delay, gain, master, off;
		gain = FxInsert(FxBankGain, (gain: 1.5));
		delay = FxInsert(FxBankDelay, (drywet: -0.5, decay: 5, leftdelay: 0.5, rightdelay: 0.75, wander: 0.02), false);
		this.assertEquals(
			SequencerDocument.prFxChainCall(\microvolt, [gain, delay], true),
			"Seq().setFxChain(\\microvolt, [\n"
				++ "\tFxInsert(FxBankGain, (gain: 1.5)),\n"
				++ "\tFxInsert(FxBankDelay, (drywet: -0.5, decay: 5, leftdelay: 0.5, rightdelay: 0.75, wander: 0.02), enabled: false)\n"
				++ "], enabled: true);",
			"a hardware chain writes enabled and omits enabled on an insert that is on"
		);
		master = FxInsert(FxBankGain, (gain: 1));
		this.assertEquals(
			SequencerDocument.prFxChainCall(\master, [master], nil),
			"Seq().setFxChain(\\master, [\n\tFxInsert(FxBankGain, (gain: 1))\n]);",
			"master omits the chain enabled argument"
		);
		off = SequencerDocument.prFxChainCall(\rev2, [], false);
		this.assertEquals(off, "Seq().setFxChain(\\rev2, [], enabled: false);", "an empty chain is an empty list");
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

	test_prQueueCall_keepsOrderAndQuotesIds {
		var text;
		text = SequencerDocument.prQueueCall([(id: 'my verse', repeats: 2), (id: \arp, repeats: 1)]);
		this.assertEquals(
			text,
			"Seq().queue([\n\t(id: 'my verse', repeats: 2),\n\t(id: \\arp, repeats: 1)\n]);",
			"queue order is kept and an id with a space is quoted"
		);
		this.assertEquals(SequencerDocument.prQueueCall([]), "Seq().queue([]);", "an empty queue writes an empty list");
	}

	test_prTempoCall_printsWholeAndRoundedValues {
		this.assertEquals(SequencerDocument.prTempoCall(2), "Seq().tempo_(2);", "a whole tempo has no decimal");
		this.assertEquals(SequencerDocument.prTempoCall(1.75), "Seq().tempo_(1.75);", "a decimal tempo keeps its digits");
		this.assertEquals(SequencerDocument.prTempoCall(1.23456), "Seq().tempo_(1.235);", "tempo is rounded to 3 decimal places");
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

	test_prTextWithFxChain_afterComposedPatternsWhenQueueIsMissing {
		var call, composed, result;
		composed = "( // composed patterns\n)\n";
		call = "Seq().setFxChain(\\rev2, [], enabled: true);";
		result = SequencerDocument.prTextWithFxChain(composed, \rev2, call);
		this.assertEquals(
			result,
			composed ++ "\n( // fx\n" ++ call ++ "\n)\n",
			"fx still lands after composed patterns when the queue section is missing"
		);
	}

	test_prTextWithFxChain_createsTheSection {
		var call, result;
		call = "Seq().setFxChain(\\rev2, [], enabled: true);";
		result = SequencerDocument.prTextWithFxChain("", \rev2, call);
		this.assertEquals(
			result,
			"( // fx\n" ++ call ++ "\n)\n",
			"an empty file starts with the fx section"
		);
	}

	test_prTextWithFxChain_leavesACallOutsideTheSection {
		var call, outside, result;
		outside = "Seq().setFxChain(\\rev2, []);\n";
		call = "Seq().setFxChain(\\rev2, [], enabled: true);";
		result = SequencerDocument.prTextWithFxChain(outside, \rev2, call);
		this.assertEquals(
			result,
			outside ++ "\n( // fx\n" ++ call ++ "\n)\n",
			"a call outside the fx section is left in place"
		);
	}

	test_prTextWithFxChain_replacesTheLaterCallInsideTheSection {
		var first, fresh, result, second, text;
		first = "Seq().setFxChain(\\rev2, []);";
		second = "Seq().setFxChain(\\rev2, [], enabled: false);";
		fresh = "Seq().setFxChain(\\rev2, [], enabled: true);";
		text = "Seq().setFxChain(\\rev2, []);\n\n( // fx\n" ++ first ++ "\n" ++ second ++ "\n)\n";
		result = SequencerDocument.prTextWithFxChain(text, \rev2, fresh);
		this.assertEquals(
			result,
			"Seq().setFxChain(\\rev2, []);\n\n( // fx\n" ++ first ++ "\n" ++ fresh ++ "\n)\n",
			"the later call inside the section is replaced"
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

	test_prTextWithPattern_composedPatternsBeforeFxWhenQueueIsMissing {
		var compose, fx, result;
		compose = "Seq().compose(\\song, Pseq([1]));";
		fx = "( // fx\n)\n";
		result = SequencerDocument.prTextWithPattern(fx, "composed patterns", compose);
		this.assertEquals(
			result,
			"\n( // composed patterns\n" ++ compose ++ "\n)\n\n" ++ fx,
			"composed patterns still land before fx when the queue section is missing"
		);
	}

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

	test_prTextWithQueue_createsSectionBeforeFxWhenComposedPatternsAreMissing {
		var fx, items, result;
		fx = "( // fx\n)\n";
		items = [(id: \arp, repeats: 1)];
		result = SequencerDocument.prTextWithQueue(fx, items);
		this.assertEquals(
			result,
			"\n( // queue\n" ++ SequencerDocument.prQueueCall(items) ++ "\n)\n\n" ++ fx,
			"a missing queue section is created before fx"
		);
	}

	test_prTextWithQueue_createsSectionBetweenComposedPatternsAndFx {
		var composed, fx, items, result;
		composed = "( // composed patterns\nSeq().compose(\\song, Pseq([1]));\n)\n";
		fx = "( // fx\n)\n";
		items = [(id: \horses, repeats: 2), (id: \together, repeats: 1)];
		result = SequencerDocument.prTextWithQueue(composed ++ "\n" ++ fx, items);
		this.assertEquals(
			result,
			composed ++ "\n( // queue\n" ++ SequencerDocument.prQueueCall(items) ++ "\n)\n\n" ++ fx,
			"a missing queue section is created between composed patterns and fx"
		);
	}

	test_prTextWithQueue_replacesTheLaterCallInsideTheSection {
		var first, fresh, items, result, second, text;
		first = "Seq().queue([(id: \\old, repeats: 1)]);";
		second = "Seq().queue([(id: \\arp, repeats: 1)]);";
		items = [(id: \verse, repeats: 3)];
		fresh = SequencerDocument.prQueueCall(items);
		text = "Seq().queue([]);\n\n( // queue\n" ++ first ++ "\n" ++ second ++ "\n)\n";
		result = SequencerDocument.prTextWithQueue(text, items);
		this.assertEquals(
			result,
			"Seq().queue([]);\n\n( // queue\n" ++ first ++ "\n" ++ fresh ++ "\n)\n",
			"the later call inside the section is replaced and a call outside is left in place"
		);
	}

	test_prTextWithTempo_createsSetupAtStart {
		var call, result;
		call = "Seq().tempo_(2);";
		result = SequencerDocument.prTextWithTempo("", 2);
		this.assertEquals(
			result,
			"( // setup\n" ++ call ++ "\n)\n",
			"an empty file starts with the setup section and the tempo call"
		);
	}

	test_prTextWithTempo_createsSetupBeforeNotePatterns {
		var call, notes, result;
		call = "Seq().tempo_(1.5);";
		notes = "( // note patterns\nSeq().addMidiSequence(\\a, ~x, Pbind(\\dur, 1));\n)\n";
		result = SequencerDocument.prTextWithTempo(notes, 1.5);
		this.assertEquals(
			result,
			"\n( // setup\n" ++ call ++ "\n)\n\n" ++ notes,
			"a missing setup section is created before note patterns"
		);
	}

	test_prTextWithTempo_insertsAtStartOfExistingSetup {
		var call, result, setup;
		call = "Seq().tempo_(2);";
		setup = "( // setup\nSynths(\\rev2).programChange(2, 26);\n)\n";
		result = SequencerDocument.prTextWithTempo(setup, 2);
		this.assertEquals(
			result,
			"( // setup\n" ++ call ++ "\nSynths(\\rev2).programChange(2, 26);\n)\n",
			"a new tempo call is inserted at the start of the setup body"
		);
	}

	test_prTextWithTempo_leavesACallOutsideTheSection {
		var call, outside, result;
		outside = "Seq().tempo_(1.25);\n";
		call = "Seq().tempo_(2);";
		result = SequencerDocument.prTextWithTempo(outside, 2);
		this.assertEquals(
			result,
			outside ++ "\n( // setup\n" ++ call ++ "\n)\n",
			"a tempo call outside the setup section is left in place"
		);
	}

	test_prTextWithTempo_replacesTheLaterCallInsideTheSection {
		var first, fresh, result, second, text;
		first = "Seq().tempo_(1);";
		second = "Seq().tempo_(2);";
		fresh = "Seq().tempo_(3);";
		text = "Seq().tempo_(1.25);\n\n( // setup\n" ++ first ++ "\n" ++ second ++ "\n)\n";
		result = SequencerDocument.prTextWithTempo(text, 3);
		this.assertEquals(
			result,
			"Seq().tempo_(1.25);\n\n( // setup\n" ++ first ++ "\n" ++ fresh ++ "\n)\n",
			"the later call inside the section is replaced and a call outside is left in place"
		);
	}

	test_prTextWithoutFxChain_removesOnlyTheCallInsideTheSection {
		var crave, result, rev, text;
		rev = "Seq().setFxChain(\\rev2, [], enabled: true);";
		crave = "Seq().setFxChain(\\crave, [], enabled: false);";
		text = "Seq().setFxChain(\\rev2, []);\n\n( // fx\n" ++ rev ++ "\n" ++ crave ++ "\n)\n";
		result = SequencerDocument.prTextWithoutFxChain(text, \rev2);
		this.assertEquals(
			result,
			"Seq().setFxChain(\\rev2, []);\n\n( // fx\n" ++ crave ++ "\n)\n",
			"the outside call stays and the section call is removed"
		);
		result = SequencerDocument.prTextWithoutFxChain(result, \crave);
		this.assertEquals(
			result,
			"Seq().setFxChain(\\rev2, []);\n\n( // fx\n)\n",
			"removing the last call leaves the empty fx section"
		);
		this.assertEquals(
			SequencerDocument.prTextWithoutFxChain("Seq().setFxChain(\\rev2, []);\n", \rev2),
			"Seq().setFxChain(\\rev2, []);\n",
			"a file with no fx section is unchanged"
		);
	}
}
