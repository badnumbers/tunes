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
		this.assertEquals(roll.playheadTime, 0, "stop parks the playhead at 0");
		this.assertEquals(roll.isPlaying, false, "stop ends playback");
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
}
