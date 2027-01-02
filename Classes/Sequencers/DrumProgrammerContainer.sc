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
		prTabset.renameFunc_({ |index, name| this.prRenameProgrammer(index, name) });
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
		programmer.addDependant(this);
		prTabset.addTab(name, programmer);
		programmer.sequenceName_(name);
		this.prBindOpenedProgrammer(programmer, name, midiChannel);
		programmer.loadPattern(pattern, midiChannel, drumMappings, name.asSymbol);
		programmer.markClean;
		index = prProgrammers.size - 1;
		prTabset.prSelectTab(index);
		^true;
	}

	prAddProgrammer {
		var name, programmer;
		name = "drums" ++ prCounter;
		prCounter = prCounter + 1;
		programmer = this.prMakeProgrammer;
		programmer.sequenceName_(name);
		prProgrammers = prProgrammers.add(programmer);
		programmer.addDependant(this);
		^[name, programmer];
	}

	prCloseProgrammer {
		|index|
		var programmer;
		programmer = prProgrammers[index];
		if (programmer.isDirty, {
			this.prAskDiscard(programmer);
			^false;
		});
		this.prDestroyProgrammer(index);
		^true;
	}

	prMakeProgrammer {
		var programmer;
		programmer = DrumProgrammer(prSequencer, prSequencerDocument, prKeyRouter);
		this.prRegisterKeyHandlers;
		^programmer;
	}

	prBindOpenedProgrammer {
		|programmer, name, midiChannel|
		var synthId;
		synthId = prSequencer.synthIdFor(name.asSymbol);
		if (synthId.isNil and: { midiChannel.notNil }, {
			synthId = PatternWriter.synthIdForChannel(midiChannel);
		});
		if (synthId.notNil, {
			programmer.synthId_(synthId);
		});
	}

	prAskDiscard {
		|programmer|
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
			index = prProgrammers.indexOf(programmer);
			window.close;
			if (index.notNil, {
				this.prDestroyProgrammer(index);
				prTabset.closeTab(index);
			});
		});
		cancel.action_({
			window.close;
		});
		window.front;
	}

	prDestroyProgrammer {
		|index|
		var programmer;
		programmer = prProgrammers[index];
		programmer.removeDependant(this);
		programmer.destroy;
		if (programmer === prActiveProgrammer, {
			prActiveProgrammer = nil;
		});
		prProgrammers.removeAt(index);
	}

	prRenameProgrammer {
		|index, name|
		var programmer;
		programmer = prProgrammers[index];
		if (programmer.notNil, {
			programmer.sequenceName_(name);
		});
	}

	prSyncTabDirty {
		|programmer|
		var index;
		index = prProgrammers.indexOf(programmer);
		if (index.notNil, {
			prTabset.tabDirty_(index, programmer.isDirty);
		});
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

	update {
		|theChanged, what, value|
		if (what == \isDirty, {
			this.prSyncTabDirty(theChanged);
		});
	}

	programmers {
		^prProgrammers;
	}

	tabNames {
		^(prProgrammers.collect({ |programmer| programmer.sequenceName }));
	}
}
