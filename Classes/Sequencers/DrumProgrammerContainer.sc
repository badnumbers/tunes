DrumProgrammerContainer : SCViewHolder {
	var prActiveProgrammer;
	var prCounter;
	var prKeyRouter;
	var prPalette;
	var prProgrammers;
	var prSequencer;
	var prSequencerDocument;
	var prTabset;

	init {
		|sequencer, sequencerDocument, keyRouter|
		var created;
		prSequencer = sequencer;
		prSequencerDocument = sequencerDocument;
		prKeyRouter = keyRouter;
		prPalette = GuiPalette.default;
		prCounter = 1;
		prProgrammers = Array.new;
		prActiveProgrammer = nil;
		prTabset = Tabset().minHeight_(100).cornerRadius_(5).tabHeight_(25).backgroundColour_(prPalette.colour1).foregroundColour_(prPalette.colour2).selectedTabTextColour_(prPalette.colour5).unselectedTabTextColour_(prPalette.colour4);
		prTabset.pagePadding_(5);
		prTabset.canSwitchTab_(true);
		prTabset.selectFunc_({ |index| this.prSelectProgrammer(index) });
		prTabset.closeFunc_({ |index| this.prCloseProgrammer(index) });
		prTabset.addViewFunc_({ this.prAddProgrammer });
		this.prRegisterKeyHandlers;
		created = prTabset.addViewFunc.value;
		prTabset.addTab(created[0], created[1]);
		this.view = prTabset.view;
	}

	*new {
		|sequencer, sequencerDocument, keyRouter|
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "DrumProgrammerContainer", "new");
		Validator.validateMethodParameterType(sequencerDocument, SequencerDocument, "sequencerDocument", "DrumProgrammerContainer", "new", allowNil: true);
		Validator.validateMethodParameterType(keyRouter, SequencerKeyRouter, "keyRouter", "DrumProgrammerContainer", "new");
		^super.new.init(sequencer, sequencerDocument, keyRouter);
	}

	openPattern {
		|name, pattern, midiChannel, drumMappings|
		var index, programmer;
		Validator.validateMethodParameterType(name, String, "name", "DrumProgrammerContainer", "openPattern");
		Validator.validateMethodParameterType(pattern, DrumPattern, "pattern", "DrumProgrammerContainer", "openPattern");
		Validator.validateMethodParameterType(midiChannel, SimpleNumber, "midiChannel", "DrumProgrammerContainer", "openPattern", allowNil: true);
		Validator.validateMethodParameterType(drumMappings, Dictionary, "drumMappings", "DrumProgrammerContainer", "openPattern");
		if (SequenceLengthControl.isIntegerBeats(pattern.duration).not or: { pattern.duration.round.asInteger < 1 }, {
			"This pattern does not last a whole number of beats, so it can't be opened in the drum programmer.".warn;
			^false;
		});
		programmer = this.prMakeProgrammer;
		prProgrammers = prProgrammers.add(programmer);
		prTabset.addTab(name, programmer);
		programmer.loadPattern(pattern, midiChannel, drumMappings, name.asSymbol);
		index = prProgrammers.size - 1;
		prTabset.prSelectTab(index);
		^true;
	}

	prAddProgrammer {
		var name, programmer;
		name = "drums" ++ prCounter;
		prCounter = prCounter + 1;
		programmer = this.prMakeProgrammer;
		prProgrammers = prProgrammers.add(programmer);
		^[name, programmer];
	}

	prCloseProgrammer {
		|index|
		var programmer;
		programmer = prProgrammers[index];
		programmer.destroy;
		if (programmer === prActiveProgrammer, {
			prActiveProgrammer = nil;
		});
		prProgrammers.removeAt(index);
	}

	prMakeProgrammer {
		var programmer;
		programmer = DrumProgrammer(prSequencer, prSequencerDocument, prKeyRouter);
		this.prRegisterKeyHandlers;
		^programmer;
	}

	prRedo {
		if (prActiveProgrammer.notNil, {
			prActiveProgrammer.redo;
		});
	}

	prRegisterKeyHandlers {
		prKeyRouter.on(\drums, \redo, { this.prRedo });
		prKeyRouter.on(\drums, \redoY, { this.prRedo });
		prKeyRouter.on(\drums, \undo, { this.prUndo });
	}

	prSelectProgrammer {
		|index|
		if (prProgrammers[index].isNil, {
			^this;
		});
		prActiveProgrammer = prProgrammers[index];
		prActiveProgrammer.view.focus;
	}

	prUndo {
		if (prActiveProgrammer.notNil, {
			prActiveProgrammer.undo;
		});
	}

	stopAll {
		prProgrammers.do({ |programmer|
			programmer.stop;
		});
	}
}
