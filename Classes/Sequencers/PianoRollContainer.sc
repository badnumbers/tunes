PianoRollContainer : SCViewHolder {
	var prActiveRoll;
	var prKeyRouter;
	var prMidiOut;
	var prPalette;
	var prPianoRollCounter;
	var prRecordingDefs;
	var prRolls;
	var prSequencer;
	var prSequencerDocument;
	var prTabset;

	init {
		|palette, sequencer, keyRouter, sequencerDocument, midiOut|
		var created;
		prPalette = palette;
		prSequencer = sequencer;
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
		prTabset.renameFunc_({ |index, name| this.prRenameRoll(index, name) });
		prTabset.addViewFunc_({ this.prAddRoll });
		this.prRegisterKeyHandlers;
		created = prTabset.addViewFunc.value;
		prTabset.addTab(created[0], created[1]);
		this.view = prTabset.view;
	}

	*new {
		|palette, sequencer, keyRouter, sequencerDocument, midiOut|
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "PianoRollContainer", "new");
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "PianoRollContainer", "new");
		Validator.validateMethodParameterType(keyRouter, SequencerKeyRouter, "keyRouter", "PianoRollContainer", "new");
		Validator.validateMethodParameterType(sequencerDocument, SequencerDocument, "sequencerDocument", "PianoRollContainer", "new", allowNil: true);
		Validator.validateMethodParameterType(midiOut, [MIDIOut, NotifyingMidiOut, SetupTestMidiOut], "midiOut", "PianoRollContainer", "new", allowNil: true);
		^super.new.init(palette, sequencer, keyRouter, sequencerDocument, midiOut);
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
		if (PianoRoll.durationIsLoadable(pattern.duration).not, {
			"This pattern does not last a whole number of beats, so it can't be opened in the piano roll.".warn;
			^false;
		});
		roll = this.prMakeRoll;
		prRolls = prRolls.add(roll);
		roll.addDependant(this);
		prTabset.addTab(name, roll);
		roll.sequenceName_(name);
		this.prBindOpenedRoll(roll, name, midiChannel);
		roll.loadPattern(pattern, midiChannel, name.asSymbol);
		roll.markClean;
		index = prRolls.size - 1;
		prTabset.prSelectTab(index);
		^true;
	}

	prAddRoll {
		var name, roll;
		name = "sequence" ++ prPianoRollCounter;
		prPianoRollCounter = prPianoRollCounter + 1;
		roll = this.prMakeRoll;
		roll.sequenceName_(name);
		prRolls = prRolls.add(roll);
		roll.addDependant(this);
		^[name, roll];
	}

	prAssignPart {
		|partNumber|
		if (prActiveRoll.notNil, {
			prActiveRoll.assignSelectedToPart(partNumber);
		});
	}

	prCloseRoll {
		|index|
		var roll;
		roll = prRolls[index];
		if (roll.isDirty, {
			this.prAskDiscard(roll);
			^false;
		});
		this.prDestroyRoll(index);
		^true;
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
		^PianoRoll(palette: prPalette, sequencer: prSequencer, keyRouter: prKeyRouter, sequencerDocument: prSequencerDocument, midiOut: prMidiOut);
	}

	prBindOpenedRoll {
		|roll, name, midiChannel|
		var synthId;
		synthId = prSequencer.synthIdFor(name.asSymbol);
		if (synthId.isNil and: { midiChannel.notNil }, {
			synthId = PatternWriter.synthIdForChannel(midiChannel);
		});
		if (synthId.notNil, {
			roll.synthId_(synthId);
		});
	}

	prAskDiscard {
		|roll|
		var cancel, discard, window;
		window = Window("Unsaved changes", Rect(200, 200, 360, 110));
		window.layout_(
			VLayout(
				StaticText().string_("Discard unsaved changes on this tab?").align_(\center),
				HLayout(
					discard = Button().states_([["Discard"]]),
					cancel = Button().states_([["Cancel"]])
				)
			).margins_(12).spacing_(8)
		);
		discard.action_({
			var index;
			index = prRolls.indexOf(roll);
			window.close;
			if (index.notNil, {
				this.prDestroyRoll(index);
				prTabset.closeTab(index);
			});
		});
		cancel.action_({
			window.close;
		});
		window.front;
	}

	prDestroyRoll {
		|index|
		var roll;
		roll = prRolls[index];
		roll.removeDependant(this);
		roll.destroy;
		if (roll === prActiveRoll, {
			prActiveRoll = nil;
		});
		prRolls.removeAt(index);
	}

	prRenameRoll {
		|index, name|
		var roll;
		roll = prRolls[index];
		if (roll.notNil, {
			roll.sequenceName_(name);
		});
	}

	prSyncTabDirty {
		|roll|
		var index;
		index = prRolls.indexOf(roll);
		if (index.notNil, {
			prTabset.tabDirty_(index, roll.isDirty);
		});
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
		prActiveRoll = prRolls[index];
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
		|theChanged, what, value|
		if (what == \isRecording, {
			if (value, {
				prTabset.canSwitchTab_(false);
				this.prInstallRecordingMidi;
			}, {
				this.prFreeRecordingMidi;
				prTabset.canSwitchTab_(true);
			});
		});
		if (what == \isDirty, {
			this.prSyncTabDirty(theChanged);
		});
	}

	rolls {
		^prRolls;
	}

	tabNames {
		^(prRolls.collect({ |roll| roll.sequenceName }));
	}
}
