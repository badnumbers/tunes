StepRollContainer : SCViewHolder {
	var prActiveRoll;
	var prKeyRouter;
	var prMidiOut;
	var prPalette;
	var prRollCounter;
	var prRolls;
	var prTabset;

	init {
		|palette, keyRouter, midiOut|
		var created;
		prPalette = palette;
		prKeyRouter = keyRouter;
		prMidiOut = midiOut;
		prRollCounter = 1;
		prRolls = Array.new;
		prActiveRoll = nil;
		prTabset = Tabset().minHeight_(100).cornerRadius_(5).tabHeight_(25).backgroundColour_(prPalette.colour1).foregroundColour_(prPalette.colour2).selectedTabTextColour_(prPalette.colour5).unselectedTabTextColour_(prPalette.colour4);
		prTabset.pagePadding_(5);
		prTabset.canSwitchTab_(true);
		prTabset.selectFunc_({ |index| this.prSelectRoll(index) });
		prTabset.closeFunc_({ |index| this.prCloseRoll(index) });
		prTabset.addViewFunc_({ this.prAddRoll });
		this.prRegisterKeyHandlers;
		created = prTabset.addViewFunc.value;
		prTabset.addTab(created[0], created[1]);
		this.view = prTabset.view;
	}

	*new {
		|palette, keyRouter, midiOut|
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "StepRollContainer", "new");
		Validator.validateMethodParameterType(keyRouter, SequencerKeyRouter, "keyRouter", "StepRollContainer", "new");
		Validator.validateMethodParameterType(midiOut, [MIDIOut, NotifyingMidiOut, SetupTestMidiOut], "midiOut", "StepRollContainer", "new", allowNil: true);
		^super.new.init(palette, keyRouter, midiOut);
	}

	openPattern {
		|name, compositionNotes|
		var index, roll;
		Validator.validateMethodParameterType(name, String, "name", "StepRollContainer", "openPattern");
		Validator.validateMethodParameterType(compositionNotes, CompositionNotes, "compositionNotes", "StepRollContainer", "openPattern");
		roll = this.prMakeRoll;
		prRolls = prRolls.add(roll);
		prTabset.addTab(name, roll);
		roll.load(compositionNotes);
		index = prRolls.size - 1;
		prTabset.prSelectTab(index);
		^true;
	}

	prAddRoll {
		var name, roll;
		name = "step" ++ prRollCounter;
		prRollCounter = prRollCounter + 1;
		roll = this.prMakeRoll;
		prRolls = prRolls.add(roll);
		^[name, roll];
	}

	prCloseRoll {
		|index|
		var roll;
		roll = prRolls[index];
		roll.destroy;
		if (roll === prActiveRoll, {
			prActiveRoll = nil;
		});
		prRolls.removeAt(index);
	}

	prMakeRoll {
		^StepRoll(prPalette, prKeyRouter, prMidiOut);
	}

	prDeleteJumpPoint {
		if (prActiveRoll.notNil, {
			prActiveRoll.deleteJumpPoint;
		});
	}

	prInsertJumpPoint {
		if (prActiveRoll.notNil, {
			prActiveRoll.insertJumpPoint;
		});
	}

	prJumpToPoint {
		|index|
		if (prActiveRoll.notNil, {
			prActiveRoll.jumpToPoint(index);
		});
	}

	prRegisterKeyHandlers {
		prKeyRouter.on(\step, \stepBack, { this.prStepBack });
		prKeyRouter.on(\step, \stepForward, { this.prStepForward });
		prKeyRouter.on(\step, \insertJump, { this.prInsertJumpPoint });
		prKeyRouter.on(\step, \delete, { this.prDeleteJumpPoint });
		prKeyRouter.on(\step, \jumpPoint1, { this.prJumpToPoint(1) });
		prKeyRouter.on(\step, \jumpPoint2, { this.prJumpToPoint(2) });
		prKeyRouter.on(\step, \jumpPoint3, { this.prJumpToPoint(3) });
		prKeyRouter.on(\step, \jumpPoint4, { this.prJumpToPoint(4) });
		prKeyRouter.on(\step, \jumpPoint5, { this.prJumpToPoint(5) });
		prKeyRouter.on(\step, \jumpPoint6, { this.prJumpToPoint(6) });
		prKeyRouter.on(\step, \jumpPoint7, { this.prJumpToPoint(7) });
		prKeyRouter.on(\step, \jumpPoint8, { this.prJumpToPoint(8) });
		prKeyRouter.on(\step, \jumpPoint9, { this.prJumpToPoint(9) });
		prKeyRouter.on(\step, \jumpPoint10, { this.prJumpToPoint(10) });
		prKeyRouter.on(\step, \togglePlayback, { this.prTogglePlayback });
	}

	prTogglePlayback {
		if (prActiveRoll.notNil, {
			prActiveRoll.togglePlayback;
		});
	}

	prSelectRoll {
		|index|
		if (prRolls[index].isNil, {
			^this;
		});
		prActiveRoll = prRolls[index];
		prActiveRoll.focusBackground;
	}

	prStepBack {
		if (prActiveRoll.notNil, {
			prActiveRoll.stepBack;
		});
	}

	prStepForward {
		if (prActiveRoll.notNil, {
			prActiveRoll.step;
		});
	}

	selectedRoll {
		^prActiveRoll;
	}

	stopAll {
		prRolls.do({ |roll|
			roll.stop;
		});
	}
}
