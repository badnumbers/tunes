PianoRollContainer : SCViewHolder {
	var prActiveRoll;
	var prDevMode;
	var prKeyRouter;
	var prPalette;
	var prPianoRollCounter;
	var prRecordingDefs;
	var prRolls;
	var prSequencer;
	var prSequencerDocument;
	var prTabset;
	var prMidiOut;

	init {
		|palette, sequencer, devMode, keyRouter, sequencerDocument, midiOut|
		var created;
		prPalette = palette;
		prSequencer = sequencer;
		prDevMode = devMode;
		prKeyRouter = keyRouter;
		prSequencerDocument = sequencerDocument;
		prMidiOut = midiOut;
		prPianoRollCounter = 1;
		prRolls = Array.new;
		prActiveRoll = nil;
		prRecordingDefs = nil;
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
		|palette, sequencer, devMode = false, keyRouter, sequencerDocument, midiOut|
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "PianoRollContainer", "new");
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "PianoRollContainer", "new");
		Validator.validateMethodParameterType(devMode, Boolean, "devMode", "PianoRollContainer", "new");
		Validator.validateMethodParameterType(keyRouter, SequencerKeyRouter, "keyRouter", "PianoRollContainer", "new");
		Validator.validateMethodParameterType(sequencerDocument, SequencerDocument, "sequencerDocument", "PianoRollContainer", "new", allowNil: true);
		Validator.validateMethodParameterType(midiOut, [MIDIOut, NotifyingMidiOut, SetupTestMidiOut], "midiOut", "PianoRollContainer", "new", allowNil: true);
		^super.new.init(palette, sequencer, devMode, keyRouter, sequencerDocument, midiOut);
	}

	openPattern {
		|name, pattern, midiChannel|
		var index, roll;
		Validator.validateMethodParameterType(name, String, "name", "PianoRollContainer", "openPattern");
		Validator.validateMethodParameterType(pattern, PianoRollPattern, "pattern", "PianoRollContainer", "openPattern");
		Validator.validateMethodParameterType(midiChannel, SimpleNumber, "midiChannel", "PianoRollContainer", "openPattern", allowNil: true);
		if (prTabset.canSwitchTab.not, {
			"Stop recording before opening a pattern in the piano roll.".warn;
			^false;
		});
		roll = this.prMakeRoll;
		prRolls = prRolls.add(roll);
		prTabset.addTab(name, roll);
		roll.loadPattern(pattern, midiChannel, name.asSymbol);
		index = prRolls.size - 1;
		prTabset.prSelectTab(index);
		^true;
	}

	prAddRoll {
		var name, roll;
		name = "sequence" ++ prPianoRollCounter;
		prPianoRollCounter = prPianoRollCounter + 1;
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
			roll.removeDependant(this);
			prActiveRoll = nil;
		});
		prRolls.removeAt(index);
	}

	prAssignPart {
		|partNumber|
		if (prActiveRoll.notNil, {
			prActiveRoll.assignSelectedToPart(partNumber);
		});
	}

	prDeleteSelected {
		if (prActiveRoll.notNil, {
			prActiveRoll.deleteSelected;
		});
	}

	prFocusCommandPrompt {
		if (prActiveRoll.notNil, {
			prActiveRoll.commandPrompt.focus;
		});
	}

	prFreeRecordingMidi {
		if (prRecordingDefs.notNil, {
			prRecordingDefs.do({ |def| def.free });
			prRecordingDefs = nil;
		});
	}

	prInstallRecordingMidi {
		this.prFreeRecordingMidi;
		prRecordingDefs = [\noteOn, \noteOff].collect({ |msgType|
			var type;
			type = msgType;
			MIDIdef(format("%_%", \recordMidi, type).asSymbol, { |velocity, noteNumber, chan|
				if (prActiveRoll.notNil, {
					prActiveRoll.receiveRecordingMidi(type, velocity, noteNumber, chan);
				});
			}, msgType: type);
		});
	}

	prMakeRoll {
		^PianoRoll(palette: prPalette, sequencer: prSequencer, devMode: prDevMode, keyRouter: prKeyRouter, sequencerDocument: prSequencerDocument, midiOut: prMidiOut);
	}

	prRedo {
		if (prActiveRoll.notNil, {
			prActiveRoll.redo;
		});
	}

	prRegisterKeyHandlers {
		9.do({ |index|
			var partNumber;
			partNumber = index + 1;
			prKeyRouter.on(\record, ("assignPart" ++ partNumber).asSymbol, {
				this.prAssignPart(partNumber);
			});
		});
		prKeyRouter.on(\record, \delete, { this.prDeleteSelected });
		prKeyRouter.on(\record, \focusCommandPrompt, { this.prFocusCommandPrompt });
		prKeyRouter.on(\record, \redo, { this.prRedo });
		prKeyRouter.on(\record, \redoY, { this.prRedo });
		prKeyRouter.on(\record, \undo, { this.prUndo });
	}

	prSelectRoll {
		|index|
		if (prRolls[index].isNil, {
			^this;
		});
		if (prActiveRoll.notNil, {
			prActiveRoll.removeDependant(this);
		});
		prActiveRoll = prRolls[index];
		prActiveRoll.addDependant(this);
		prActiveRoll.focusBackground;
	}

	prUndo {
		if (prActiveRoll.notNil, {
			prActiveRoll.undo;
		});
	}

	stopAll {
		prRolls.do({ |roll|
			roll.stopLoop;
			roll.stopRecording;
		});
		this.prFreeRecordingMidi;
	}

	update {
		|theChanged, what, isRecording|
		if (what == \isRecording, {
			if (isRecording, {
				prTabset.canSwitchTab_(false);
				if (prDevMode.not, {
					this.prInstallRecordingMidi;
				});
			}, {
				this.prFreeRecordingMidi;
				prTabset.canSwitchTab_(true);
			});
		});
	}
}
