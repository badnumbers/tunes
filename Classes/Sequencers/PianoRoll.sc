PianoRoll : SCViewHolder {
	var prAbsoluteStartTime;
	var prActiveModifierKeys=0;
	var prBackgroundView;
	var prBeatCount = 64;
	var prBeatLineViews;
	var prChoiceTree;
	var prClosed = false;
	var prCommandPrompt;
	var prDrawNote;
	var prFreshRecordingBeat = 0;
	var prIsRecording = false;
	var prKeyRouter;
	var prLengthControl;
	var prLoopMarkers;
	var prNoteDeleteFunc;
	var prNoteDeselectFunc;
	var prNoteSelectFunc;
	var prNoteViewScale;
	var prOpenNoteElapsed;
	var prOpenNotes;
	var prPalette;
	var prPianoRollHeight;
	var prPianoRollWidth;
	var prPlayLoopButton;
	var prRealTimePlayer;
	var prRecordedNotes;
	var prRecordingClock;
	var prRecordingGrowBeats = 4;
	var prRecordingLookaheadBeats = 4;
	var prRecordingNow;
	var prRecordingOriginPlayhead;
	var prRecordingTakeBeat;
	var prRecordingTrackBeats = 0.0625;
	var prRecordingWraps = false;
	var prReportedPlayhead;
	var prReportedPlayheadElapsedTime;
	var prRollLength;
	var prScrollView;
	var prSequencer;
	var prSequencerDocument;
	var prSidebar;
	var prSyncLabel;
	var prSyncMenu;
	var prSyncTo = 4;
	var prTimeline;
	var prUndoHistory;
	var prView;
	var prDirty = false;
	var prSequenceName;
	var prSynthId;
	var prWarnedInvalidChannel = false;

	assignSelectedToPart {
		|partNumber|
		Validator.validateMethodParameterType(partNumber, Integer, "partNumber", "PianoRoll", "assignSelectedToPart");
		if (partNumber < 1 or: { partNumber > 9 }, {
			Error(format("The partNumber parameter provided to PianoRoll.assignSelectedToPart must be an integer from 1 to 9. The value % was provided.", partNumber)).throw;
		});
		this.prExecuteCommand(PartCommand.new, (selectedNotes: this.selectedNotes, values: [partNumber]));
	}

	commandPrompt {
		^prCommandPrompt;
	}

	deleteSelected {
		this.prExecuteCommand(DeleteCommand.new, (selectedNotes: this.selectedNotes));
	}

	destroy {
		if (prClosed, { ^this });
		this.stopRecording;
		this.stopLoop;
		prClosed = true;
		this.releaseDependants;
		prOpenNotes = Array.new;
		prOpenNoteElapsed = IdentityDictionary.new;
		prRecordedNotes = Array.new;
		prUndoHistory = UndoHistory.new;
		prChoiceTree = nil;
		prNoteSelectFunc = nil;
		prNoteDeleteFunc = nil;
		prNoteDeselectFunc = nil;
		prDrawNote = nil;
		prRecordingNow = nil;
		prRecordingClock = nil;
		if (prCommandPrompt.notNil, {
			prCommandPrompt.ambientParameters_(IdentityDictionary.new);
		});
	}

	fixedLoopLength {
		^prRollLength;
	}

	fixedLoopLength_ {
		|length|
		Validator.validateMethodParameterType(length, Integer, "length", "PianoRoll", "fixedLoopLength_", allowNil: true);
		if (prIsRecording, {
			"PianoRoll: length cannot be changed while recording.".warn;
			^this;
		});
		if (length.isNil, {
			if (prRollLength.notNil, {
				"PianoRoll: Unlimited cannot be restored after a length has been set.".warn;
			});
			^this;
		});
		if (length < 1, {
			Error(format("The length parameter provided to PianoRoll.fixedLoopLength_ must be an integer of at least 1. The value % was provided.", length)).throw;
		});
		this.prApplyRollLength(length);
		this.markDirty;
	}

	focusBackground {
		prBackgroundView.focus;
	}

	init {
		|parent,bounds,palette,sequencer,keyRouter,sequencerDocument,midiOut|
		var beatAtX;
		var contentLayoutView;
		var dragOrigin;
		var drawBorder;
		var drawFill;
		var drawNoteNumber;
		var drawOnset;
		var drawPointerBeat;
		var drawPreview;
		var noteNumberAtY;
		var placeDrawPreview;
		var scrollWheel;
		var selectionMoved = false;
		var selectionView;
		var zoomIndex = 3;
		var zoomLevels = [5, 10, 20, 40, 80, 160];
		var pianoRollHeight,pianoRollWidth;

		prKeyRouter = keyRouter;
		prPalette = palette;
		prSequencer = sequencer;
		prSequencerDocument = sequencerDocument;
		prUndoHistory = UndoHistory.new;
		prChoiceTree = PianoRollChoiceTree({ |note| note.duplicate });
		prSidebar = PianoRollSidebar(prPalette);

		prView = View(parent, bounds);
		this.view = prView;

		contentLayoutView = View(prView, if (bounds.notNil, { bounds.moveTo(0, 0) }, { prView.bounds.moveTo(0, 0) }));
		prView.onResize_({
			contentLayoutView.bounds = prView.bounds.moveTo(0, 0);
		});

		prCommandPrompt = CommandPrompt(
			parent: nil,
			bounds: nil,
			commands: [
				AmpCommand.new,
				DeleteCommand.new,
				LeftCommand.new,
				LegatoCommand.new,
				MidinoteCommand.new,
				NudgeCommand.new,
				PartCommand.new,
				RightCommand.new,
				SetCommand([AmpCommand.new, LegatoCommand.new, MidinoteCommand.new, PartCommand.new]),
				SnapCommand.new,
				TransposeCommand.new,
				ChoiceCommand(prChoiceTree, { this.prRefreshScore })
			],
			palette: prPalette,
			ambientParameters: (
				selectedNotes: { this.selectedNotes },
				allNotes: { prRecordedNotes },
				loopStart: { if (prLoopMarkers.isLoopDefined, { prLoopMarkers.loopStart }, { nil }) },
				loopEnd: { if (prLoopMarkers.isLoopDefined, { prLoopMarkers.loopEnd }, { nil }) },
				start: { if (prTimeline.isNil, { nil }, { prTimeline.selectionStart }) },
				end: { if (prTimeline.isNil, { nil }, { prTimeline.selectionEnd }) },
				root: { prChoiceTree.root }
			),
			overlayParent: prView,
			onExecute: { this.prRefreshSidebar },
			commandRunner: { |command, args| this.prExecuteCommand(command, args) }
		);

		contentLayoutView.layout = VLayout(
			prCommandPrompt.view,
			[
				HLayout(
					[prScrollView = ScrollView(), s: 1],
					prSidebar.view
				),
				s: 1
			],
			this.prMakeTransportStrip
		).margins_(0).spacing_(4);

		prScrollView.background_(prPalette.extreme2);
		// QtCollider delivers mouseWheelAction only for a spontaneous event on the view under the pointer, not for a wheel that bubbles to the ScrollView. Shift+wheel would otherwise be Qt's vertical page step.
		scrollWheel = {
			|view, x, y, modifiers, xDelta, yDelta|
			var canvasX, handled, newIndex, newScale, oldScale, origin, viewportOffset;
			handled = nil;
			if (modifiers.isCtrl, {
				handled = true;
				if (yDelta > 0, {
					newIndex = (zoomIndex + 1).min(zoomLevels.size - 1);
				}, {
					if (yDelta < 0, {
						newIndex = (zoomIndex - 1).max(0);
					}, {
						newIndex = zoomIndex;
					});
				});
				if (newIndex != zoomIndex, {
					origin = prScrollView.visibleOrigin;
					oldScale = prNoteViewScale[\horizontal];
					newScale = zoomLevels[newIndex];
					if (view === prScrollView, {
						canvasX = origin.x + x;
					}, {
						canvasX = view.bounds.left + x;
					});
					viewportOffset = canvasX - origin.x;
					zoomIndex = newIndex;
					prNoteViewScale[\horizontal] = newScale;
					prPianoRollWidth = prBeatCount * newScale;
					prBackgroundView.bounds = Rect(0, 0, prPianoRollWidth, prPianoRollHeight);
					prBeatLineViews.do({
						|line, index|
						line.bounds = Rect(index * newScale, 0, 1, prBackgroundView.bounds.height);
					});
					prRecordedNotes.do({ |note| note.refreshView });
					if (selectionView.visible, {
						selectionView.bounds = Rect(
							selectionView.bounds.left * newScale / oldScale,
							selectionView.bounds.top,
							selectionView.bounds.width * newScale / oldScale,
							selectionView.bounds.height
						);
					});
					if (drawOnset.notNil, {
						placeDrawPreview.value(drawPointerBeat);
					});
					prLoopMarkers.horizontalScale_(newScale);
					prTimeline.horizontalScale_(newScale, prPianoRollWidth - 4);
					prScrollView.visibleOrigin = ((canvasX / oldScale * newScale) - viewportOffset) @ origin.y;
				});
			}, {
				if (modifiers.isShift, {
					origin = prScrollView.visibleOrigin;
					prScrollView.visibleOrigin = (origin.x - yDelta) @ origin.y;
					handled = true;
				});
			});
			handled;
		};
		prScrollView.mouseWheelAction_(scrollWheel);
		prOpenNotes = Array.new;
		prOpenNoteElapsed = IdentityDictionary.new;
		prRecordedNotes = Array.newClear;

		prNoteViewScale = Dictionary.with(*[\horizontal -> 40, \vertical -> 10]);
		prPianoRollHeight = (128 + 10) * prNoteViewScale[\vertical];
		prPianoRollWidth = prBeatCount * prNoteViewScale[\horizontal];

		Setup.midi;
		Setup.server;

		prRealTimePlayer = RealTimePlayer(midiOut: midiOut ? Setup.midi, sequencer: prSequencer).onPlayheadMove_({
			|newPosition|
			prReportedPlayhead = newPosition;
			prReportedPlayheadElapsedTime = Main.elapsedTime;
			AppClock.sched(0.0, {
				if (prClosed.not and: { prLoopMarkers.notNil }, {
					prLoopMarkers.playheadTime_(newPosition,snap:false);
				});
			});
		});

		prNoteSelectFunc = {
			|view, note|
			this.prPaintNote(note, view);
			this.prRefreshSidebar;
		};
		prNoteDeleteFunc = {
			|note|
			this.prDeleteNote(note);
		};
		prNoteDeselectFunc = {
			|view, note|
			this.prPaintNote(note, view);
			this.prRefreshSidebar;
		};

		prBackgroundView = UserView(prScrollView, Rect(0, 0, prPianoRollWidth, prPianoRollHeight)).background_(prPalette.extreme1).mouseWheelAction_(scrollWheel);
		selectionView = BorderView(prBackgroundView, Rect(10, 10, 10, 10)).background_(Color.clear).borderColour_(prPalette.colour1).borderWidth_(2).acceptsMouse_(false).visible_(false);
		drawFill = prPalette.colour1.copy;
		drawFill.alpha = 100.linlin(0, 127, 0, 1);
		drawBorder = prPalette.colour1.copy;
		drawBorder.alpha = 1;
		drawPreview = BorderView(prBackgroundView, Rect(0, 0, 0, prNoteViewScale[\vertical])).background_(drawFill).borderColour_(drawBorder).borderWidth_(2).acceptsMouse_(false).visible_(false);
		beatAtX = { |pixelX|
			(pixelX / prNoteViewScale[\horizontal]).clip(0, prBeatCount);
		};
		noteNumberAtY = { |pixelY|
			var raw, vertical;
			vertical = prNoteViewScale[\vertical];
			raw = 127 - ((pixelY - (5 * vertical)) / vertical).floor;
			raw.clip(0, 127).asInteger;
		};
		placeDrawPreview = { |endBeat|
			var horizontal, left, top, vertical, width;
			if (endBeat > drawOnset, {
				horizontal = prNoteViewScale[\horizontal];
				vertical = prNoteViewScale[\vertical];
				left = drawOnset * horizontal;
				width = (endBeat - drawOnset) * horizontal;
				top = ((127 - drawNoteNumber) * vertical) + (5 * vertical);
				drawPreview.bounds = Rect(left, top, width, vertical);
				drawPreview.visible_(true);
				drawPreview.front;
			}, {
				drawPreview.visible_(false);
			});
		};
		prBackgroundView
		.keyDownAction_({
			|view, char, modifiers, unicode, keycode, key|
			prActiveModifierKeys = modifiers;
			prKeyRouter.keyDownReturnValue(char, modifiers, unicode, keycode, key);
		})
		.keyUpAction_({
			|view, char, modifiers, unicode, keycode, key|
			prActiveModifierKeys = modifiers;
			prKeyRouter.keyUpReturnValue(char, modifiers, unicode, keycode, key);
		})
		.mouseDownAction_({
			|view, x, y, modifiers, buttonNumber, clickCount|
			if ((buttonNumber == 0) && { clickCount == 1 }, {
				if (modifiers.isShift, {
					drawOnset = beatAtX.value(x);
					drawNoteNumber = noteNumberAtY.value(y);
					drawPointerBeat = drawOnset;
					drawPreview.visible_(false);
				}, {
					dragOrigin = x @ y;
					selectionMoved = false;
					if (modifiers.isCtrl.not, {
						prRecordedNotes.do({ |recordedNote| recordedNote.deselect });
						this.prRefreshSidebar;
					});
				});
			});
			nil;
		})
		.mouseMoveAction_({
			|view, x, y, modifiers|
			var height, left, top, width;
			if (drawOnset.notNil, {
				drawPointerBeat = beatAtX.value(x);
				placeDrawPreview.value(drawPointerBeat);
			}, {
				if (dragOrigin.notNil && { (x != dragOrigin.x) || { y != dragOrigin.y } }, {
					selectionMoved = true;
					if (dragOrigin.x < x, {
						left = dragOrigin.x;
						width = x - dragOrigin.x;
					}, {
						left = x;
						width = dragOrigin.x - x;
					});
					if (dragOrigin.y < y, {
						top = dragOrigin.y;
						height = y - dragOrigin.y;
					}, {
						top = y;
						height = dragOrigin.y - y;
					});
					selectionView.bounds = Rect(left, top, width, height);
					selectionView.visible_(true);
				});
			});
			nil;
		})
		.mouseUpAction_({
			|view, x, y, modifiers, buttonNumber|
			var endBeat, pianoRollNote;
			if (drawOnset.notNil && { buttonNumber == 0 }, {
				endBeat = beatAtX.value(x);
				drawPreview.visible_(false);
				if (endBeat > drawOnset, {
					pianoRollNote = PianoRollNote(
						drawOnset,
						drawNoteNumber,
						100,
						viewFunc: prDrawNote,
						selectFunc: prNoteSelectFunc,
						deselectFunc: prNoteDeselectFunc,
						paintFunc: { |view| this.prPaintNote(pianoRollNote, view) },
						moveFunc: { |view, startTime, stopTime| view.bounds_(Rect(startTime * prNoteViewScale[\horizontal], view.bounds.top, (stopTime - startTime) * prNoteViewScale[\horizontal], view.bounds.height)) },
						deleteFunc: prNoteDeleteFunc,
						insertFunc: { |note| this.prInsertNote(note) }
					);
					pianoRollNote.stop(endBeat.asFloat);
					this.prExecuteCommand(AddCommand.new, (note: pianoRollNote));
				});
				drawOnset = nil;
				drawNoteNumber = nil;
				drawPointerBeat = nil;
			}, {
				if (dragOrigin.notNil && { buttonNumber == 0 }, {
					if (selectionMoved, {
						selectionView.visible_(false);
						prRecordedNotes.do({ |recordedNote|
							if (prChoiceTree.isShowingNote(recordedNote), {
								recordedNote.selectIfEnclosed(selectionView, modifiers.isCtrl);
							});
						});
						this.prRefreshSidebar;
					});
					dragOrigin = nil;
					selectionMoved = false;
				});
			});
			nil;
		});

		prBeatLineViews = Array.new;
		prBeatCount.do({
			|index|
			prBeatLineViews = prBeatLineViews.add(
				View(prBackgroundView, Rect(index * prNoteViewScale[\horizontal], 0, 1, prBackgroundView.bounds.height)).background_(prPalette.colour1.multiply(0.5)).acceptsMouse_(false)
			);
		});

		prDrawNote = {
			|pianoRollNote|
			var dragDuration, dragMoved = false, dragNoteNumber, dragOrigin, dragOriginBounds, dragStartTime, noteView, snappedDrag;
			snappedDrag = {
				|dx, dy|
				var horizontalScale, newNote, newStart, rawStart, rowDelta, verticalScale;
				horizontalScale = prNoteViewScale[\horizontal];
				verticalScale = prNoteViewScale[\vertical];
				rawStart = dragStartTime + (dx / horizontalScale);
				newStart = ((rawStart / 0.25).round * 0.25).max(0);
				rowDelta = (dy / verticalScale).round;
				newNote = (dragNoteNumber - rowDelta).clip(0, 127).asInteger;
				(
					left: newStart * horizontalScale,
					top: dragOriginBounds.top - ((newNote - dragNoteNumber) * verticalScale),
					width: dragDuration * horizontalScale,
					height: dragOriginBounds.height,
					startTime: newStart,
					noteNumber: newNote
				)
			};
			noteView = BorderView(prBackgroundView, Rect(pianoRollNote.startTime * prNoteViewScale[\horizontal], (127 - pianoRollNote.noteNumber) * prNoteViewScale[\vertical] + (prNoteViewScale[\vertical] * 5), (pianoRollNote.stopTime - pianoRollNote.startTime) * prNoteViewScale[\horizontal], prNoteViewScale[\vertical]));
			this.prPaintNote(pianoRollNote, noteView);
			noteView.mouseWheelAction_(scrollWheel)
			.mouseDownAction_({
				|view, x, y, modifiers, buttonNumber, clickCount|
				if (buttonNumber == 0, {
					if (modifiers.isCtrl.not, {
						prRecordedNotes.do({
							|recordedNote|
							if ((recordedNote !== pianoRollNote) && { recordedNote.isSelected }, {
								recordedNote.deselect;
							});
						});
					});
					if (pianoRollNote.isSelected.not, {
						pianoRollNote.toggleSelect;
					});
					if ((clickCount == 1) && { modifiers.isCtrl.not }, {
						dragOrigin = (view.bounds.left + x) @ (view.bounds.top + y);
						dragOriginBounds = Rect(view.bounds.left, view.bounds.top, view.bounds.width, view.bounds.height);
						dragStartTime = pianoRollNote.startTime;
						dragDuration = pianoRollNote.stopTime - pianoRollNote.startTime;
						dragNoteNumber = pianoRollNote.noteNumber;
						dragMoved = false;
					});
				}, {
					if (buttonNumber == 1, {
						postln(format("Note number: %, velocity: %.", pianoRollNote.noteNumber, pianoRollNote.velocity));
					});
				});
				nil;
			})
			.mouseMoveAction_({
				|view, x, y, modifiers|
				var dx, dy, parentX, parentY, placed;
				if (dragOrigin.notNil, {
					parentX = view.bounds.left + x;
					parentY = view.bounds.top + y;
					dx = parentX - dragOrigin.x;
					dy = parentY - dragOrigin.y;
					if (dragMoved.not && { ((dx * dx) + (dy * dy)) > 9 }, {
						dragMoved = true;
					});
					if (dragMoved, {
						placed = snappedDrag.value(dx, dy);
						view.bounds = Rect(placed.left, placed.top, placed.width, placed.height);
					});
				});
				nil;
			})
			.mouseUpAction_({
				|view, x, y, modifiers, buttonNumber|
				var dx, dy, parentX, parentY, placed;
				if (dragOrigin.notNil && { buttonNumber == 0 }, {
					if (dragMoved, {
						parentX = view.bounds.left + x;
						parentY = view.bounds.top + y;
						dx = parentX - dragOrigin.x;
						dy = parentY - dragOrigin.y;
						placed = snappedDrag.value(dx, dy);
						view.bounds = dragOriginBounds;
						this.prExecuteCommand(DragCommand.new, (
							note: pianoRollNote,
							startTime: placed.startTime,
							noteNumber: placed.noteNumber
						));
						this.prApplyNoteEdits;
					});
					dragOrigin = nil;
					dragMoved = false;
				});
				nil;
			});
			noteView
		};

		prLoopMarkers = PianoRollLoopMarkers(prBackgroundView, prNoteViewScale[\horizontal], prPianoRollHeight, prPalette, prPianoRollWidth / prNoteViewScale[\horizontal])
			.onLoopStartMove_({|newPosition| prRealTimePlayer.loopStart_(newPosition); this.prRefreshSidebar; this.markDirty; })
			.onLoopEndMove_({|newPosition| prRealTimePlayer.loopEnd_(newPosition); this.prRefreshSidebar; this.markDirty; });
		prTimeline = PianoRollTimeline(prScrollView, prPianoRollWidth - 4, prPalette, prNoteViewScale[\horizontal], { |beat|
			prLoopMarkers.playheadTime_(beat);
			prRealTimePlayer.playheadTime_(prLoopMarkers.playheadTime);
		}, { |beat|
			prLoopMarkers.loopEnd_(this.prClampMarkerBeat(beat));
			this.markDirty;
		}, { |beat|
			prLoopMarkers.loopStart_(this.prClampMarkerBeat(beat));
			this.markDirty;
		});
		prTimeline.view.mouseWheelAction_(scrollWheel);
		this.prRefreshSidebar;
	}

	loadPattern {
		|pattern, midiChannel, id|
		var channel, channels, length;
		Validator.validateMethodParameterType(pattern, PianoRollPattern, "pattern", "PianoRoll", "loadPattern");
		Validator.validateMethodParameterType(midiChannel, SimpleNumber, "midiChannel", "PianoRoll", "loadPattern", allowNil: true);
		Validator.validateMethodParameterType(id, Symbol, "id", "PianoRoll", "loadPattern", allowNil: true);
		if (this.class.durationIsLoadable(pattern.duration).not, {
			"This pattern does not last a whole number of beats, so it can't be opened in the piano roll.".warn;
			^false;
		});
		channel = midiChannel;
		channels = pattern.notes.collect({
			|note|
			var keys;
			keys = note[\eventKeys];
			if (keys.isNil, { nil }, { keys[\chan] });
		});
		if (channels.size > 0 and: {
			channels.every({ |chan| chan.isKindOf(SimpleNumber) and: { chan == channels[0] } })
		}, {
			channel = channels[0];
		});
		if (channel.notNil, {
			prRealTimePlayer.midiChannel_(channel);
			this.prBindSynthFromChannel(channel);
		});
		if (id.notNil, {
			prSequenceName = id.asString;
		});
		if (pattern.structure.notNil, {
			this.prInstallStructure(pattern.structure, 0, prChoiceTree.root, id);
		}, {
			pattern.notes.do({
				|note|
				this.prPlaceLoadedNote(note, 0);
			});
		});
		length = pattern.duration.round.asInteger;
		this.prApplyRollLength(length);
		this.prRefreshScore;
		this.prUpdateLoopControls;
		this.prRefreshSidebar;
		this.markClean;
		^true;
	}

	*durationIsLoadable {
		|duration|
		if (SequenceLengthControl.isIntegerBeats(duration).not, { ^false });
		^(duration.round.asInteger >= 1);
	}

	*new {
		|parent,bounds,palette,sequencer,keyRouter,sequencerDocument,midiOut|
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "PianoRoll", "new");
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "PianoRoll", "new");
		Validator.validateMethodParameterType(keyRouter, SequencerKeyRouter, "keyRouter", "PianoRoll", "new");
		Validator.validateMethodParameterType(sequencerDocument, SequencerDocument, "sequencerDocument", "PianoRoll", "new", allowNil: true);
		Validator.validateMethodParameterType(midiOut, [MIDIOut, NotifyingMidiOut, SetupTestMidiOut], "midiOut", "PianoRoll", "new", allowNil: true);
		^super.new.init(parent,bounds,palette,sequencer,keyRouter,sequencerDocument,midiOut);
	}

	playLoop {
		if (this.prApplyLoopLengthField.not, { ^false });
		if (this.prVisibleNotes.size > 0,{
			prLoopMarkers.playheadVisible_(true);
			prRealTimePlayer.play(
				startNow: true,
				syncTo: prSyncTo
			);
			^true;
		});

		warn("There is no sequence to play yet.");
		^false;
	}

	prApplyLoopLengthField {
		if (prLengthControl.isNil, { ^true });
		^(prLengthControl.commit);
	}

	prApplyRollLength {
		|length|
		prRollLength = length;
		this.prSetBeatCount(length);
		this.prClampMarkersToLength;
		if (prLengthControl.notNil, {
			prLengthControl.length_(length);
		});
		this.prRefreshSidebar;
		this.prUpdateLoopControls;
	}

	prClampMarkerBeat {
		|beat|
		if (prRollLength.isNil, { ^beat });
		^(beat.clip(0, prRollLength));
	}

	prClampMarkersToLength {
		var end, start, startOutside;
		if (prRollLength.isNil, { ^this });
		if (prLoopMarkers.isLoopDefined.not, {
			prLoopMarkers.setExactLoop(0, prRollLength);
			prRealTimePlayer.loopStart_(0);
			prRealTimePlayer.loopEnd_(prRollLength);
			prRealTimePlayer.playheadTime_(0);
			^this;
		});
		start = prLoopMarkers.loopStart;
		end = prLoopMarkers.loopEnd;
		startOutside = (start < 0) or: { start >= prRollLength };
		if (startOutside, {
			prLoopMarkers.setExactLoop(0, prRollLength);
			prRealTimePlayer.loopStart_(0);
			prRealTimePlayer.loopEnd_(prRollLength);
			prRealTimePlayer.playheadTime_(0);
			^this;
		});
		if (end > prRollLength, {
			prLoopMarkers.loopEnd_(prRollLength);
			prRealTimePlayer.loopEnd_(prRollLength);
		});
	}

	prApplyNoteEdits {
		this.prRefreshScore;
	}

	prBeginRecordingTake {
		|startedPlayback = false|
		prRecordingWraps = prLoopMarkers.isLoopDefined;
		if (prRecordingWraps and: { prRealTimePlayer.isPlaying }, {
			prRecordingTakeBeat = this.prHeardClockBeats;
			prRecordingOriginPlayhead = this.prHeardLoopPlayhead(startedPlayback);
		}, {
			prRecordingTakeBeat = prRecordingClock.beats;
			if (prRecordingWraps, {
				prRecordingOriginPlayhead = prLoopMarkers.loopStart;
			}, {
				prRecordingOriginPlayhead = prFreshRecordingBeat;
			});
		});
		prOpenNotes = Array.new;
		prOpenNoteElapsed = IdentityDictionary.new;
		prRecordingNow = {
			var elapsed;
			elapsed = this.prRecordingElapsed;
			if (prRecordingWraps, {
				prLoopMarkers.loopStart + ((prRecordingOriginPlayhead - prLoopMarkers.loopStart) + elapsed).mod(prLoopMarkers.loopLength)
			}, {
				prFreshRecordingBeat + elapsed
			});
		};
		AppClock.sched(0.0, {
			if (prRecordingNow.notNil, {
				this.prRefreshPlayheadVisibility;
				prLoopMarkers.playheadTime_(prRecordingNow.value, snap: false);
			});
			nil
		});
		prRecordingClock.sched(0, {
			var canvasBeat;
			if (prIsRecording.not or: { prRecordingNow.isNil }, {
				nil
			}, {
				canvasBeat = prRecordingNow.value;
				AppClock.sched(0.0, {
					this.prExtendCanvasForRecording(canvasBeat);
					if (prRealTimePlayer.isPlaying.not, {
						prLoopMarkers.playheadTime_(canvasBeat, snap: false);
					});
					nil
				});
				prRecordingTrackBeats
			});
		});
	}

	prBeginWaitingRecordingTake {
		var startedPlayback;
		startedPlayback = false;
		if (prIsRecording.not, { ^this });
		if (prLoopMarkers.isLoopDefined and: { prRealTimePlayer.isPlaying.not }, {
			startedPlayback = this.prStartLoopForRecording;
		});
		this.prBeginRecordingTake(startedPlayback);
	}

	prColourForPart {
		|partNumber|
		var colours;
		colours = [
			prPalette.colour1,
			prPalette.colour2,
			prPalette.colour3,
			prPalette.colour4,
			prPalette.colour5
		];
		^(colours[(partNumber - 1).wrap(0, 4)]);
	}

	prDeleteNote {
		|note|
		prChoiceTree.removeNote(note);
		if (prRecordedNotes.includes(note), {
			prRecordedNotes.remove(note);
			this.prApplyNoteEdits;
			this.prUpdateLoopControls;
		});
	}

	prEnsureBeats {
		|beats|
		var needed, scale;
		if (prClosed, { ^this });
		needed = beats.ceil.asInteger.max(prBeatCount);
		if (needed == prBeatCount, { ^this });
		scale = prNoteViewScale[\horizontal];
		(prBeatCount .. (needed - 1)).do({
			|index|
			prBeatLineViews = prBeatLineViews.add(
				View(prBackgroundView, Rect(index * scale, 0, 1, prBackgroundView.bounds.height)).background_(prPalette.colour1.multiply(0.5)).acceptsMouse_(false)
			);
		});
		prBeatCount = needed;
		prPianoRollWidth = prBeatCount * scale;
		prBackgroundView.bounds = Rect(0, 0, prPianoRollWidth, prPianoRollHeight);
		prTimeline.prExtendWidth(prPianoRollWidth - 4);
	}

	prSetBeatCount {
		|needed|
		var line, scale;
		if (prClosed, { ^this });
		needed = needed.asInteger.max(1);
		if (needed > prBeatCount, {
			this.prEnsureBeats(needed);
			^this;
		});
		if (needed == prBeatCount, { ^this });
		scale = prNoteViewScale[\horizontal];
		while {
			prBeatLineViews.size > needed
		} {
			line = prBeatLineViews.pop;
			if (line.notNil, { line.remove });
		};
		prBeatCount = needed;
		prPianoRollWidth = prBeatCount * scale;
		prBackgroundView.bounds = Rect(0, 0, prPianoRollWidth, prPianoRollHeight);
		if (prTimeline.notNil, {
			prTimeline.horizontalScale_(scale, prPianoRollWidth - 4);
		});
		if (prLoopMarkers.notNil, {
			prLoopMarkers.horizontalScale_(scale);
		});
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
		prChoiceTree.rehomeVisible;
		this.prRefreshScore;
		this.markDirty;
	}

	prExtendCanvasForRecording {
		|now|
		var chunks, needed, shortfall;
		if (prClosed, { ^this });
		if (now.isNil, { ^this });
		if (prRollLength.notNil, { ^this });
		needed = (now + prRecordingLookaheadBeats).ceil.asInteger;
		if (needed <= prBeatCount, { ^this });
		shortfall = needed - prBeatCount;
		chunks = (shortfall / prRecordingGrowBeats).ceil.asInteger;
		this.prEnsureBeats(prBeatCount + (chunks * prRecordingGrowBeats));
	}

	prFillForNote {
		|note, colour|
		var amp, fill;
		amp = note.event[\amp];
		if (amp.isNil, {
			amp = note.velocity.linlin(0, 127, 0, 1);
		});
		fill = colour.copy;
		fill.alpha = amp;
		^fill;
	}

	prHeardClockBeats {
		if (prRecordingClock.isNil, { ^0 });
		^(prRecordingClock.beats - this.prLatencyBeats);
	}

	prHeardLoopPlayhead {
		|startedPlayback = false|
		var origin;
		origin = prReportedPlayhead ? prRealTimePlayer.playheadTime;
		if (startedPlayback, {
			origin = origin - this.prLatencyBeats;
		}, {
			if (prReportedPlayheadElapsedTime.notNil, {
				origin = origin + ((Main.elapsedTime - prReportedPlayheadElapsedTime) * prRecordingClock.tempo);
			});
		});
		^(this.prWrapLoopBeat(origin));
	}

	prInsertNote {
		|note|
		if (prClosed, { ^this });
		if (prChoiceTree.owns(note).not, {
			prChoiceTree.placeNew(note);
		});
		if (prRecordedNotes.includes(note).not, {
			prRecordedNotes = prRecordedNotes.add(note);
			AppClock.sched(0.0, {
				this.prApplyNoteEdits;
				this.prUpdateLoopControls;
			});
		});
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

	prLatencyBeats {
		if (prRecordingClock.isNil, { ^0 });
		^(Server.default.latency * prRecordingClock.tempo);
	}

	prMakeTransportStrip {
		var renderButton, startRecordingButton;
		renderButton = {
			|text, width = 100|
			var size;
			size = width@50;
			EnhancedButton().background_(prPalette.colour3).borderRadius_(3).borderWidth_(2).minSize_(size).maxSize_(size).font_(Font(size: 16)).string_(text).stringColor_(prPalette.colour5).align_(\center).mouseEnterBorderColour_(prPalette.extreme2).mouseEnterStringColour_(prPalette.extreme2).mouseDownBackgroundColour_(prPalette.colour2);
		};
		startRecordingButton = renderButton.value("Start recording", 150);
		startRecordingButton.mouseUpAction_({
			if (startRecordingButton.string == "Start recording", {
				if (this.prApplyLoopLengthField, {
					startRecordingButton.string_("Stop recording");
					this.startRecording;
				});
			}, {
				startRecordingButton.string_("Start recording");
				this.stopRecording;
			});
		});
		prPlayLoopButton = renderButton.value("Play loop", 150);
		prPlayLoopButton.mouseUpAction_({
			if (prPlayLoopButton.string == "Play loop", {
				if (this.prApplyLoopLengthField and: { this.playLoop }, {
					prPlayLoopButton.string_("Stop loop");
				});
			}, {
				prPlayLoopButton.string_("Play loop");
				this.stopLoop;
			});
		});
		prSyncLabel = StaticText().string_("Sync to").stringColor_(prPalette.colour5).align_(\center).font_(Font(size: 16)).minWidth_(80);
		prSyncMenu = PopUpMenu()
			.items_((1..16).collect({ |number| number.asString }))
			.value_(prSyncTo - 1)
			.font_(Font(size: 16))
			.minWidth_(70)
			.action_({ |menu|
				this.syncTo_(menu.item.asInteger);
			});
		prLengthControl = SequenceLengthControl(prPalette, allowUnlimited: true);
		prLengthControl.onLengthChange_({
			|length|
			this.prApplyRollLength(length);
			this.markDirty;
		});
		this.prUpdateLoopControls;
		^View().background_(prPalette.colour4).minHeight_(70).maxHeight_(70).layout_(
			HLayout(
				startRecordingButton,
				prPlayLoopButton,
				prSyncLabel,
				prSyncMenu,
				[nil, s: 1],
				prLengthControl.view
			).margins_(10).spacing_(10)
		);
	}

	prPaintNote {
		|note, view|
		var border, colour;
		colour = this.prColourForPart(note.partNumber);
		view.background_(this.prFillForNote(note, colour));
		if (note.isSelected, {
			border = prPalette.extreme2;
		}, {
			border = colour.copy;
			border.alpha = 1;
		});
		view.borderColour_(border);
		view.borderWidth_(2);
	}

	prPlaceLoadedNote {
		|note, margin, option|
		var pianoRollNote, start, stop;
		start = note[\startTime] + margin;
		stop = note[\stopTime] + margin;
		pianoRollNote = PianoRollNote(start, note[\noteNumber], note[\velocity],
			viewFunc: prDrawNote,
			selectFunc: prNoteSelectFunc,
			deselectFunc: prNoteDeselectFunc,
			paintFunc: { |view| this.prPaintNote(pianoRollNote, view) },
			moveFunc: { |view, startTime, stopTime| view.bounds_(Rect(startTime * prNoteViewScale[\horizontal], view.bounds.top, (stopTime - startTime) * prNoteViewScale[\horizontal], view.bounds.height)) },
			deleteFunc: prNoteDeleteFunc,
			insertFunc: { |inserted| this.prInsertNote(inserted) }
		);
		pianoRollNote.assignPart(note[\partNumber]);
		pianoRollNote.event[\amp] = note[\amp];
		pianoRollNote.event[\legato] = note[\legato];
		if (note[\eventKeys].notNil, {
			note[\eventKeys].keysValuesDo({
				|key, value|
				pianoRollNote.event[key] = value;
			});
		});
		pianoRollNote.stop(stop.asFloat);
		option = option ? prChoiceTree.root;
		option.addNote(pianoRollNote);
		pianoRollNote.insert;
		^pianoRollNote;
	}

	prRecordingElapsed {
		var elapsed;
		if (prRecordingClock.isNil or: { prRecordingTakeBeat.isNil }, { ^0 });
		elapsed = this.prHeardClockBeats - prRecordingTakeBeat;
		^elapsed.max(0);
	}

	prRefreshChoiceMenus {
		var rows;
		if (prTimeline.isNil, { ^this });
		rows = prChoiceTree.visibleRows.collect({
			|row|
			row.collect({
				|choice|
				(
					startBeat: choice.start,
					endBeat: choice.end,
					count: choice.options.size,
					index: choice.showingIndex,
					action: {
						|index|
						choice.showingIndex_(index);
						this.markDirty;
						AppClock.sched(0, { this.prRefreshScore; nil });
					},
					clickAction: { this.prSelectChoiceSource(choice) }
				)
			})
		});
		prTimeline.choiceRows_(rows);
	}

	prRefreshPlayheadVisibility {
		var visible;
		if (prClosed, { ^this });
		if (prLoopMarkers.isNil, { ^this });
		visible = prRecordingNow.notNil;
		if (visible.not and: { prRealTimePlayer.notNil }, {
			visible = prRealTimePlayer.isPlaying;
		});
		prLoopMarkers.playheadVisible_(visible);
	}

	prRefreshScore {
		var visible;
		if (prClosed, { ^this });
		prChoiceTree.allNotes.do({
			|note|
			if (prRecordedNotes.includes(note).not, {
				prRecordedNotes = prRecordedNotes.add(note);
			});
			note.insert;
		});
		visible = this.prVisibleNotes;
		prRecordedNotes.do({
			|note|
			note.shown_(visible.includes(note));
		});
		prRealTimePlayer.sequence_(visible.collect({ |note| note.playableNote }));
		this.prRefreshChoiceMenus;
		this.prRefreshSidebar;
	}

	prRefreshSidebar {
		var loopLength, note, selected;
		if (prClosed, { ^this });
		if (prSidebar.notNil, {
			selected = this.prSelectedNotes;
			note = if (selected.size == 1, { selected[0] }, { nil });
			loopLength = if (prLoopMarkers.notNil, { prLoopMarkers.loopLength }, { nil });
			prSidebar.refresh(loopLength, note);
		});
	}

	prSelectChoiceSource {
		|choice|
		var source;
		source = choice.source;
		if (prSequencerDocument.isNil or: { source.isNil }, { ^this });
		prSequencerDocument.selectChoice(source[\id], source[\index], source[\count]);
	}

	prSelectedNotes {
		^prRecordedNotes.select({|note| note.isSelected});
	}

	prStartLoopForRecording {
		prLoopMarkers.playheadTime_(prLoopMarkers.loopStart, snap: false);
		prRealTimePlayer.playheadTime_(prLoopMarkers.loopStart);
		prLoopMarkers.playheadVisible_(true);
		prRealTimePlayer.play(startNow: true);
		^true;
	}

	prStructureEnd {
		|node, origin|
		var latest;
		latest = origin;
		if (node[\kind] == \choice, {
			node[\options].do({
				|optionNode|
				latest = max(latest, this.prStructureEnd(optionNode, origin));
			});
			^latest;
		});
		node[\notes].do({
			|note|
			latest = max(latest, origin + note[\stopTime]);
		});
		node[\children].do({
			|child|
			latest = max(latest, this.prStructureEnd(child[\choice], origin + child[\at]));
		});
		^latest;
	}

	prUpdateLoopControls {
		var show;
		if (prClosed, { ^this });
		if (prPlayLoopButton.isNil, { ^this });
		show = prIsRecording.not && { prRecordedNotes.notNil && { prRecordedNotes.size > 0 } };
		prPlayLoopButton.visible_(show);
		prSyncLabel.visible_(show);
		prSyncMenu.visible_(show);
		if (prRealTimePlayer.notNil and: { prRealTimePlayer.isPlaying }, {
			prPlayLoopButton.string_("Stop loop");
		}, {
			prPlayLoopButton.string_("Play loop");
		});
	}

	prVisibleNotes {
		if (prChoiceTree.isNil, { ^[] });
		^(prChoiceTree.visibleNotes);
	}

	prWrapLoopBeat {
		|beat|
		var loopLength, loopStart;
		loopStart = prLoopMarkers.loopStart;
		loopLength = prLoopMarkers.loopLength;
		if (loopLength.isNil or: { loopLength <= 0 }, { ^beat });
		^(loopStart + (beat - loopStart).mod(loopLength));
	}

	receiveRecordingMidi {
		|msgType, velocity, noteNumber, chan|
		var activeNotesForThisNoteNumber, elapsed, now, onsetElapsed, pianoRollNote, stopTime;
		if (prClosed, {
			^this;
		});
		if (prIsRecording.not, {
			^this;
		});
		if (prRecordingNow.isNil, {
			^this;
		});
		if (this.prAcceptRecordingChannel(msgType, chan).not, {
			^this;
		});
		now = prRecordingNow.value;
		elapsed = this.prRecordingElapsed;
		if (msgType == \noteOn, {
			pianoRollNote = PianoRollNote(now, noteNumber, velocity,
				viewFunc: prDrawNote,
				selectFunc: prNoteSelectFunc,
				deselectFunc: prNoteDeselectFunc,
				paintFunc: { |view| this.prPaintNote(pianoRollNote, view) },
				moveFunc: { |view, startTime, stopTime| view.bounds_(Rect(startTime * prNoteViewScale[\horizontal], view.bounds.top, (stopTime - startTime) * prNoteViewScale[\horizontal], view.bounds.height)) },
				deleteFunc: prNoteDeleteFunc,
				insertFunc: { |note| this.prInsertNote(note) }
			);
			prOpenNotes = prOpenNotes.add(pianoRollNote);
			prOpenNoteElapsed[pianoRollNote] = elapsed;
			AppClock.sched(0.0, {
				this.prExtendCanvasForRecording(now);
				nil
			});
		}, {
			activeNotesForThisNoteNumber = prOpenNotes.select({ |note| (note.noteNumber == noteNumber) && { note.stopTime.isNil } });
			if (activeNotesForThisNoteNumber.size > 1, {
				Error(format("Something has gone really wrong here. There was more than one active note for note number %.", noteNumber)).throw;
			});
			if (activeNotesForThisNoteNumber.size == 1, {
				pianoRollNote = activeNotesForThisNoteNumber[0];
				prOpenNotes.remove(pianoRollNote);
				onsetElapsed = prOpenNoteElapsed[pianoRollNote];
				prOpenNoteElapsed.removeAt(pianoRollNote);
				if (onsetElapsed.isNil, {
					stopTime = now;
				}, {
					stopTime = pianoRollNote.startTime + (elapsed - onsetElapsed);
				});
				pianoRollNote.stop(stopTime.asFloat);
				AppClock.sched(0.0, {
					this.prExtendCanvasForRecording(stopTime);
					this.prExecuteCommand(AddCommand.new, (note: pianoRollNote));
					nil
				});
			});
		});
	}

	redo {
		prUndoHistory.redo;
		prChoiceTree.rehomeVisible;
		this.prRefreshScore;
		this.markDirty;
	}

	selectedNotes {
		^this.prSelectedNotes;
	}

	startRecording {
		var acquired, startBeat, startedPlayback;

		if (prIsRecording, { ^this });
		if (this.prApplyLoopLengthField.not, { ^this });
		prWarnedInvalidChannel = false;
		acquired = prSequencer.acquirePlaybackClock(this);
		prIsRecording = true;
		prRecordingClock = acquired.clock;
		prRecordingNow = nil;
		prRecordingTakeBeat = nil;
		prRecordingWraps = false;
		startedPlayback = false;

		Setup.server;
		this.changed(\isRecording, prIsRecording);
		this.prUpdateLoopControls;
		this.prRefreshPlayheadVisibility;

		if (prLoopMarkers.isLoopDefined and: { prRecordedNotes.size > 0 }, {
			if (prRealTimePlayer.isPlaying.not, {
				startedPlayback = this.playLoop;
			});
			this.prBeginRecordingTake(startedPlayback);
		}, {
			startBeat = prRecordingClock.nextTimeOnGrid(quant: 1);
			if (startBeat <= prRecordingClock.beats, {
				this.prBeginWaitingRecordingTake;
			}, {
				prRecordingClock.schedAbs(startBeat, {
					if (prIsRecording and: { prRecordingNow.isNil }, {
						this.prBeginWaitingRecordingTake;
					});
					nil
				});
			});
		});
	}

	stopLoop {
		if (prRealTimePlayer.isNil or: { prRealTimePlayer.isPlaying.not }, { ^this });
		prRealTimePlayer.stop({
			AppClock.sched(0.0, {
				this.prRefreshPlayheadVisibility;
				nil
			});
		});
	}

	stopRecording {
		var startTime = inf, stopTime = 0;
		if (prIsRecording.not, { ^this });
		if (prRecordingNow.notNil, {
			this.prExtendCanvasForRecording(prRecordingNow.value);
		});
		prOpenNotes = Array.new;
		prOpenNoteElapsed = IdentityDictionary.new;
		prIsRecording = false;
		this.changed(\isRecording, prIsRecording);
		if (prRecordedNotes.size > 0, {
			if (prLoopMarkers.isLoopDefined, {
				prRealTimePlayer.sequence = this.prVisibleNotes.collect({ |note| note.playableNote });
			}, {
				prRecordedNotes.do({
					|recordedNote|
					if (recordedNote.startTime.trunc < startTime, {
						startTime = recordedNote.startTime.trunc;
					});
					if (recordedNote.stopTime.notNil and: { recordedNote.stopTime.roundUp > stopTime }, {
						stopTime = recordedNote.stopTime.roundUp;
					});
				});
				if (startTime >= stopTime, {
					stopTime = startTime + 1;
				});
				prLoopMarkers.loopStart_(startTime);
				prLoopMarkers.playheadTime_(startTime);
				prLoopMarkers.loopEnd_(stopTime);
				prRealTimePlayer.loopStart_(startTime);
				prRealTimePlayer.loopEnd_(stopTime);
				prRealTimePlayer.playheadTime_(startTime);
				prRealTimePlayer.sequence = this.prVisibleNotes.collect({ |note| note.playableNote });
			});
			this.markDirty;
		}, {
			warn("Nothing has been recorded!");
			if (prRealTimePlayer.isPlaying, {
				this.stopLoop;
			});
		});
		prSequencer.releasePlaybackClock(this);
		prRecordingClock = nil;
		prRecordingNow = nil;
		prRecordingTakeBeat = nil;
		prRecordingOriginPlayhead = nil;
		prRecordingWraps = false;
		this.prRefreshPlayheadVisibility;
		this.prUpdateLoopControls;
	}

	syncTo {
		^prSyncTo;
	}

	syncTo_ {
		|newSyncTo|
		Validator.validateMethodParameterType(newSyncTo, Integer, "newSyncTo", "PianoRoll", "syncTo_");
		if (newSyncTo < 1 or: { newSyncTo > 16 }, {
			Error(format("The newSyncTo parameter provided to PianoRoll.syncTo_ must be an integer from 1 to 16. The value % was provided.", newSyncTo)).throw;
		});
		prSyncTo = newSyncTo;
	}

	undo {
		prUndoHistory.undo;
		prChoiceTree.rehomeVisible;
		this.prRefreshScore;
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

	isLoopDefined {
		if (prLoopMarkers.isNil, { ^false });
		^(prLoopMarkers.isLoopDefined);
	}

	loopEnd {
		if (this.isLoopDefined.not, { ^nil });
		^(prLoopMarkers.loopEnd);
	}

	loopStart {
		if (this.isLoopDefined.not, { ^nil });
		^(prLoopMarkers.loopStart);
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
		Validator.validateMethodParameterType(name, String, "name", "PianoRoll", "sequenceName_");
		if (name.size == 0, {
			Error("The name parameter provided to PianoRoll.sequenceName_ must not be empty.").throw;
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
		Validator.validateMethodParameterType(id, Symbol, "id", "PianoRoll", "synthId_", allowNil: true);
		prSynthId = id;
		if (id.notNil, {
			this.prApplySynthChannel(id);
		});
	}

	prAcceptRecordingChannel {
		|msgType, chan|
		var config;
		if (prSynthId.isNil, {
			if (msgType != \noteOn, {
				^false;
			});
			config = PatternWriter.matchingSynthesizerForChannel(chan);
			if (config.isNil, {
				this.prWarnInvalidChannel(chan);
				^false;
			});
			this.synthId_(config.id);
			^true;
		});
		config = Config.hardwareSynthesizers[prSynthId];
		if (config.notNil and: { config.midiChannels.size > 0 } and: { config.midiChannels[0] == chan }, {
			^true;
		});
		this.prWarnInvalidChannel(chan);
		^false;
	}

	prApplySynthChannel {
		|id|
		var config;
		if (Config.hasHardwareSynthesizer(id).not, {
			Error(format("PianoRoll.synthId_ found no hardware synthesizer named %.", id)).throw;
		});
		config = Config.hardwareSynthesizers[id];
		if (config.midiChannels.size > 0 and: { prRealTimePlayer.notNil }, {
			prRealTimePlayer.midiChannel_(config.midiChannels[0]);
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

	prWarnInvalidChannel {
		|chan|
		if (prWarnedInvalidChannel, { ^this });
		prWarnedInvalidChannel = true;
		format("PianoRoll: MIDI channel % does not match this roll's synthesizer, so the note was ignored.", chan).warn;
	}
}
