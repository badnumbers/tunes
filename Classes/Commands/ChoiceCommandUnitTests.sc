ChoiceCommandUnitTests : BNUnitTest {
	test_isValid_requiresASpan {
		var command, tree;
		tree = PianoRollChoiceTree();
		command = ChoiceCommand(tree);
		this.assertEquals(command.isValid(nil), false, "nil arguments are not valid");
		this.assertEquals(command.isValid((start: nil, end: 4)), false, "a nil start is not supplied");
		this.assertEquals(command.isValid((start: 0, end: nil)), false, "a nil end is not supplied");
		this.assertEquals(command.isValid((start: 1.2, end: 1.4)), false, "a span that snaps to one beat is not valid");
		this.assertEquals(command.isValid((start: 0, end: 4)), true, "a span of beats is valid");
	}

	test_undo_climbsToThePreviousShowingOption {
		var afterChild, afterParent, before, command, tree;
		tree = PianoRollChoiceTree();
		tree.root.addNote((startTime: 1, stopTime: 2, noteNumber: 60, velocity: 100, partNumber: 1));
		tree.root.addNote((startTime: 3, stopTime: 4, noteNumber: 62, velocity: 100, partNumber: 1));
		command = ChoiceCommand(tree);
		before = command.beforeImage((start: 0, end: 8));
		command.execute((start: 0, end: 8));
		afterParent = command.afterImage(nil, before);
		this.assertEquals(tree.root.choices[0].showingIndex, 1, "the new option is showing");
		tree.root.choices[0].showingIndex_(0);
		command.execute((start: 2, end: 4));
		afterChild = tree.capture;
		this.assertEquals(tree.root.choices[0].options[0].choices.size, 1, "the narrower span is a child");
		command.restore(afterParent);
		this.assertEquals(tree.root.choices[0].options[0].choices.size, 0, "undo removes the child");
		this.assertEquals(tree.root.choices[0].showingIndex, 1, "undo returns to the option that was showing");
		command.restore(before);
		this.assertEquals(tree.allChoices.size, 0, "a further undo returns to the roll");
		this.assertEquals(tree.root.notes.size, 2, "the roll still has the notes");
		command.restore(afterChild);
		this.assertEquals(tree.root.choices[0].options[0].choices.size, 1, "redo puts the child back");
	}

	test_partialSpan_hasNoUndoImage {
		var command, tree;
		tree = PianoRollChoiceTree();
		tree.applySpan(0, 4);
		command = ChoiceCommand(tree);
		this.assertEquals(command.beforeImage((start: 2, end: 6)), nil, "a cut has nothing to undo");
		command.execute((start: 2, end: 6));
		this.assertEquals(tree.root.choices.size, 1, "the cut does not add a choice");
	}
}
