StepRoll : SCViewHolder {
	var prBackgroundView;
	var prBeatCount = 0;
	var prBeatLineViews;
	var prClosed = false;
	var prCompositionNotes;
	var prKeyRouter;
	var prMidiOut;
	var prNoteViewScale;
	var prNoteViews;
	var prPalette;
	var prPlayheadView;
	var prPlayer;
	var prRollHeight;
	var prRollWidth;
	var prScrollView;
	var prSnapMenu;
	var prSnapResolution = 4;
	var prStopButton;
	var prUpdatingSnapMenu = false;
	var prView;
	var prZoomIndex = 3;
	var prZoomLevels;
	var prJumpPoints;
	var prJumpViews;

	destroy {
		if (prClosed, { ^this });
		this.stop;
		prClosed = true;
		prCompositionNotes = nil;
		prNoteViews = Array.new;
	}

	focusBackground {
		if (prBackgroundView.notNil, {
			prBackgroundView.focus;
		});
	}

	init {
		|palette, keyRouter, midiOut|
		var contentLayoutView, scrollWheel;
		prPalette = palette;
		prKeyRouter = keyRouter;
		prMidiOut = midiOut;
		prZoomLevels = [5, 10, 20, 40, 80, 160];
		prNoteViews = Array.new;
		prBeatLineViews = Array.new;
		prJumpPoints = Array.new;
		prJumpViews = Array.new;
		prNoteViewScale = Dictionary.with(*[\horizontal -> 40, \vertical -> 10]);
		prRollHeight = (128 + 10) * prNoteViewScale[\vertical];
		prBeatCount = 0;
		prRollWidth = 64 * prNoteViewScale[\horizontal];
		prPlayer = StepByStepPlayer(prMidiOut);
		prView = View();
		this.view = prView;
		contentLayoutView = View(prView);
		prView.onResize_({
			contentLayoutView.bounds = prView.bounds.moveTo(0, 0);
		});
		contentLayoutView.layout = VLayout(
			[prScrollView = ScrollView(), s: 1],
			this.prMakeSnapStrip
		).margins_(0).spacing_(4);
		prScrollView.background_(prPalette.extreme2);
		scrollWheel = {
			|view, x, y, modifiers, xDelta, yDelta|
			var canvasX, handled, newIndex, newScale, oldScale, origin, viewportOffset;
			handled = nil;
			if (modifiers.isCtrl, {
				handled = true;
				if (yDelta > 0, {
					newIndex = (prZoomIndex + 1).min(prZoomLevels.size - 1);
				}, {
					if (yDelta < 0, {
						newIndex = (prZoomIndex - 1).max(0);
					}, {
						newIndex = prZoomIndex;
					});
				});
				if (newIndex != prZoomIndex, {
					origin = prScrollView.visibleOrigin;
					oldScale = prNoteViewScale[\horizontal];
					newScale = prZoomLevels[newIndex];
					if (view === prScrollView, {
						canvasX = origin.x + x;
					}, {
						canvasX = view.bounds.left + x;
					});
					viewportOffset = canvasX - origin.x;
					prZoomIndex = newIndex;
					this.prApplyHorizontalScale(newScale);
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
		prBackgroundView = UserView(prScrollView, Rect(0, 0, prRollWidth, prRollHeight))
			.background_(prPalette.extreme1)
			.mouseWheelAction_(scrollWheel)
			.keyDownAction_({
				|view, char, modifiers, unicode, keycode, key|
				prKeyRouter.keyDownReturnValue(char, modifiers, unicode, keycode, key);
			})
			.keyUpAction_({
				|view, char, modifiers, unicode, keycode, key|
				prKeyRouter.keyUpReturnValue(char, modifiers, unicode, keycode, key);
			})
			.mouseDownAction_({
				|view, x, y, modifiers, buttonNumber, clickCount|
				if (buttonNumber == 0, {
					this.prSeekAtX(x);
				});
				nil
			});
		this.prEnsureBeats(64);
		prPlayheadView = View(prBackgroundView, Rect(0, 0, 2, prRollHeight))
			.background_(prPalette.extreme2)
			.acceptsMouse_(false);
		^this;
	}

	load {
		|compositionNotes|
		Validator.validateMethodParameterType(compositionNotes, CompositionNotes, "compositionNotes", "StepRoll", "load");
		prCompositionNotes = compositionNotes;
		prJumpPoints = Array.new;
		this.prRefreshJumpPoints;
		prSnapResolution = 4;
		this.prSetSnapMenu(2);
		this.prApplySnap;
	}

	*new {
		|palette, keyRouter, midiOut|
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "StepRoll", "new");
		Validator.validateMethodParameterType(keyRouter, SequencerKeyRouter, "keyRouter", "StepRoll", "new");
		Validator.validateMethodParameterType(midiOut, [MIDIOut, NotifyingMidiOut, SetupTestMidiOut], "midiOut", "StepRoll", "new", allowNil: true);
		^super.new.init(palette, keyRouter, midiOut);
	}

	playheadTime {
		^prPlayer.playheadTime;
	}

	prApplyHorizontalScale {
		|newScale|
		prNoteViewScale[\horizontal] = newScale;
		prRollWidth = prBeatCount * newScale;
		prBackgroundView.bounds = Rect(0, 0, prRollWidth, prRollHeight);
		prBeatLineViews.do({
			|line, index|
			line.bounds = Rect(index * newScale, 0, 1, prBackgroundView.bounds.height);
		});
		this.prPaintNotes;
		this.prRefreshJumpPoints;
		this.prRefreshPlayhead;
	}

	prApplySnap {
		if (prClosed, { ^this });
		prPlayer.stop;
		prPlayer.stepSize_(1 / prSnapResolution);
		if (prCompositionNotes.notNil, {
			prPlayer.load(prCompositionNotes, snap: prSnapResolution);
			this.prEnsureBeats(prCompositionNotes.duration.ceil.asInteger.max(1));
		});
		this.prPaintNotes;
		this.prRefreshPlayhead;
		this.prRefreshStopButton;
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
		^(colours[((partNumber ? 1) - 1).wrap(0, 4)]);
	}

	prDisplayNotes {
		var spacing;
		if (prCompositionNotes.isNil, { ^[] });
		spacing = 1 / prSnapResolution;
		^prCompositionNotes.notes.collect({
			|note|
			var duration, startTime, snappedStart;
			startTime = note[\originalStartTime] ? note[\startTime];
			duration = (note[\originalStopTime] ? note[\stopTime]) - startTime;
			snappedStart = (startTime / spacing).round * spacing;
			(
				noteNumber: note[\noteNumber],
				partNumber: note[\partNumber],
				startTime: snappedStart,
				stopTime: snappedStart + duration,
				velocity: note[\velocity]
			);
		});
	}

	prEnsureBeats {
		|beats|
		var needed, scale;
		if (prClosed, { ^this });
		needed = beats.ceil.asInteger.max(1);
		if (needed == prBeatCount, { ^this });
		scale = prNoteViewScale[\horizontal];
		if (needed > prBeatCount, {
			(prBeatCount .. (needed - 1)).do({
				|index|
				prBeatLineViews = prBeatLineViews.add(
					View(prBackgroundView, Rect(index * scale, 0, 1, prBackgroundView.bounds.height))
						.background_(prPalette.colour1.multiply(0.5))
						.acceptsMouse_(false)
				);
			});
		}, {
			while ({ prBeatLineViews.size > needed }, {
				prBeatLineViews.pop.remove;
			});
		});
		prBeatCount = needed;
		prRollWidth = prBeatCount * scale;
		prBackgroundView.bounds = Rect(0, 0, prRollWidth, prRollHeight);
		if (prPlayheadView.notNil, {
			prPlayheadView.bounds = Rect(prPlayheadView.bounds.left, 0, 2, prRollHeight);
			prPlayheadView.front;
		});
		this.prRefreshJumpPoints;
	}

	prMakeSnapStrip {
		var snapLabel, stopSize;
		snapLabel = StaticText().string_("Step size").stringColor_(prPalette.colour5).align_(\center).font_(Font(size: 16)).minWidth_(80);
		prSnapMenu = PopUpMenu()
			.items_(["1", "2", "4"])
			.value_(2)
			.font_(Font(size: 16))
			.minWidth_(70)
			.action_({
				|menu|
				if (prUpdatingSnapMenu.not, {
					this.snapResolution_(menu.item.asInteger);
					this.focusBackground;
				});
			});
		stopSize = 100@50;
		prStopButton = EnhancedButton()
			.background_(prPalette.colour3)
			.borderRadius_(3)
			.borderWidth_(2)
			.minSize_(stopSize)
			.maxSize_(stopSize)
			.font_(Font(size: 16))
			.string_("Stop")
			.stringColor_(prPalette.colour5)
			.align_(\center)
			.mouseEnterBorderColour_(prPalette.extreme2)
			.mouseEnterStringColour_(prPalette.extreme2)
			.mouseDownBackgroundColour_(prPalette.colour2)
			.mouseUpAction_({
				this.stop;
				this.focusBackground;
			});
		prStopButton.visible_(false);
		^View().background_(prPalette.colour4).minHeight_(70).maxHeight_(70).layout_(
			HLayout(
				snapLabel,
				prSnapMenu,
				prStopButton,
				[nil, s: 1]
			).margins_(10).spacing_(10)
		);
	}

	prPaintNotes {
		var horizontal, vertical;
		if (prClosed, { ^this });
		prNoteViews.do({ |view| view.remove });
		prNoteViews = Array.new;
		horizontal = prNoteViewScale[\horizontal];
		vertical = prNoteViewScale[\vertical];
		this.prDisplayNotes.do({
			|note|
			var colour, fill, view;
			colour = this.prColourForPart(note[\partNumber]);
			fill = colour.copy;
			fill.alpha = (note[\velocity] ? 100).linlin(0, 127, 0, 1);
			view = BorderView(
				prBackgroundView,
				Rect(
					note[\startTime] * horizontal,
					((127 - note[\noteNumber]) * vertical) + (5 * vertical),
					(note[\stopTime] - note[\startTime]) * horizontal,
					vertical
				)
			);
			view.background_(fill);
			view.borderColour_(colour);
			view.borderWidth_(2);
			view.acceptsMouse_(false);
			prNoteViews = prNoteViews.add(view);
		});
		this.prRefreshJumpPoints;
		if (prPlayheadView.notNil, {
			prPlayheadView.front;
		});
	}

	prRefreshJumpPoints {
		var colour, scale;
		if (prClosed, { ^this });
		prJumpViews.do({ |view| view.remove });
		prJumpViews = Array.new;
		if (prBackgroundView.isNil, { ^this });
		colour = Color.fromHexString("e8b923");
		scale = prNoteViewScale[\horizontal];
		prJumpPoints.do({
			|beat|
			prJumpViews = prJumpViews.add(
				View(prBackgroundView, Rect(beat * scale, 0, 2, prRollHeight))
					.background_(colour)
					.acceptsMouse_(false)
			);
		});
		if (prPlayheadView.notNil, {
			prPlayheadView.front;
		});
	}

	prRefreshPlayhead {
		var left;
		if (prClosed or: { prPlayheadView.isNil }, { ^this });
		left = prPlayer.playheadTime * prNoteViewScale[\horizontal];
		prPlayheadView.bounds = Rect(left, 0, 2, prRollHeight);
		prPlayheadView.front;
	}

	prRefreshStopButton {
		if (prStopButton.isNil, { ^this });
		prStopButton.visible_(prPlayer.isPlaying);
	}

	prSeekAtX {
		|x|
		var beat, duration;
		if (prClosed, { ^this });
		duration = prPlayer.duration;
		if (duration <= 0, { ^this });
		beat = (x / prNoteViewScale[\horizontal]).clip(0, duration);
		this.seek(beat);
		this.focusBackground;
	}

	prSetSnapMenu {
		|index|
		if (prSnapMenu.isNil, { ^this });
		prUpdatingSnapMenu = true;
		prSnapMenu.value_(index);
		prUpdatingSnapMenu = false;
	}

	deleteJumpPoint {
		var beat, index;
		if (prClosed, { ^this });
		beat = prPlayer.playheadTime;
		index = prJumpPoints.detectIndex({ |point| point == beat });
		if (index.isNil, { ^this });
		prJumpPoints.removeAt(index);
		this.prRefreshJumpPoints;
	}

	insertJumpPoint {
		var beat;
		if (prClosed, { ^this });
		if (prJumpPoints.size >= 10, {
			"StepRoll: at most 10 jump points.".warn;
			^this;
		});
		beat = prPlayer.playheadTime;
		if (prJumpPoints.any({ |point| point == beat }), { ^this });
		prJumpPoints = prJumpPoints.add(beat).sort;
		this.prRefreshJumpPoints;
	}

	isPlaying {
		^prPlayer.isPlaying;
	}

	jumpPoints {
		^prJumpPoints.copy;
	}

	jumpToPoint {
		|index|
		Validator.validateMethodParameterType(index, Integer, "index", "StepRoll", "jumpToPoint");
		if ((index >= 1) and: { index <= 10 }, {
			if (prClosed, { ^this });
			if (index > prJumpPoints.size, { ^this });
			this.seek(prJumpPoints[index - 1]);
			^this;
		});
		Error(format("The index parameter provided to StepRoll.jumpToPoint must be from 1 to 10. The value % was provided.", index)).throw;
	}

	seek {
		|beat|
		Validator.validateMethodParameterType(beat, SimpleNumber, "beat", "StepRoll", "seek");
		if (prClosed, { ^this });
		prPlayer.seek(beat);
		this.prRefreshPlayhead;
		this.prRefreshStopButton;
	}

	snapResolution {
		^prSnapResolution;
	}

	snapResolution_ {
		|resolution|
		Validator.validateMethodParameterType(resolution, Integer, "resolution", "StepRoll", "snapResolution_");
		if ([1, 2, 4].includes(resolution).not, {
			Error(format("The resolution parameter provided to StepRoll.snapResolution_ must be 1, 2, or 4. The value % was provided.", resolution)).throw;
		});
		prSnapResolution = resolution;
		this.prSetSnapMenu([1, 2, 4].indexOf(resolution));
		this.prApplySnap;
	}

	step {
		if (prClosed, { ^this });
		prPlayer.step;
		this.prRefreshPlayhead;
		this.prRefreshStopButton;
	}

	stepBack {
		if (prClosed, { ^this });
		prPlayer.stepBack;
		this.prRefreshPlayhead;
		this.prRefreshStopButton;
	}

	stop {
		if (prPlayer.notNil, {
			prPlayer.stop;
		});
		this.prRefreshPlayhead;
		this.prRefreshStopButton;
	}

	togglePlayback {
		if (prClosed, { ^this });
		if (prPlayer.isPlaying, {
			this.stop;
		}, {
			this.seek(prPlayer.playheadTime);
		});
	}
}
