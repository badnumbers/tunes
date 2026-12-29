NudgeCommandUnitTests : BNUnitTest {
	prMockNote {
		|startTime = 0.0, stopTime = 1.0|
		var note;
		note = PianoRollNote(
			startTime,
			60,
			100,
			viewFunc: { View() },
			selectFunc: { },
			deselectFunc: { },
			paintFunc: { },
			moveFunc: { |view, newStart, newStop| }
		);
		note.stop(stopTime);
		^note;
	}

	test_beforeImage_recordsTimesThatChange {
		var cmd, image, note, plain, stuck;
		cmd = NudgeCommand.new;
		note = this.prMockNote(1.2, 2.2);
		stuck = this.prMockNote(0.0, 1.0);
		plain = (startTime: 1.0, stopTime: 2.0);
		image = cmd.beforeImage((selectedNotes: [note, stuck, plain], direction: "left", resolution: 1));
		this.assertEquals(image[note][\startTime], 1.2);
		this.assertEquals(image[note][\stopTime], 2.2);
		this.assertEquals(image[stuck], nil);
		this.assertEquals(image[plain], nil);
		this.assertEquals(cmd.beforeImage((selectedNotes: [stuck], direction: "left", resolution: 1)), nil);
		this.assertEquals(cmd.beforeImage((selectedNotes: [note], direction: "left", resolution: 0)), nil);
		this.assertEquals(cmd.beforeImage((selectedNotes: [note], direction: "up", resolution: 1)), nil);
		image = cmd.beforeImage((selectedNotes: [note, plain], direction: "right", resolution: 1));
		this.assertEquals(image[note][\startTime], 1.2);
		this.assertEquals(image[note][\stopTime], 2.2);
		this.assertEquals(image[plain], nil);
	}

	test_directionParameter_validation {
		var cmd = NudgeCommand.new;
		var param = cmd.getParameter("direction");
		this.assert(param.notNil, "direction parameter should exist", true);
		this.assertEquals(param.type, String);
		this.assertEquals(param.isValid("left"), true);
		this.assertEquals(param.isValid("right"), true);
		this.assertEquals(param.isValid("up"), false);
		this.assertEquals(param.isValid("Left"), false);
		this.assertEquals(param.isValid(""), false);
	}

	test_execute_left_offGrid_movesToPreviousGridLine {
		var cmd, note;
		cmd = NudgeCommand.new;
		note = this.prMockNote(1.2, 2.2);
		cmd.execute((selectedNotes: [note], direction: "left", resolution: 1));
		this.assertEquals(note.startTime, 1.0);
		this.assertEquals(note.stopTime, 2.0);
	}

	test_execute_left_onGrid_movesOneStepLeft {
		var cmd, note;
		cmd = NudgeCommand.new;
		note = this.prMockNote(2.0, 3.0);
		cmd.execute((selectedNotes: [note], direction: "left", resolution: 1));
		this.assertEquals(note.startTime, 1.0);
		this.assertEquals(note.stopTime, 2.0);
	}

	test_execute_left_startClampsAtZero {
		var cmd, note;
		cmd = NudgeCommand.new;
		note = this.prMockNote(0.0, 1.0);
		cmd.execute((selectedNotes: [note], direction: "left", resolution: 1));
		this.assertEquals(note.startTime, 0.0);
		this.assertEquals(note.stopTime, 1.0);
	}

	test_execute_resolution4_movesByQuarterBeat {
		var cmd, note;
		cmd = NudgeCommand.new;
		note = this.prMockNote(1.0, 2.0);
		cmd.execute((selectedNotes: [note], direction: "left", resolution: 4));
		this.assertEquals(note.startTime, 0.75);
		this.assertEquals(note.stopTime, 1.75);
		note = this.prMockNote(1.0, 2.0);
		cmd.execute((selectedNotes: [note], direction: "right", resolution: 4));
		this.assertEquals(note.startTime, 1.25);
		this.assertEquals(note.stopTime, 2.25);
	}

	test_execute_right_offGrid_movesToNextGridLine {
		var cmd, note;
		cmd = NudgeCommand.new;
		note = this.prMockNote(1.2, 2.2);
		cmd.execute((selectedNotes: [note], direction: "right", resolution: 1));
		this.assertEquals(note.startTime, 2.0);
		this.assertEquals(note.stopTime, 3.0);
	}

	test_execute_right_onGrid_movesOneStepRight {
		var cmd, note;
		cmd = NudgeCommand.new;
		note = this.prMockNote(1.0, 2.0);
		cmd.execute((selectedNotes: [note], direction: "right", resolution: 1));
		this.assertEquals(note.startTime, 2.0);
		this.assertEquals(note.stopTime, 3.0);
	}

	test_execute_unknownDirection_leavesNotesUnchanged {
		var cmd, note;
		cmd = NudgeCommand.new;
		note = this.prMockNote(1.0, 2.0);
		cmd.execute((selectedNotes: [note], direction: "up", resolution: 1));
		this.assertEquals(note.startTime, 1.0);
		this.assertEquals(note.stopTime, 2.0);
	}

	test_name_isNudge {
		var cmd = NudgeCommand.new;
		this.assertEquals(cmd.name, "nudge");
	}

	test_resolutionParameter_validation {
		var cmd = NudgeCommand.new;
		var param = cmd.getParameter("resolution");
		this.assert(param.notNil, "resolution parameter should exist", true);
		this.assertEquals(param.type, Integer);
		this.assertEquals(param.isValid("4"), true);
		this.assertEquals(param.isValid("1"), true);
		this.assertEquals(param.isValid("16"), true);
		this.assertEquals(param.isValid("0"), false);
		this.assertEquals(param.isValid("17"), false);
		this.assertEquals(param.isValid("4.5"), false);
		this.assertEquals(param.isValid("abc"), false);
	}

	test_restore_putsBackTheTimes {
		var after, args, before, cmd, note;
		cmd = NudgeCommand.new;
		note = this.prMockNote(0.2, 1.2);
		args = (selectedNotes: [note], direction: "left", resolution: 1);
		before = cmd.beforeImage(args);
		cmd.execute(args);
		this.assertEquals(note.startTime, 0.0);
		this.assertEquals(note.stopTime, 1.0);
		after = cmd.afterImage(args, before);
		cmd.restore(before);
		this.assertEquals(note.startTime, 0.2);
		this.assertEquals(note.stopTime, 1.2);
		cmd.restore(after);
		this.assertEquals(note.startTime, 0.0);
		this.assertEquals(note.stopTime, 1.0);
	}
}
