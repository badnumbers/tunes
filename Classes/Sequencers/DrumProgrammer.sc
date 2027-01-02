DrumProgrammer : SCViewHolder {
	var prCanvas;
	var prChoiceTree;
	var prClosed = false;
	var prDrumMappings;
	var prGrid;
	var prHighlightedColumn;
	var prHitDuration = 0.0625;
	var prIsPlaying = false;
	var prKeyRouter;
	var prLabelColumnWidth;
	var prLabelFont;
	var prLengthControl;
	var prNotes;
	var prPalette;
	var prRealTimePlayer;
	var prRemoveDrumSoundButton;
	var prRemoveDrumSoundEnabled = true;
	var prRowNoteNumbers;
	var prRowSteps;
	var prRowViews;
	var prRowsHost;
	var prScroll;
	var prSelectedRow;
	var prSequencer;
	var prSequencerDocument;
	var prSquareSize = 48;
	var prStepBeats = 0.25;
	var prStepCount;
	var prStrip;
	var prSyncTo = 4;
	var prUndoHistory;
	var prVelocity = 100;
	var prDirty = false;
	var prSequenceName;
	var prSynthId;

	destroy {
		if (prClosed, { ^this });
		this.prStop;
		prClosed = true;
		this.releaseDependants;
		prNotes = Array.new;
		prUndoHistory = UndoHistory.new;
		prChoiceTree = nil;
		prRowSteps = Array.new;
		prRowViews = Array.new;
		prRowNoteNumbers = Array.new;
	}

	init {
		|sequencer, sequencerDocument, keyRouter|
		var addDrumSoundButton, canvas, content, playButton, prompt, root, scroll, stopButton, strip, syncMenu;
		prSequencer = sequencer;
		prSequencerDocument = sequencerDocument;
		prKeyRouter = keyRouter;
		prUndoHistory = UndoHistory.new;
		prPalette = GuiPalette.default;
		prStepCount = 16;
		prNotes = Array.new;
		prRowNoteNumbers = Array.new;
		prRowSteps = Array.new;
		prRowViews = Array.new;
		prRealTimePlayer = RealTimePlayer(TempoClock.default, Setup.midi, prSequencer);
		prRealTimePlayer.midiChannel_(9);
		prRealTimePlayer.onPlayheadMove_({
			|beat|
			AppClock.sched(0.0, {
				if (prClosed.not, {
					this.prHighlightColumn(beat);
				});
				nil
			});
		});
		prGrid = VLayout().spacing_(8).margins_(8);
		prLabelFont = Font(size: 16);
		prLabelColumnWidth = 8;
		prDrumMappings = Dictionary.new;
		prChoiceTree = PianoRollChoiceTree({
			|note|
			var copy;
			copy = PlayableNote(note.startTime, note.noteNumber, note.velocity);
			if (note.stopTime.notNil, {
				copy.stopTime_(note.stopTime);
			});
			copy.partNumber_(note.partNumber);
			copy;
		}, 0.25);
		addDrumSoundButton = this.prMakeButton("Add drum sound", { this.prAddDrumSound });
		prRemoveDrumSoundButton = this.prMakeButton("Remove drum sound", { this.prRemoveDrumSound });
		addDrumSoundButton.visible_(false);
		prRemoveDrumSoundButton.visible_(false);
		playButton = this.prMakeButton("Play", { this.prPlay });
		stopButton = this.prMakeButton("Stop", { this.prStop });
		syncMenu = PopUpMenu()
			.items_((1..16).collect({ |number| number.asString }))
			.value_(3)
			.font_(Font(size: 16))
			.minWidth_(70)
			.action_({ |menu|
				prSyncTo = menu.item.asInteger;
			});
		prLengthControl = SequenceLengthControl(prPalette, allowUnlimited: false, initialLength: 4);
		prLengthControl.onLengthChange_({
			|length|
			this.prApplyLength(length);
			this.markDirty;
		});
		strip = View().background_(prPalette.colour2).minHeight_(70).maxHeight_(70).layout_(
			HLayout(
				addDrumSoundButton,
				prRemoveDrumSoundButton,
				StaticText().string_("Sync to").stringColor_(prPalette.colour5).align_(\center).font_(Font(size: 16)).minWidth_(80),
				syncMenu,
				playButton,
				stopButton,
				[nil, s: 1],
				prLengthControl.view
			).margins_(10).spacing_(10)
		);
		root = View().background_(prPalette.colour1);
		content = View(root, root.bounds.moveTo(0, 0)).background_(prPalette.colour1);
		prompt = CommandPrompt(
			parent: nil,
			bounds: nil,
			commands: [
				AmpCommand.new,
				SetCommand([AmpCommand.new]),
				ChoiceCommand(prChoiceTree, { this.prRefreshFromTree })
			],
			palette: prPalette,
			ambientParameters: (
				selectedNotes: { this.prSelectedNotes },
				allNotes: { prNotes },
				loopStart: { if (prStepCount > 0, { 0 }, { nil }) },
				loopEnd: { if (prStepCount > 0, { prStepCount * prStepBeats }, { nil }) },
				start: { if (prStrip.isNil, { nil }, { prStrip.selectionStart }) },
				end: { if (prStrip.isNil, { nil }, { prStrip.selectionEnd }) },
				root: { prChoiceTree.root }
			),
			overlayParent: root,
			onExecute: nil,
			commandRunner: { |command, args| this.prExecuteCommand(command, args) }
		);
		scroll = ScrollView();
		scroll.hasBorder_(false);
		scroll.background_(prPalette.colour1);
		prScroll = scroll;
		canvas = View();
		prCanvas = canvas;
		canvas.background_(prPalette.colour1);
		scroll.canvas_(canvas);
		prRowsHost = View(canvas, Rect(0, 20, 10, 10)).background_(prPalette.colour1);
		prRowsHost.layout_(prGrid);
		prStrip = DrumProgrammerStrip(canvas, scroll, prPalette, prStepBeats, prSquareSize, 8, { this.prLayoutCanvas });
		this.prInstallKeyDown(prStrip.view);
		content.layout_(
			VLayout(
				prompt.view,
				[scroll, s: 1],
				strip
			).margins_(0).spacing_(4)
		);
		root.onResize_({
			content.bounds = root.bounds.moveTo(0, 0);
		});
		this.prInstallKeyDown(root);
		this.prInstallKeyDown(canvas);
		this.prInstallKeyDown(scroll);
		this.view = root;
		if (prKeyRouter.notNil, {
			prKeyRouter.on(\drums, \undo, { this.undo });
			prKeyRouter.on(\drums, \redo, { this.redo });
			prKeyRouter.on(\drums, \redoY, { this.redo });
		});
		this.prReplaceRows(this.prIdleDrumMappings);
		this.prBindIdleDrumSynth;
		this.prUpdateLoopEnd;
	}

	loadPattern {
		|pattern, midiChannel, drumMappings, id|
		Validator.validateMethodParameterType(pattern, DrumPattern, "pattern", "DrumProgrammer", "loadPattern");
		Validator.validateMethodParameterType(midiChannel, SimpleNumber, "midiChannel", "DrumProgrammer", "loadPattern", allowNil: true);
		Validator.validateMethodParameterType(drumMappings, Dictionary, "drumMappings", "DrumProgrammer", "loadPattern");
		Validator.validateMethodParameterType(id, Symbol, "id", "DrumProgrammer", "loadPattern", allowNil: true);
		if (SequenceLengthControl.isIntegerBeats(pattern.duration).not or: { pattern.duration.round.asInteger < 1 }, {
			"This pattern does not last a whole number of beats, so it can't be opened in the drum programmer.".warn;
			^false;
		});
		this.prStop;
		this.prClearColumnHighlight;
		if (midiChannel.notNil, {
			prRealTimePlayer.midiChannel_(midiChannel);
			this.prBindSynthFromChannel(midiChannel);
		});
		if (id.notNil, {
			prSequenceName = id.asString;
		});
		prUndoHistory = UndoHistory.new;
		this.prResetTree;
		if (pattern.structure.notNil, {
			this.prInstallStructure(pattern.structure, 0, prChoiceTree.root, id);
		}, {
			pattern.notes.do({
				|note|
				this.prPlaceLoadedNote(note, 0, prChoiceTree.root);
			});
		});
		this.prApplyLength(pattern.duration.round.asInteger);
		this.prReplaceRows(drumMappings);
		this.prUpdateLoopEnd;
		this.markClean;
		^true;
	}

	*new {
		|sequencer, sequencerDocument, keyRouter|
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "DrumProgrammer", "new", allowNil: true);
		Validator.validateMethodParameterType(sequencerDocument, SequencerDocument, "sequencerDocument", "DrumProgrammer", "new", allowNil: true);
		Validator.validateMethodParameterType(keyRouter, SequencerKeyRouter, "keyRouter", "DrumProgrammer", "new", allowNil: true);
		^super.new.init(sequencer, sequencerDocument, keyRouter);
	}

	prAddDrumSound {
		var rowView, steps;
		# rowView, steps = this.prMakeRow(nil, nil);
		prGrid.insert(rowView, 0);
		prRowViews = prRowViews.insert(0, rowView);
		prRowSteps = prRowSteps.insert(0, steps);
		prRowNoteNumbers = prRowNoteNumbers.insert(0, nil);
		this.prRefreshRemoveButtons;
	}

	prAddNote {
		|note|
		note.partNumber_(note.noteNumber);
		prChoiceTree.placeNew(note);
		this.prSyncVisibleNotes;
		this.prSyncSequence;
		this.markDirty;
	}

	prAddOneStep {
		var index;
		index = prStepCount;
		prRowSteps.do({
			|steps, rowIndex|
			var step;
			step = this.prMakeStep(index, prRowNoteNumbers[rowIndex]);
			this.prInstallKeyDown(step.square);
			prRowViews[rowIndex].layout.insert(step.square, steps.size + 1);
			steps = steps.add(step);
			prRowSteps[rowIndex] = steps;
			this.prSyncSquareBorder(step.square, index, prRowViews[rowIndex] === prSelectedRow);
			this.prSyncRowBackground(prRowViews[rowIndex], steps.size);
		});
		prStepCount = prStepCount + 1;
		this.prUpdateLoopEnd;
		this.prRefreshRemoveButtons;
	}

	prApplyLength {
		|length|
		var targetSteps;
		targetSteps = length * 4;
		while {
			prStepCount < targetSteps
		} {
			this.prAddOneStep;
		};
		while {
			prStepCount > targetSteps
		} {
			this.prRemoveOneStep;
		};
		if (prLengthControl.notNil, {
			prLengthControl.length_(length);
		});
	}

	prClearColumnHighlight {
		var columnIndex;
		if (prClosed, { ^this });
		columnIndex = prHighlightedColumn;
		if (columnIndex.isNil, { ^this });
		prHighlightedColumn = nil;
		prRowSteps.do({
			|steps, rowIndex|
			var step;
			step = steps[columnIndex];
			if (step.notNil, {
				this.prSyncSquareBorder(step.square, columnIndex, prRowViews[rowIndex] === prSelectedRow);
			});
		});
	}

	prClearRowSelection {
		var rowView;
		rowView = prSelectedRow;
		prSelectedRow = nil;
		if (rowView.notNil, {
			this.prSyncRowBorders(rowView);
		});
	}

	prDropNotesForNoteNumber {
		|noteNumber|
		if (noteNumber.isNil, { ^this });
		prChoiceTree.allNotes.copy.do({
			|note|
			if (note.noteNumber == noteNumber, {
				prChoiceTree.removeNote(note);
			});
		});
		this.prSyncVisibleNotes;
		this.prSyncSequence;
	}

	prExecuteCommand {
		|command, args|
		var before, recorded;
		recorded = command.undoCommand(args);
		before = recorded.beforeImage(args);
		command.execute(args);
		if (before.notNil && { before.size > 0 }, {
			prUndoHistory.push(recorded, before, recorded.afterImage(args, before));
		});
		this.markDirty;
	}

	prFindVisibleNote {
		|noteNumber, startTime|
		^prChoiceTree.visibleNotes.detect({
			|note|
			(note.noteNumber == noteNumber) && { note.startTime == startTime }
		});
	}

	prHighlightColumn {
		|beat|
		var columnIndex;
		if (prClosed, { ^this });
		if (prIsPlaying.not, {
			this.prClearColumnHighlight;
			^this;
		});
		columnIndex = (beat.round(prRealTimePlayer.delta) / prStepBeats).floor.asInteger;
		if (columnIndex == prHighlightedColumn, { ^this });
		this.prClearColumnHighlight;
		if ((columnIndex < 0) || (columnIndex >= prStepCount), { ^this });
		prHighlightedColumn = columnIndex;
		prRowSteps.do({
			|steps, rowIndex|
			var step;
			step = steps[columnIndex];
			if (step.notNil, {
				this.prSyncSquareBorder(step.square, columnIndex, prRowViews[rowIndex] === prSelectedRow);
			});
		});
	}

	prIdleDrumMappings {
		var classes;
		classes = Set.new;
		Config.hardwareSynthesizers.do({
			|config|
			if (config.synthesizerClass.isDrumMachine, {
				classes.add(config.synthesizerClass);
			});
		});
		if (classes.size == 1, {
			^classes.asArray[0].drumMappings;
		});
		^Dictionary.new;
	}

	prInstallChoice {
		|node, origin, parent, id|
		var choice;
		choice = PianoRollChoice(origin, origin + node[\duration]);
		if (id.notNil, {
			choice.source_((id: id, index: node[\sourceIndex], count: node[\sourceCount]));
		});
		node[\options].do({
			|optionNode|
			var option;
			option = PianoRollOption();
			choice.addOption(option);
			this.prInstallStructure(optionNode, origin, option, id);
		});
		choice.showingIndex_(0);
		parent.addChoice(choice);
	}

	prInstallKeyDown {
		|view|
		view.keyDownAction_({ |view, char, modifiers, unicode, keycode, key|
			this.prKeyDownReturn(char, modifiers, unicode, keycode, key);
		});
	}

	prInstallRow {
		|name, noteNumber|
		var rowView, steps;
		# rowView, steps = this.prMakeRow(name, noteNumber);
		prGrid.add(rowView);
		prRowViews = prRowViews.add(rowView);
		prRowSteps = prRowSteps.add(steps);
		prRowNoteNumbers = prRowNoteNumbers.add(noteNumber);
	}

	prInstallStructure {
		|node, origin, option, id|
		if (node[\kind] == \choice, {
			this.prInstallChoice(node, origin, option, id);
			^this;
		});
		node[\notes].do({
			|spec|
			this.prPlaceLoadedNote(spec, origin, option);
		});
		node[\children].do({
			|child|
			this.prInstallChoice(child[\choice], origin + child[\at], option, id);
		});
	}

	prKeyDownReturn {
		|char, modifiers, unicode, keycode, key|
		if (prKeyRouter.isNil, { ^nil });
		^(prKeyRouter.keyDownReturnValue(char, modifiers, unicode, keycode, key));
	}

	prLayoutCanvas {
		var gap, height, origin, rowCount, rowsHeight, stripHeight, width;
		if (prStrip.isNil or: { prCanvas.isNil or: { prRowsHost.isNil } }, { ^this });
		gap = 8;
		stripHeight = prStrip.view.bounds.height;
		origin = 8 + prLabelColumnWidth + gap;
		width = origin + (prStepCount * prSquareSize);
		if (prStepCount > 1, {
			width = width + ((prStepCount - 1) * gap);
		});
		width = width + 8;
		rowCount = prRowViews.size;
		rowsHeight = 8;
		if (rowCount > 0, {
			rowsHeight = 8 + (rowCount * prSquareSize) + ((rowCount - 1) * gap) + 8;
		});
		height = stripHeight + rowsHeight;
		prRowsHost.bounds = Rect(0, stripHeight, width.max(1), rowsHeight.max(1));
		prCanvas.minSize_(width.max(1) @ height.max(1));
		prStrip.geometry_(width.max(1), origin, prStepCount);
	}

	prMakeButton {
		|label, action|
		var font, textBounds, width, button;
		font = Font(size: 16);
		textBounds = label.bounds(font);
		width = textBounds.width + 32;
		button = EnhancedButton()
			.background_(prPalette.colour3)
			.borderRadius_(3)
			.borderWidth_(2)
			.minSize_(width@50)
			.maxSize_(width@50)
			.font_(font)
			.string_(label)
			.stringColor_(prPalette.colour5)
			.align_(\center)
			.mouseEnterBorderColour_(prPalette.extreme2)
			.mouseEnterStringColour_(prPalette.extreme2)
			.mouseDownBackgroundColour_(prPalette.colour2)
			.mouseUpAction_({
				{ action.value }.defer;
			});
		^button;
	}

	prMakeLabel {
		|name|
		var text;
		text = "";
		if (name.notNil, {
			text = name.asString;
		});
		^StaticText()
			.string_(text)
			.font_(prLabelFont)
			.align_(\left)
			.stringColor_(prPalette.extreme2)
			.background_(prPalette.colour1)
			.minSize_(prLabelColumnWidth@prSquareSize)
			.maxSize_(prLabelColumnWidth@prSquareSize);
	}

	prMakeRow {
		|name, noteNumber|
		var held, label, layout, rowView, steps;
		held = false;
		layout = HLayout().spacing_(8).margins_(0);
		label = this.prMakeLabel(name);
		this.prInstallKeyDown(label);
		layout.add(label);
		steps = Array.new;
		prStepCount.do({
			|index|
			var step;
			step = this.prMakeStep(index, noteNumber);
			this.prInstallKeyDown(step.square);
			layout.add(step.square);
			steps = steps.add(step);
		});
		layout.add(nil, 1);
		rowView = View().minHeight_(prSquareSize).layout_(layout);
		this.prSyncRowBackground(rowView, steps.size);
		steps.do({
			|step, columnIndex|
			this.prSyncSquareBorder(step.square, columnIndex, false);
		});
		label.mouseDownAction_({
			|view, x, y, modifiers, buttonNumber, clickCount|
			if (buttonNumber == 0, {
				held = true;
				this.prSetLabelPressed(view, true);
				this.prSelectRow(rowView);
				this.prPreviewDrum(noteNumber);
			});
			nil
		});
		label.mouseUpAction_({
			|view|
			held = false;
			this.prSetLabelPressed(view, false);
			nil
		});
		label.mouseLeaveAction_({
			|view|
			if (held, {
				this.prSetLabelPressed(view, false);
			});
			nil
		});
		label.mouseEnterAction_({
			|view|
			if (held, {
				this.prSetLabelPressed(view, true);
			});
			nil
		});
		^[rowView, steps];
	}

	prMakeStep {
		|columnIndex, noteNumber|
		var existing, step;
		existing = nil;
		if (noteNumber.notNil, {
			existing = this.prFindVisibleNote(noteNumber, this.prNoteStartTime(columnIndex));
		});
		step = DrumStep(
			noteNumber,
			this.prNoteStartTime(columnIndex),
			prPalette,
			prSquareSize,
			prVelocity,
			prHitDuration,
			{ |note| this.prAddNote(note) },
			{ |note| this.prRemoveNote(note) },
			existing,
			{ |before, after| this.prRecordAmplitudeGesture(step, before, after) }
		);
		^step;
	}

	prNoteStartTime {
		|columnIndex|
		^(columnIndex * prStepBeats);
	}

	prPlaceLoadedNote {
		|note, origin, option|
		var playable, start;
		start = ((note[\startTime] + origin) / prStepBeats).round * prStepBeats;
		playable = PlayableNote(start, note[\noteNumber], note[\velocity]);
		playable.stopTime_(start + prHitDuration);
		playable.partNumber_(note[\noteNumber]);
		if (note[\amp].notNil, {
			playable.amp_(note[\amp]);
		});
		option.addNote(playable);
	}

	prPlay {
		if (prIsPlaying, { ^this });
		if (prLengthControl.notNil and: { prLengthControl.commit.not }, { ^this });
		prRealTimePlayer.sequence_(prNotes);
		if (prSequencer.notNil, {
			prRealTimePlayer.play(
				startNow: true,
				syncTo: prSyncTo
			);
		}, {
			prRealTimePlayer.playheadTime_(0);
			prRealTimePlayer.play();
		});
		prIsPlaying = true;
	}

	prPreviewDrum {
		|noteNumber|
		var midi;
		if (noteNumber.isNil, { ^this });
		midi = Setup.midi;
		midi.noteOn(chan: prRealTimePlayer.midiChannel, note: noteNumber, veloc: 100);
		TempoClock.default.sched(prHitDuration, {
			midi.noteOff(chan: prRealTimePlayer.midiChannel, note: noteNumber, veloc: 100);
			nil
		});
	}

	prRebindSquares {
		prRowSteps.do({
			|steps, rowIndex|
			var noteNumber;
			noteNumber = prRowNoteNumbers[rowIndex];
			steps.do({
				|step|
				var note;
				note = nil;
				if (noteNumber.notNil, {
					note = this.prFindVisibleNote(noteNumber, step.startTime);
				});
				step.showNote(note);
			});
		});
	}

	prRecordAmplitudeGesture {
		|step, before, after|
		var afterImage, beforeImage;
		beforeImage = IdentityDictionary.new;
		beforeImage.put(step, before);
		afterImage = IdentityDictionary.new;
		afterImage.put(step, after);
		prUndoHistory.push(AmpCommand.new, beforeImage, afterImage);
		this.markDirty;
	}

	prRefreshChoiceMenus {
		var loopEnd, rows;
		if (prStrip.isNil, { ^this });
		loopEnd = prStepCount * prStepBeats;
		rows = prChoiceTree.visibleRows.collect({
			|row|
			var specs;
			specs = List.new;
			row.do({
				|choice|
				var endBeat;
				if (choice.start < loopEnd, {
					endBeat = choice.end.min(loopEnd);
					specs.add((
						startBeat: choice.start,
						endBeat: endBeat,
						count: choice.options.size,
						index: choice.showingIndex,
						action: {
							|index|
							choice.showingIndex_(index);
							this.markDirty;
							AppClock.sched(0, { this.prRefreshFromTree; nil });
						},
						clickAction: { this.prSelectChoiceSource(choice) }
					));
				});
			});
			specs.asArray;
		});
		rows = rows.select({ |row| row.size > 0 });
		prStrip.choiceRows_(rows);
	}

	prRefreshFromTree {
		if (prClosed, { ^this });
		this.prRebindSquares;
		this.prSyncVisibleNotes;
		this.prSyncSequence;
		this.prRefreshChoiceMenus;
	}

	prRefreshRemoveButtons {
		prRemoveDrumSoundEnabled = this.prSetButtonEnabled(prRemoveDrumSoundButton, prRowViews.size > 0, prRemoveDrumSoundEnabled);
	}

	prRemoveDrumSound {
		var noteNumber, rowView;
		if (prRowViews.size == 0, { ^this });
		noteNumber = prRowNoteNumbers.removeAt(0);
		rowView = prRowViews.removeAt(0);
		if (rowView === prSelectedRow, {
			prSelectedRow = nil;
		});
		prRowSteps.removeAt(0);
		rowView.remove;
		this.prDropNotesForNoteNumber(noteNumber);
		this.prRefreshRemoveButtons;
	}

	prRemoveNote {
		|note|
		prChoiceTree.removeNote(note);
		this.prSyncVisibleNotes;
		this.prSyncSequence;
		this.markDirty;
	}

	prRemoveOneStep {
		if (prStepCount == 0, { ^this });
		if (prHighlightedColumn == (prStepCount - 1), {
			prHighlightedColumn = nil;
		});
		prRowSteps.do({
			|steps, rowIndex|
			var step;
			step = steps.pop;
			if (step.notNil, {
				step.square.remove;
			});
			this.prSyncRowBackground(prRowViews[rowIndex], steps.size);
		});
		prStepCount = prStepCount - 1;
		this.prUpdateLoopEnd;
	}

	prReplaceRows {
		|mappings|
		var names, width;
		prDrumMappings = mappings;
		if (prDrumMappings.isNil, {
			prDrumMappings = Dictionary.new;
		});
		prRowViews.copy.do({ |rowView| rowView.remove });
		prRowViews = Array.new;
		prRowSteps = Array.new;
		prRowNoteNumbers = Array.new;
		prSelectedRow = nil;
		names = this.prSortedNoteNumbers.collect({ |noteNumber| prDrumMappings[noteNumber].asString });
		width = 8;
		if (names.size > 0, {
			width = names.collect({ |name| name.bounds(prLabelFont).width }).maxItem + 8;
		});
		prLabelColumnWidth = width;
		this.prSortedNoteNumbers.do({
			|noteNumber|
			this.prInstallRow(prDrumMappings[noteNumber], noteNumber);
		});
		this.prRefreshRemoveButtons;
		this.prLayoutCanvas;
	}

	prResetTree {
		prChoiceTree.restore((
			rootNotes: [],
			rootChoices: [],
			choices: []
		));
	}

	prSelectChoiceSource {
		|choice|
		var source;
		source = choice.source;
		if (prSequencerDocument.isNil or: { source.isNil }, { ^this });
		prSequencerDocument.selectChoice(source[\id], source[\index], source[\count]);
	}

	prSelectRow {
		|rowView|
		var previous, wasSelected;
		wasSelected = prSelectedRow === rowView;
		previous = prSelectedRow;
		prSelectedRow = nil;
		if (previous.notNil, {
			this.prSyncRowBorders(previous);
		});
		if (wasSelected.not, {
			prSelectedRow = rowView;
			this.prSyncRowBorders(rowView);
		});
	}

	prSelectedNotes {
		var index;
		if (prSelectedRow.isNil, { ^[] });
		index = prRowViews.indexOf(prSelectedRow);
		if (index.isNil, { ^[] });
		^prRowSteps[index];
	}

	prSetButtonEnabled {
		|button, isEnabled, wasEnabled|
		if (wasEnabled == isEnabled, {
			^isEnabled;
		});
		button.enabled_(isEnabled);
		if (isEnabled, {
			button.background_(prPalette.colour3);
			button.stringColor_(prPalette.colour5);
		}, {
			button.background_(prPalette.colour4);
			button.stringColor_(prPalette.colour2);
		});
		^isEnabled;
	}

	prSetLabelPressed {
		|label, isPressed|
		if (isPressed, {
			label.background_(prPalette.colour3);
		}, {
			label.background_(prPalette.colour1);
		});
	}

	prSortedNoteNumbers {
		^prDrumMappings.keys.asArray.sort;
	}

	prStop {
		if (prIsPlaying.not, { ^this });
		if (prRealTimePlayer.notNil, {
			prRealTimePlayer.stop;
		});
		prIsPlaying = false;
		this.prClearColumnHighlight;
	}

	prSyncRowBackground {
		|rowView, squareCount|
		if (squareCount == 0, {
			rowView.background_(prPalette.colour3);
		}, {
			rowView.background_(prPalette.colour1);
		});
	}

	prSyncRowBorders {
		|rowView|
		var index, steps;
		index = prRowViews.indexOf(rowView);
		if (index.isNil, { ^this });
		steps = prRowSteps[index];
		steps.do({
			|step, columnIndex|
			this.prSyncSquareBorder(step.square, columnIndex, rowView === prSelectedRow);
		});
	}

	prSyncSequence {
		prRealTimePlayer.sequence_(prNotes);
	}

	prSyncSquareBorder {
		|square, columnIndex, isSelected|
		var playing;
		if (square.isNil, { ^this });
		playing = prHighlightedColumn == columnIndex;
		if (playing != isSelected, {
			square.borderColour_(prPalette.extreme2);
			square.borderWidth_(2);
		}, {
			square.borderWidth_(0);
		});
	}

	prSyncVisibleNotes {
		var end;
		end = prStepCount * prStepBeats;
		prNotes = prChoiceTree.visibleNotes.select({
			|note|
			note.startTime < end;
		});
	}

	prUpdateLoopEnd {
		var end;
		end = prStepCount * prStepBeats;
		if (prChoiceTree.notNil, {
			prChoiceTree.loopEnd_(end);
		});
		if (prStepCount == 0, {
			if (prIsPlaying, {
				this.prStop;
			});
			this.prSyncVisibleNotes;
			this.prSyncSequence;
			this.prRefreshChoiceMenus;
			this.prLayoutCanvas;
			^this;
		});
		prRealTimePlayer.loopEnd_(end);
		this.prSyncVisibleNotes;
		this.prSyncSequence;
		this.prRefreshChoiceMenus;
		this.prLayoutCanvas;
	}

	redo {
		prUndoHistory.redo;
		this.markDirty;
	}

	stop {
		this.prStop;
	}

	undo {
		prUndoHistory.undo;
		this.markDirty;
	}

	allNotes {
		if (prChoiceTree.isNil, { ^[] });
		^(prChoiceTree.allNotes);
	}

	choiceRoot {
		if (prChoiceTree.isNil, { ^nil });
		^(prChoiceTree.root);
	}

	didWrite {
		this.prRefreshChoiceMenus;
		this.markClean;
	}

	isDirty {
		^prDirty;
	}

	isEmpty {
		^(this.allNotes.size == 0);
	}

	loopEnd {
		if (prStepCount <= 0, { ^nil });
		^(prStepCount * prStepBeats);
	}

	loopStart {
		if (prStepCount <= 0, { ^nil });
		^0;
	}

	markClean {
		if (prDirty.not, { ^this });
		prDirty = false;
		this.changed(\isDirty, prDirty);
	}

	markDirty {
		if (prClosed, { ^this });
		if (prDirty, { ^this });
		prDirty = true;
		this.changed(\isDirty, prDirty);
	}

	midiChannel {
		if (prRealTimePlayer.isNil, { ^nil });
		^(prRealTimePlayer.midiChannel);
	}

	sequenceName {
		^prSequenceName;
	}

	sequenceName_ {
		|name|
		Validator.validateMethodParameterType(name, String, "name", "DrumProgrammer", "sequenceName_");
		if (name.size == 0, {
			Error("The name parameter provided to DrumProgrammer.sequenceName_ must not be empty.").throw;
		});
		if (prSequenceName == name, { ^this });
		if (prSequenceName.notNil, {
			this.markDirty;
		});
		prSequenceName = name;
	}

	synthId {
		^prSynthId;
	}

	synthId_ {
		|id|
		Validator.validateMethodParameterType(id, Symbol, "id", "DrumProgrammer", "synthId_", allowNil: true);
		prSynthId = id;
		if (id.notNil, {
			this.prApplySynthChannel(id);
		});
	}

	prApplySynthChannel {
		|id|
		var config;
		if (Config.hasHardwareSynthesizer(id).not, {
			Error(format("DrumProgrammer.synthId_ found no hardware synthesizer named %.", id)).throw;
		});
		config = Config.hardwareSynthesizers[id];
		if (config.midiChannels.size > 0 and: { prRealTimePlayer.notNil }, {
			prRealTimePlayer.midiChannel_(config.midiChannels[0]);
		});
	}

	prBindIdleDrumSynth {
		var configs;
		configs = List.new;
		Config.hardwareSynthesizers.do({
			|config|
			if (config.synthesizerClass.isDrumMachine, {
				configs.add(config);
			});
		});
		if (configs.size == 1, {
			this.synthId_(configs[0].id);
		});
	}

	prBindSynthFromChannel {
		|chan|
		var synthId;
		synthId = PatternWriter.synthIdForChannel(chan);
		if (synthId.notNil, {
			prSynthId = synthId;
		});
	}
}
