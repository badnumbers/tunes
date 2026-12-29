RightCommandUnitTests : BNUnitTest {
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

	test_beatsParameter_validation {
		var cmd = RightCommand.new;
		var param = cmd.getParameter("beats");
		this.assert(param.notNil, "beats parameter should exist", true);
		this.assertEquals(param.type, SimpleNumber);
		this.assertEquals(param.isValid("1"), true);
		this.assertEquals(param.isValid("0.25"), true);
		this.assertEquals(param.isValid("-1.5"), true);
		this.assertEquals(param.isValid("1/4"), true);
		this.assertEquals(param.isValid("0"), true);
		this.assertEquals(param.isValid("abc"), false);
	}

	test_beforeImage_recordsTimesThatChange {
		var cmd, image, note, plain;
		cmd = RightCommand.new;
		note = this.prMockNote(1.2, 2.2);
		plain = (startTime: 1.0, stopTime: 2.0);
		image = cmd.beforeImage((selectedNotes: [note, plain], beats: 0.5));
		this.assertEquals(image[note][\startTime], 1.2);
		this.assertEquals(image[note][\stopTime], 2.2);
		this.assertEquals(image[plain], nil);
		this.assertEquals(cmd.beforeImage((selectedNotes: [note], beats: 0)), nil);
		this.assertEquals(cmd.beforeImage((selectedNotes: [note], beats: "1")), nil);
	}

	test_execute_fractionalBeats_movesWithoutSnapping {
		var cmd, note;
		cmd = RightCommand.new;
		note = this.prMockNote(1.2, 2.2);
		cmd.execute((selectedNotes: [note], beats: 0.25));
		this.assertFloatEquals(note.startTime, 1.45);
		this.assertFloatEquals(note.stopTime, 2.45);
	}

	test_execute_movesRightByBeats {
		var cmd, note;
		cmd = RightCommand.new;
		note = this.prMockNote(1.0, 2.0);
		cmd.execute((selectedNotes: [note], beats: 1));
		this.assertEquals(note.startTime, 2.0);
		this.assertEquals(note.stopTime, 3.0);
	}

	test_execute_negativeBeats_movesLeft {
		var cmd, note;
		cmd = RightCommand.new;
		note = this.prMockNote(1.0, 2.0);
		cmd.execute((selectedNotes: [note], beats: -0.5));
		this.assertEquals(note.startTime, 0.5);
		this.assertEquals(note.stopTime, 1.5);
	}

	test_name_isRight {
		var cmd = RightCommand.new;
		this.assertEquals(cmd.name, "right");
	}

	test_restore_putsBackTheTimes {
		var after, args, before, cmd, note;
		cmd = RightCommand.new;
		note = this.prMockNote(1.0, 2.5);
		args = (selectedNotes: [note], beats: 0.25);
		before = cmd.beforeImage(args);
		cmd.execute(args);
		this.assertEquals(note.startTime, 1.25);
		this.assertEquals(note.stopTime, 2.75);
		after = cmd.afterImage(args, before);
		cmd.restore(before);
		this.assertEquals(note.startTime, 1.0);
		this.assertEquals(note.stopTime, 2.5);
		cmd.restore(after);
		this.assertEquals(note.startTime, 1.25);
		this.assertEquals(note.stopTime, 2.75);
	}
}
