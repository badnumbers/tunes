StepRollUnitTests : BNUnitTest {
	prPlaced {
		|startTime, stopTime, noteNumber|
		var playableNote;
		playableNote = PlayableNote(startTime, noteNumber, 100).stopTime_(stopTime).partNumber_(1);
		^(
			midiChannel: 0,
			noteNumber: noteNumber,
			originalStartTime: startTime,
			originalStopTime: stopTime,
			partNumber: 1,
			playableNote: playableNote,
			sequenceId: \lead,
			startTime: startTime,
			stopTime: stopTime,
			velocity: 100
		);
	}

	test_snapResolution_reloadsFromOriginalOnsets {
		var placed, roll;
		placed = CompositionNotes(2, [this.prPlaced(0.4, 1.4, 60)]);
		roll = StepRoll(GuiPalette.default, SequencerKeyRouter.new, nil);
		roll.load(placed);
		this.assertEquals(roll.snapResolution, 4, "a loaded roll starts at snap 4");
		this.assertEquals(roll.playheadTime, 0, "loading parks the playhead at 0");
		roll.step;
		this.assert(roll.playheadTime > 0, "a step moves the playhead");
		roll.snapResolution_(2);
		this.assertEquals(roll.snapResolution, 2, "the snap dropdown stores the new resolution");
		this.assertEquals(roll.playheadTime, 0, "changing snap parks the playhead at 0");
		roll.snapResolution_(4);
		this.assertEquals(roll.snapResolution, 4, "snap 4 can be restored from the original onsets");
		this.assertEquals(roll.isPlaying, false, "changing step size stops the player");
		roll.destroy;
	}

	test_seekAndStop_followPlayerRules {
		var placed, roll;
		placed = CompositionNotes(2, [this.prPlaced(0, 2, 60)]);
		roll = StepRoll(GuiPalette.default, SequencerKeyRouter.new, nil);
		roll.load(placed);
		this.assertEquals(roll.isPlaying, false, "a loaded roll is not playing");
		roll.step;
		this.assertEquals(roll.isPlaying, true, "a step starts the player");
		roll.seek(1);
		this.assertEquals(roll.playheadTime, 1, "seek parks the playhead on the requested beat");
		this.assertEquals(roll.isPlaying, true, "seek leaves the player playing");
		roll.stop;
		this.assertEquals(roll.playheadTime, 1, "stop leaves the playhead where it is");
		this.assertEquals(roll.isPlaying, false, "stop ends playback");
		roll.step;
		this.assertEquals(roll.playheadTime, 1.25, "a later step continues from the parked playhead");
		roll.destroy;
	}

	test_jumpPoints_insertDeleteAndSeek {
		var placed, roll;
		placed = CompositionNotes(2, [this.prPlaced(0, 2, 60)]);
		roll = StepRoll(GuiPalette.default, SequencerKeyRouter.new, nil);
		roll.load(placed);
		roll.seek(1);
		roll.insertJumpPoint;
		this.assertEquals(roll.jumpPoints, [1], "Insert stores the current playhead");
		roll.insertJumpPoint;
		this.assertEquals(roll.jumpPoints, [1], "Insert at an existing jump point does nothing");
		roll.seek(0.5);
		roll.insertJumpPoint;
		this.assertEquals(roll.jumpPoints, [0.5, 1], "jump points stay in time order");
		roll.jumpToPoint(1);
		this.assertEquals(roll.playheadTime, 0.5, "point 1 is the earliest jump point");
		roll.jumpToPoint(2);
		this.assertEquals(roll.playheadTime, 1, "point 2 is the later jump point");
		roll.jumpToPoint(3);
		this.assertEquals(roll.playheadTime, 1, "a missing jump point does nothing");
		roll.deleteJumpPoint;
		this.assertEquals(roll.jumpPoints, [0.5], "Delete removes the jump point at the playhead");
		this.assertEquals(roll.isPlaying, true, "Delete leaves playback as it is");
		roll.load(placed);
		this.assertEquals(roll.jumpPoints, [], "loading a pattern clears jump points");
		roll.seek(0.25);
		roll.insertJumpPoint;
		roll.snapResolution_(2);
		this.assertEquals(roll.jumpPoints, [0.25], "a step-size change keeps jump points");
		roll.destroy;
	}

	test_jumpPoints_limitAndZeroKey {
		var placed, roll;
		placed = CompositionNotes(12, [this.prPlaced(0, 12, 60)]);
		roll = StepRoll(GuiPalette.default, SequencerKeyRouter.new, nil);
		roll.load(placed);
		(0..9).do({
			|beat|
			roll.seek(beat);
			roll.insertJumpPoint;
		});
		this.assertEquals(roll.jumpPoints.size, 10, "ten jump points can be stored");
		roll.seek(10);
		roll.insertJumpPoint;
		this.assertEquals(roll.jumpPoints.size, 10, "an eleventh jump point is refused");
		roll.jumpToPoint(10);
		this.assertEquals(roll.playheadTime, 9, "point 10 is the last stored jump point");
		roll.destroy;
	}

	test_container_openPatternSelectsNamedTab {
		var container, placed, router;
		router = SequencerKeyRouter.new;
		container = StepRollContainer(GuiPalette.default, router, nil);
		placed = CompositionNotes(1, [this.prPlaced(0, 1, 60)]);
		this.assertEquals(container.openPattern("lead", placed), true, "opening a flattened pattern adds a tab");
		this.assert(container.selectedRoll.notNil, "the opened roll is selected");
		this.assertEquals(container.selectedRoll.playheadTime, 0, "the opened roll starts at beat 0");
		container.stopAll;
	}

	test_container_arrowsStepTheSelectedRoll {
		var container, placed, router;
		router = SequencerKeyRouter.new;
		router.activeContext_(\step);
		container = StepRollContainer(GuiPalette.default, router, nil);
		placed = CompositionNotes(1, [this.prPlaced(0, 0.5, 60)]);
		container.openPattern("lead", placed);
		router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.rightArrow, ViewQtKey.right);
		this.assertEquals(container.selectedRoll.playheadTime, 0.25, "right arrow steps the selected roll");
		router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.leftArrow, ViewQtKey.left);
		this.assertEquals(container.selectedRoll.playheadTime, 0, "left arrow steps the selected roll back");
		container.stopAll;
	}

	test_container_insertDeleteAndDigitKeys {
		var container, placed, router;
		router = SequencerKeyRouter.new;
		router.activeContext_(\step);
		container = StepRollContainer(GuiPalette.default, router, nil);
		placed = CompositionNotes(2, [this.prPlaced(0, 2, 60)]);
		container.openPattern("lead", placed);
		container.selectedRoll.seek(1);
		router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.insert);
		this.assertEquals(container.selectedRoll.jumpPoints, [1], "Insert stores a jump point on the selected roll");
		container.selectedRoll.seek(0.5);
		router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.insert);
		this.assertEquals(container.selectedRoll.jumpPoints, [0.5, 1], "a later Insert keeps jump points in time order");
		router.handleKeyDown($1, 0, ViewUnicode.none, ViewKeycode.none, 49);
		this.assertEquals(container.selectedRoll.playheadTime, 0.5, "key 1 seeks to the first jump point");
		router.handleKeyDown($2, 0, ViewUnicode.none, ViewKeycode.none, 50);
		this.assertEquals(container.selectedRoll.playheadTime, 1, "key 2 seeks to the second jump point");
		router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.delete);
		this.assertEquals(container.selectedRoll.jumpPoints, [0.5], "Delete removes the jump point at the playhead");
		this.assertEquals(container.selectedRoll.isPlaying, true, "Delete does not stop playback");
		container.stopAll;
	}

	test_container_zeroKeySeeksToTenthJumpPoint {
		var container, placed, router;
		router = SequencerKeyRouter.new;
		router.activeContext_(\step);
		container = StepRollContainer(GuiPalette.default, router, nil);
		placed = CompositionNotes(12, [this.prPlaced(0, 12, 60)]);
		container.openPattern("lead", placed);
		(0..9).do({
			|beat|
			container.selectedRoll.seek(beat);
			container.selectedRoll.insertJumpPoint;
		});
		router.handleKeyDown($0, 0, ViewUnicode.none, ViewKeycode.none, 48);
		this.assertEquals(container.selectedRoll.playheadTime, 9, "key 0 seeks to jump point 10");
		container.stopAll;
	}

	test_togglePlayback_stopsOrSeeksAtPlayhead {
		var placed, roll;
		placed = CompositionNotes(2, [this.prPlaced(0, 2, 60)]);
		roll = StepRoll(GuiPalette.default, SequencerKeyRouter.new, nil);
		roll.load(placed);
		roll.togglePlayback;
		this.assertEquals(roll.isPlaying, true, "toggle starts a stopped roll");
		this.assertEquals(roll.playheadTime, 0, "starting from rest keeps the playhead");
		roll.seek(1);
		roll.togglePlayback;
		this.assertEquals(roll.isPlaying, false, "toggle stops a playing roll");
		this.assertEquals(roll.playheadTime, 1, "stopping leaves the playhead where it is");
		roll.togglePlayback;
		this.assertEquals(roll.isPlaying, true, "toggle starts again at the parked playhead");
		this.assertEquals(roll.playheadTime, 1, "restarting keeps the playhead");
		roll.destroy;
	}

	test_container_spaceTogglesTheSelectedRoll {
		var container, placed, router;
		router = SequencerKeyRouter.new;
		router.activeContext_(\step);
		container = StepRollContainer(GuiPalette.default, router, nil);
		placed = CompositionNotes(2, [this.prPlaced(0, 2, 60)]);
		container.openPattern("lead", placed);
		router.handleKeyDown($ , 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.space);
		this.assertEquals(container.selectedRoll.isPlaying, true, "Space starts a stopped roll");
		this.assertEquals(container.selectedRoll.playheadTime, 0, "Space starts at the current playhead");
		container.selectedRoll.seek(1);
		router.handleKeyDown($ , 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.space);
		this.assertEquals(container.selectedRoll.isPlaying, false, "Space stops a playing roll");
		this.assertEquals(container.selectedRoll.playheadTime, 1, "Space stop leaves the playhead where it is");
		container.stopAll;
	}
}
