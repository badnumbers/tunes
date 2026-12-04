PianoRollChoiceTreeUnitTests : BNUnitTest {
	prNote {
		|start, noteNumber = 60, stop|
		^(
			startTime: start,
			stopTime: stop ? (start + 1),
			noteNumber: noteNumber,
			velocity: 100,
			partNumber: 1
		);
	}

	prSameNote {
		|notes, note|
		var found;
		found = false;
		notes.do({ |item| if (item === note, { found = true }) });
		^found;
	}

	test_exactSpan_addsAShallowOption {
		var choice, copy, note, tree;
		note = this.prNote(0, 60);
		tree = PianoRollChoiceTree();
		tree.root.addNote(note);
		this.assertEquals(tree.applySpan(0, 4), true, "the first span creates a choice");
		choice = tree.root.choices[0];
		this.assertEquals(choice.options.size, 2, "a new choice has two options");
		this.assertEquals(choice.showingIndex, 1, "the new option is showing");
		this.assert(this.prSameNote(choice.options[0].notes, note), "option 1 keeps the original note", true);
		copy = choice.options[1].notes[0];
		this.assert(copy !== note, "option 2 receives a copy", true);
		this.assertEquals(copy[\noteNumber], 60, "the copy has the same pitch");
		copy[\noteNumber] = 61;
		this.assertEquals(note[\noteNumber], 60, "editing the copy leaves the original");
		this.assertEquals(tree.applySpan(0, 4), true, "the same span adds another option");
		this.assertEquals(tree.root.choices.size, 1, "the same span does not create a second choice");
		this.assertEquals(choice.options.size, 3, "the choice now has three options");
		this.assertEquals(choice.showingIndex, 2, "the newest option is showing");
		this.assertEquals(choice.options[2].choices.size, 0, "the new option has no child choices");
	}

	test_partialCut_doesNothing {
		var note, tree;
		note = this.prNote(0, 60);
		tree = PianoRollChoiceTree();
		tree.root.addNote(note);
		tree.applySpan(0, 4);
		this.assertEquals(tree.applySpan(2, 6), false, "a span that cuts a choice is refused");
		this.assertEquals(tree.root.choices.size, 1, "the existing choice stays");
		this.assert(this.prSameNote(tree.root.choices[0].options[0].notes, note), "the note stays on option 1", true);
	}

	test_neighborSpans_bothExist {
		var tree;
		tree = PianoRollChoiceTree();
		this.assertEquals(tree.applySpan(0, 4), true, "the first neighbor is created");
		this.assertEquals(tree.applySpan(4, 8), true, "a span that only meets the first is created");
		this.assertEquals(tree.root.choices.size, 2, "neighbors stay side by side");
		this.assertEquals(tree.root.choices[0].end, 4, "the first choice ends at the shared beat");
		this.assertEquals(tree.root.choices[1].start, 4, "the second choice starts at the shared beat");
	}

	test_widerSpan_parentsSeveralChoices {
		var first, second, tree;
		tree = PianoRollChoiceTree();
		tree.root.addNote(this.prNote(1, 60));
		tree.root.addNote(this.prNote(5, 62));
		tree.applySpan(0, 2);
		tree.applySpan(4, 6);
		first = tree.root.choices[0];
		second = tree.root.choices[1];
		this.assertEquals(tree.applySpan(0, 8), true, "a wider span creates a parent");
		this.assertEquals(tree.root.choices.size, 1, "the root keeps only the new parent");
		this.assertEquals(tree.root.choices[0].options[0].choices.size, 2, "both choices move onto option 1");
		this.assert(this.prSameNote(tree.root.choices[0].options[0].choices, first), "the first choice is moved", true);
		this.assert(this.prSameNote(tree.root.choices[0].options[0].choices, second), "the second choice is moved", true);
		this.assertEquals(tree.root.choices[0].options[1].choices.size, 0, "option 2 does not receive the children");
		this.assertEquals(tree.root.choices[0].showingIndex, 1, "option 2 is showing");
	}

	test_widerSpan_keepsNestedChoicesInsideTheirParent {
		var inner, outer, tree;
		tree = PianoRollChoiceTree();
		tree.root.addNote(this.prNote(1, 60));
		tree.root.addNote(this.prNote(3, 62));
		tree.applySpan(0, 8);
		outer = tree.root.choices[0];
		outer.showingIndex_(0);
		tree.applySpan(2, 6);
		inner = outer.options[0].choices[0];
		tree.applySpan(0, 10);
		this.assertEquals(tree.root.choices[0].options[0].choices.size, 1, "the wide choice moves as one child");
		this.assert(tree.root.choices[0].options[0].choices[0] === outer, "the outer choice is that child", true);
		this.assert(outer.options[0].choices[0] === inner, "the inner choice stays inside the outer choice", true);
	}

	test_narrowerSpan_attachesToTheInnermostShowingOption {
		var inner, outer, tree;
		tree = PianoRollChoiceTree();
		tree.root.addNote(this.prNote(1, 60));
		tree.root.addNote(this.prNote(3, 62));
		tree.applySpan(0, 8);
		outer = tree.root.choices[0];
		outer.showingIndex_(0);
		tree.applySpan(2, 6);
		inner = outer.options[0].choices[0];
		this.assertEquals(tree.applySpan(3, 5), true, "a narrower span creates a child");
		this.assertEquals(inner.showingOption.choices.size, 1, "the child hangs on the showing option");
		this.assert(inner.showingOption.choices[0].parentOption === inner.showingOption, "the parent is the innermost showing option", true);
		this.assertEquals(outer.options[1].choices.size, 0, "the other option of the outer choice gains no child");
	}

	test_shallowCopy_omitsChildChoices {
		var choice, tree;
		tree = PianoRollChoiceTree();
		tree.root.addNote(this.prNote(1, 60));
		tree.root.addNote(this.prNote(3, 64));
		tree.applySpan(0, 8);
		choice = tree.root.choices[0];
		choice.showingIndex_(0);
		tree.applySpan(2, 4);
		this.assertEquals(choice.options[0].choices.size, 1, "option 1 owns the child choice");
		tree.applySpan(0, 8);
		this.assertEquals(choice.options.size, 3, "the exact span adds one option");
		this.assertEquals(choice.options[2].choices.size, 0, "the added option has no child choices");
		this.assertEquals(choice.options[2].notes.size, 2, "the added option has the notes that were showing");
	}

	test_noteThatStartsOutsideTheSpan_staysOutside {
		var inside, outside, tree;
		outside = this.prNote(0, 60, 3);
		inside = this.prNote(2, 62, 5);
		tree = PianoRollChoiceTree();
		tree.root.addNote(outside);
		tree.root.addNote(inside);
		tree.applySpan(2, 4);
		this.assert(this.prSameNote(tree.root.notes, outside), "a note that starts outside stays outside", true);
		this.assert(this.prSameNote(tree.root.choices[0].options[0].notes, inside), "a note that starts inside moves with its start", true);
		this.assertEquals(tree.root.choices[0].options[1].notes.size, 1, "the new option copies only the inside note");
		this.assertEquals(tree.root.choices[0].options[1].notes[0][\noteNumber], 62, "the copy is the inside pitch");
		this.assert(this.prSameNote(tree.root.notes, inside).not, "the inside note is not also left on the root", true);
	}

	test_collapsedSpan_doesNothing {
		var tree;
		tree = PianoRollChoiceTree();
		tree.root.addNote(this.prNote(1, 60));
		this.assertEquals(tree.applySpan(1.2, 1.4), false, "a span that snaps to one beat is refused");
		this.assertEquals(tree.allChoices.size, 0, "no choice is created");
		this.assertEquals(tree.root.notes.size, 1, "the note stays where it was");
	}

	test_restore_returnsToTheShowingOption {
		var after, before, choice, shown, tree;
		tree = PianoRollChoiceTree();
		tree.root.addNote(this.prNote(0, 60));
		before = tree.capture;
		tree.applySpan(0, 4);
		choice = tree.root.choices[0];
		shown = choice.showingOption;
		after = tree.capture;
		choice.showingIndex_(0);
		tree.restore(after);
		this.assert(choice.showingOption === shown, "restore returns to the same option", true);
		tree.restore(before);
		this.assertEquals(tree.root.choices.size, 0, "undoing the choice returns to the root");
		this.assertEquals(tree.root.notes.size, 1, "the original note is back on the root");
		tree.restore(after);
		this.assertEquals(tree.root.choices[0].showingIndex, 1, "redo shows the option the command had shown");
	}

	test_rehome_movesAVisibleNoteByItsStart {
		var note, tree;
		note = this.prNote(0, 60);
		tree = PianoRollChoiceTree();
		tree.root.addNote(note);
		tree.applySpan(4, 8);
		note[\startTime] = 5;
		tree.rehome(note);
		this.assert(this.prSameNote(tree.root.choices[0].showingOption.notes, note), "a visible note follows its start into the choice", true);
		this.assertEquals(tree.root.notes.size, 0, "the note leaves the root");
	}
}
