SequencerGui {

	var prArranger;
	var prDocument;
	var prDrumPage;
	var prKeyRouter;
	var prMainHeader;
	var prNotifier;
	var prPalette;
	var prRecordPage;
	var prSequencer;
	var prSequencerData;
	var prSettingsView;
	var prStackLayout;
	var prStepPage;
	var prSubTempoKnob;
	var prSynthDesk;
	var prTempoKnob;
	var prVisualise;
	var prWindow;

	close {
		if (prWindow.notNil, {
			prWindow.close;
		});
	}

	front {
		if (prWindow.notNil, {
			prWindow.front;
		});
	}

	init {
		|sequencer|
		var window, midiIndicator, synthsButton, drumsButton, settingsButton, arrangeButton, recordButton, stepButton, recordPage, drumPage, stepPage, visualiseButton, notifier;
		var tempoKnob, subTempoKnob, metronomeKnob, tunerKnob, writeButton;
		var totalMidiNoteCount = 0;
		var renderButtonFunc;

		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "SequencerGui", "init");
		prSequencer = sequencer;

		if (prSequencer.document.notNil, {
			prDocument = SequencerDocument(prSequencer.document);
		}, {
			prDocument = nil;
		});

		prPalette = GuiPalette.default;
		prKeyRouter = SequencerKeyRouter.new;
		prKeyRouter.activeContext_(\record);

		renderButtonFunc = {
			|text,width=100|
			var size = width@50;
			EnhancedButton().background_(prPalette.colour3).borderRadius_(3).borderWidth_(2).minSize_(size).maxSize_(size).font_(Font(size:16)).string_(text).stringColor_(prPalette.colour5).align_(\center).mouseEnterBorderColour_(prPalette.extreme2).mouseEnterStringColour_(prPalette.extreme2).mouseDownBackgroundColour_(prPalette.colour2);
		};

		prArranger = Arranger(prSequencer, prDocument);
		prArranger.openAction_({
			|id, placed, midiChannel|
			if (placed.isKindOf(DrumPattern), {
				if (prDrumPage.openPattern(id.asString, placed, midiChannel, prSequencer.synthesizerClassFor(id).drumMappings), {
					this.prShowPage(4, \drums);
				});
			}, {
				if (prRecordPage.openPattern(id.asString, placed, midiChannel), {
					this.prShowPage(1, \record);
				});
			});
		});
		prArranger.stepOpenAction_({
			|id, placed|
			if (prStepPage.openPattern(id.asString, placed), {
				this.prShowPage(6, \step);
			});
		});
		prSequencer.addDependant(this);
		prSequencer.sequenceIds.do({
			|id|
			prArranger.addSequence(id);
		});
		prArranger.applyQueue;
		prArranger.applyPlaying(prSequencer.playingId);

		prVisualise = Visualise();
		notifier = NotifyingMidiOut(Setup.midi, { |cmd, note, chan|
			if (cmd == \noteOn, {
				prVisualise.noteOn(note, chan);
			}, {
				prVisualise.noteOff(note, chan);
			});
		});
		prNotifier = notifier;
		prSequencer.notifyingMidiOut_(notifier);
		prWindow = Window("Sequencer").background_(prPalette.colour1).front;
		prRecordPage = PianoRollContainer(palette: prPalette, sequencer: prSequencer, keyRouter: prKeyRouter, sequencerDocument: prDocument, midiOut: notifier);
		recordPage = prRecordPage;
		prDrumPage = DrumProgrammerContainer(prSequencer, prDocument, prKeyRouter);
		drumPage = prDrumPage;
		prStepPage = StepRollContainer(prPalette, prKeyRouter, notifier);
		stepPage = prStepPage;
		prWindow.layout = VLayout(
			prMainHeader = BorderView().background_(prPalette.colour2).minHeight_(100).maxHeight_(100).borderWidth_(0).layout_(HLayout(
				StaticText().string_("Sequencer").stringColor_(prPalette.colour5).font_(Font(size:32)),
				[nil, s: 1],
				settingsButton = renderButtonFunc.value("Settings"),
				arrangeButton = renderButtonFunc.value("Arrange"),
				recordButton = renderButtonFunc.value("Record"),
				stepButton = renderButtonFunc.value("Step"),
				synthsButton = renderButtonFunc.value("Synths"),
				drumsButton = renderButtonFunc.value("Drums"),
				visualiseButton = renderButtonFunc.value("Visualise", 120),
				midiIndicator = BorderView().background_(prPalette.colour2).borderColour_(prPalette.colour3).borderRadius_(3).borderWidth_(2).minSize_(50@50).maxSize_(50@50);
			).margins_(25).spacing_(25)),
			prStackLayout = StackLayout(
				prArranger,
				recordPage,
				prSettingsView = View().background_(prPalette.colour2).layout_(
					VLayout(
						HLayout(
							VLayout(
								tempoKnob = Knob()
									.mode_(\vert)
									.minSize_(80@80)
									.maxSize_(80@80),
								StaticText()
									.string_("TEMPO")
									.align_(\center)
									.stringColor_(prPalette.extreme2)
									.minSize_(80@20)
									.maxSize_(80@20)
									.background_(prPalette.colour3)
							),
							VLayout(
								subTempoKnob = Knob()
									.mode_(\vert)
									.minSize_(80@80)
									.maxSize_(80@80),
								StaticText()
									.string_("Sub Tempo")
									.align_(\center)
									.stringColor_(prPalette.extreme2)
									.minSize_(80@20)
									.maxSize_(80@20)
									.background_(prPalette.colour3)
							),
							VLayout(
								metronomeKnob = Knob()
									.mode_(\vert)
									.minSize_(80@80)
									.maxSize_(80@80),
								StaticText()
									.string_("METRONOME")
									.align_(\center)
									.stringColor_(prPalette.extreme2)
									.minSize_(80@20)
									.maxSize_(80@20)
									.background_(prPalette.colour3)
							),
							VLayout(
								tunerKnob = Knob()
									.mode_(\vert)
									.minSize_(80@80)
									.maxSize_(80@80),
								StaticText()
									.string_("TUNER")
									.align_(\center)
									.stringColor_(prPalette.extreme2)
									.minSize_(80@20)
									.maxSize_(80@20)
									.background_(prPalette.colour3)
							),
							writeButton = renderButtonFunc.value("Write", 100),
							[nil, s: 1]
						),
						[nil, s: 1]
					).margins_(25).spacing_(25)
				),
				prSynthDesk = SynthDesk(),
				drumPage,
				prVisualise,
				stepPage
		)).margins_(20).spacing_(20);

		// Draw buttons in main header
		synthsButton.mouseUpAction_({
			this.prShowPage(3, prKeyRouter.activeContext);
		});
		drumsButton.mouseUpAction_({
			this.prShowPage(4, \drums);
		});
		visualiseButton.mouseUpAction_({
			this.prShowPage(5, \visualise);
		});
		prTempoKnob = tempoKnob;
		prSubTempoKnob = subTempoKnob;
		tempoKnob.value_(prSequencer.tempo.explin(Sequencer.tempoMin, Sequencer.tempoMax, 0, 1));
		subTempoKnob.value_(prSequencer.subTempo.linlin(Sequencer.subTempoMin, Sequencer.subTempoMax, 0, 1));
		this.prApplyDeskTempo;
		this.prApplyStoredFxChains;
		tempoKnob.action_({ |knob|
			prSequencer.tempo_(knob.value.linexp(0, 1, Sequencer.tempoMin, Sequencer.tempoMax));
		});
		subTempoKnob.action_({ |knob|
			prSequencer.subTempo_(knob.value.linlin(0, 1, Sequencer.subTempoMin, Sequencer.subTempoMax));
		});
		metronomeKnob.value_(Metronome.volume);
		metronomeKnob.action_({ |knob|
			Metronome.volume_(knob.value);
		});
		tunerKnob.value_(Tuner.volume);
		tunerKnob.action_({ |knob|
			Tuner.volume_(knob.value);
		});
		writeButton.mouseUpAction_({
			this.prWrite;
		});
		settingsButton.mouseUpAction_({
			this.prShowPage(2, \settings);
		});
		arrangeButton.mouseUpAction_({
			this.prShowPage(0, \arrange);
		});
		recordButton.mouseUpAction_({
			this.prShowPage(1, \record);
		});
		stepButton.mouseUpAction_({
			this.prShowPage(6, \step);
		});

		// Set up MIDI indicator
		[\noteOn,\noteOff].do({
			|msgType|
			MIDIdef(format("%_%", \monitorMidi, msgType).asSymbol,{
				|velocity,noteNumber,chan,src|
				if (msgType == \noteOn, {
					totalMidiNoteCount = totalMidiNoteCount + 1;
				},{
					if (totalMidiNoteCount > 0, {
						totalMidiNoteCount	= totalMidiNoteCount - 1;
					});
				});
				if (totalMidiNoteCount > 0, {
					AppClock.sched(0.0, { midiIndicator.background_(prPalette.extreme2); });
				}, {
					AppClock.sched(0.0, { midiIndicator.background_(prPalette.colour2); });
				});
			},msgType:msgType);
		});


		////////////////////////////
		this.prShowPage(1, \record);
		////////////////////////////


		// Tidy up when the window is closed
		prWindow.onClose_({
			prSequencer.prGuiClosed(this);
			recordPage.stopAll;
			drumPage.stopAll;
			stepPage.stopAll;
			prSequencer.stop;
			prSequencer.removeDependant(this);
			[\noteOn,\noteOff].do({
				|msgType|
				MIDIdef(format("%_%", \monitorMidi, msgType).asSymbol).free;
			});
			prVisualise.freeMidi;
			if (prNotifier.notNil, {
				prNotifier.listener_(nil);
			});
			prSequencer.notifyingMidiOut_(nil);
		});
		^this;
	}

	*new {
		|sequencer|
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "SequencerGui", "new");
		^super.new.init(sequencer);
	}

	prApplyDeskTempo {
		if (prSynthDesk.notNil, {
			prSynthDesk.tempo_(prSequencer.tempo * prSequencer.subTempo);
		});
	}

	prApplyFxChain {
		|synthId|
		var stored;
		if (prSynthDesk.isNil, { ^this });
		stored = prSequencer.fxChain(synthId);
		if (stored.isNil, { ^this });
		prSynthDesk.applyFxChain(synthId, stored.inserts, stored.enabled);
	}

	prApplyStoredFxChains {
		prSequencer.fxChainIds.do({
			|synthId|
			this.prApplyFxChain(synthId);
		});
	}

	prShowPage {
		|index, context|
		prStackLayout.index_(index);
		prKeyRouter.activeContext_(context);
		prVisualise.showing_(index == 5);
		if (index == 6 and: { prStepPage.notNil } and: { prStepPage.selectedRoll.notNil }, {
			prStepPage.selectedRoll.focusBackground;
		});
	}

	prWrite {
		if (prDocument.isNil, {
			warn("SequencerGui: there is no document to write into.");
			^this;
		});
		if (this.prRefuseEditorWrite, {
			^this;
		});
		prDocument.writeTempo(prSequencer.tempo);
		this.prWriteFxChains;
		this.prWriteQueue;
		this.prWriteEditors;
	}

	prEditorEntries {
		var entries;
		entries = List.new;
		prRecordPage.rolls.do({
			|roll|
			entries.add((editor: roll, kind: \piano, name: roll.sequenceName));
		});
		prDrumPage.programmers.do({
			|programmer|
			entries.add((editor: programmer, kind: \drums, name: programmer.sequenceName));
		});
		^(entries.asArray);
	}

	prRefuseEditorWrite {
		var counts, entries, name;
		entries = this.prEditorEntries;
		counts = Dictionary.new;
		entries.do({
			|entry|
			name = entry[\name];
			if (name.isNil, {
				name = "";
			});
			counts[name] = (counts[name] ? 0) + 1;
		});
		counts.keysValuesDo({
			|tabName, count|
			if (count > 1, {
				format("SequencerGui: two open editors share the name %, so nothing was written.", tabName).warn;
			});
		});
		if (counts.values.asArray.any({ |count| count > 1 }), {
			^true;
		});
		entries.do({
			|entry|
			if (this.prShouldSkipEditor(entry).not, {
				if (prSequencer.sequenceTypeFor(entry[\name].asSymbol) == \composition, {
					format("SequencerGui: % is a composition id, so nothing was written.", entry[\name]).warn;
					^true;
				});
				if (entry[\editor].synthId.isNil, {
					format("SequencerGui: % has no synthesizer, so nothing was written.", entry[\name]).warn;
					^true;
				});
			});
		});
		^false;
	}

	prShouldSkipEditor {
		|entry|
		var editor, name, type;
		editor = entry[\editor];
		name = entry[\name];
		type = nil;
		if (name.notNil, {
			type = prSequencer.sequenceTypeFor(name.asSymbol);
		});
		if (entry[\kind] == \piano, {
			if (editor.fixedLoopLength.isNil and: { editor.isLoopDefined.not }, {
				^true;
			});
		});
		if (editor.isEmpty and: { type != \midi }, {
			^true;
		});
		^false;
	}

	prWriteEditors {
		var writer;
		writer = PatternWriter(prDocument, prSequencer);
		this.prEditorEntries.do({
			|entry|
			var editor, wrote;
			if (this.prShouldSkipEditor(entry).not, {
				editor = entry[\editor];
				wrote = writer.write(
					entry[\name],
					editor.synthId,
					editor.allNotes,
					editor.loopStart,
					editor.loopEnd,
					editor.choiceRoot
				);
				if (wrote, {
					editor.didWrite;
				});
			});
		});
	}

	prWriteFxChains {
		if (prDocument.isNil, {
			warn("SequencerGui: there is no document to write FX chains into.");
			^this;
		});
		prSynthDesk.chains.do({
			|chain|
			var inserts;
			inserts = chain.fxInserts;
			if (chain.isMaster, {
				if (inserts.size == 0, {
					prDocument.removeFxChain(chain.id);
				}, {
					prDocument.writeFxChain(chain.id, inserts, nil);
				});
			}, {
				if (chain.chainEnabled.not and: { inserts.size == 0 }, {
					prDocument.removeFxChain(chain.id);
				}, {
					prDocument.writeFxChain(chain.id, inserts, chain.chainEnabled);
				});
			});
		});
	}

	prWriteQueue {
		if (prDocument.isNil, {
			warn("SequencerGui: there is no document to write the queue into.");
			^this;
		});
		prDocument.writeQueue(prSequencer.queueItems);
	}

	update {
		|theChanged, what, id|
		if (what == \midiSequenceAdded, {
			prArranger.addSequence(id);
		});
		if (what == \arrangement, {
			prArranger.applyOrigins;
		});
		if (what == \tempo, {
			this.prApplyDeskTempo;
			if (prTempoKnob.notNil, {
				prTempoKnob.value_(id.explin(Sequencer.tempoMin, Sequencer.tempoMax, 0, 1));
			});
		});
		if (what == \subTempo, {
			this.prApplyDeskTempo;
			if (prSubTempoKnob.notNil, {
				prSubTempoKnob.value_(id.linlin(Sequencer.subTempoMin, Sequencer.subTempoMax, 0, 1));
			});
		});
		if (what == \fxChain, {
			this.prApplyFxChain(id);
		});
		if (what == \playing, {
			prArranger.applyPlaying(id);
		});
		if (what == \queue, {
			prArranger.applyQueue;
		});
		if (what == \queuePlaying, {
			prArranger.applyPlaying(prSequencer.playingId);
		});
	}
}
