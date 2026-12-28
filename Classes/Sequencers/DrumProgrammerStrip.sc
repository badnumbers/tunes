DrumProgrammerStrip : SCViewHolder {
	var prGap;
	var prMenuViews;
	var prOnHeight;
	var prOrigin;
	var prPalette;
	var prRows;
	var prScroll;
	var prSelectionBeats;
	var prSelectionView;
	var prSlot;
	var prSquareSize;
	var prStepBeats;
	var prStepCount;
	var prTickColour;
	var prTickViews;

	choiceRows_ {
		|rows|
		var height, previous;
		if (rows.notNil, {
			Validator.validateMethodParameterType(rows, Array, "rows", "DrumProgrammerStrip", "choiceRows_");
		});
		previous = this.view.bounds.height;
		prRows = rows ?? { [] };
		height = (prRows.size * 20) + 20;
		this.view.bounds = Rect(this.view.bounds.left, this.view.bounds.top, this.view.bounds.width, height);
		this.prPlaceContents;
		if (height != previous and: { prOnHeight.notNil }, {
			prOnHeight.value;
		});
	}

	geometry_ {
		|width, origin, stepCount|
		Validator.validateMethodParameterType(width, SimpleNumber, "width", "DrumProgrammerStrip", "geometry_");
		Validator.validateMethodParameterType(origin, SimpleNumber, "origin", "DrumProgrammerStrip", "geometry_");
		Validator.validateMethodParameterType(stepCount, Integer, "stepCount", "DrumProgrammerStrip", "geometry_");
		if (stepCount < 0, {
			Error(format("The stepCount parameter provided to DrumProgrammerStrip.geometry_ must be at least 0. The value % was provided.", stepCount)).throw;
		});
		prOrigin = origin;
		prStepCount = stepCount;
		this.view.bounds = Rect(0, prScroll.visibleOrigin.y, width, this.view.bounds.height);
		this.prPlaceContents;
	}

	init {
		|parent, scroll, palette, stepBeats, squareSize, gap, onHeight|
		var dragOriginX, previousScrollAction, selectionMoved;
		prScroll = scroll;
		prPalette = palette;
		prStepBeats = stepBeats;
		prSquareSize = squareSize;
		prGap = gap;
		prSlot = squareSize + gap;
		prOnHeight = onHeight;
		prOrigin = 0;
		prStepCount = 0;
		prRows = [];
		prMenuViews = [];
		prTickViews = [];
		prTickColour = palette.colour1.multiply(0.5);
		selectionMoved = false;
		dragOriginX = nil;
		this.view = View(parent, Rect(0, 0, 10, 20)).background_(palette.colour1);
		prSelectionView = View(this.view, Rect(0, 0, 0, 20)).background_(palette.colour4).acceptsMouse_(false).visible_(false);
		this.view.mouseDownAction_({
			|view, x, y, modifiers, buttonNumber, clickCount|
			if ((buttonNumber == 0) && { clickCount == 1 }, {
				dragOriginX = x;
				selectionMoved = false;
			});
			nil;
		});
		this.view.mouseMoveAction_({
			|view, x, y, modifiers|
			var range;
			if (dragOriginX.notNil && { (x - dragOriginX).abs > 3 }, {
				selectionMoved = true;
				range = this.prBeatRange(dragOriginX, x);
				if (range.isNil, {
					this.prApplySelection;
				}, {
					this.prPlaceSelection(range[0], range[1]);
				});
			});
			nil;
		});
		this.view.mouseUpAction_({
			|view, x, y, modifiers, buttonNumber|
			var range;
			if (dragOriginX.notNil && { buttonNumber == 0 }, {
				if (selectionMoved, {
					range = this.prBeatRange(dragOriginX, x);
					if (range.notNil, {
						prSelectionBeats = range;
					});
				});
				this.prApplySelection;
				dragOriginX = nil;
				selectionMoved = false;
			});
			nil;
		});
		previousScrollAction = scroll.action;
		scroll.action_({
			if (previousScrollAction.notNil, {
				previousScrollAction.value(scroll);
			});
			this.view.bounds = Rect(0, scroll.visibleOrigin.y, this.view.bounds.width, this.view.bounds.height);
		});
	}

	*new {
		|parent, scroll, palette, stepBeats, squareSize, gap, onHeight|
		Validator.validateMethodParameterType(parent, View, "parent", "DrumProgrammerStrip", "new");
		Validator.validateMethodParameterType(scroll, ScrollView, "scroll", "DrumProgrammerStrip", "new");
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "DrumProgrammerStrip", "new");
		Validator.validateMethodParameterType(stepBeats, SimpleNumber, "stepBeats", "DrumProgrammerStrip", "new");
		Validator.validateMethodParameterType(squareSize, SimpleNumber, "squareSize", "DrumProgrammerStrip", "new");
		Validator.validateMethodParameterType(gap, SimpleNumber, "gap", "DrumProgrammerStrip", "new");
		Validator.validateMethodParameterType(onHeight, Function, "onHeight", "DrumProgrammerStrip", "new", allowNil: true);
		if (stepBeats <= 0, {
			Error(format("The stepBeats parameter provided to DrumProgrammerStrip.new must be greater than 0. The value % was provided.", stepBeats)).throw;
		});
		if (squareSize <= 0, {
			Error(format("The squareSize parameter provided to DrumProgrammerStrip.new must be greater than 0. The value % was provided.", squareSize)).throw;
		});
		if (gap < 0, {
			Error(format("The gap parameter provided to DrumProgrammerStrip.new must be at least 0. The value % was provided.", gap)).throw;
		});
		^super.new.init(parent, scroll, palette, stepBeats, squareSize, gap, onHeight);
	}

	prApplySelection {
		if (prSelectionBeats.isNil, {
			prSelectionView.visible_(false);
		}, {
			this.prPlaceSelection(prSelectionBeats[0], prSelectionBeats[1]);
		});
	}

	prBeatRange {
		|startX, endX|
		var endStep, startStep;
		startStep = this.prStepIndex(startX.min(endX));
		endStep = this.prStepIndex(startX.max(endX));
		if (endStep <= startStep, { ^nil });
		^[startStep * prStepBeats, endStep * prStepBeats];
	}

	prPlaceContents {
		var stripTop;
		stripTop = this.prStripTop;
		if (prMenuViews.notNil, {
			prMenuViews.do({ |menu| menu.remove });
		});
		prMenuViews = [];
		if (prTickViews.notNil, {
			prTickViews.do({ |tick| tick.remove });
		});
		prTickViews = [];
		(prStepCount + 1).do({
			|index|
			var tick;
			tick = View(this.view, Rect(prOrigin + (index * prSlot), stripTop, 1, 20)).background_(prTickColour).acceptsMouse_(false);
			prTickViews = prTickViews.add(tick);
		});
		this.prApplySelection;
		prRows.do({
			|row, depth|
			row.do({
				|spec|
				var bounds, menu;
				bounds = this.prSpanBounds(spec[\startBeat], spec[\endBeat]);
				menu = PopUpMenu(this.view, Rect(bounds.left, depth * 20, bounds.width.max(28), 20));
				menu.items = (1 .. spec[\count]).collect({ |number| number.asString });
				menu.value = spec[\index];
				menu.font = Font(size: 12);
				menu.action = {
					|popup|
					if (spec[\action].notNil, { spec[\action].value(popup.value) });
				};
				menu.mouseDownAction_({
					|view, x, y, modifiers, buttonNumber, clickCount|
					if ((buttonNumber == 0) && { spec[\clickAction].notNil }, { spec[\clickAction].value });
					nil;
				});
				prMenuViews = prMenuViews.add(menu);
			});
		});
	}

	prPlaceSelection {
		|startBeat, endBeat|
		var bounds;
		bounds = this.prSpanBounds(startBeat, endBeat);
		prSelectionView.bounds = Rect(bounds.left, this.prStripTop, bounds.width.max(1), 20);
		prSelectionView.visible_(true);
	}

	prSpanBounds {
		|startBeat, endBeat|
		var endStep, left, startStep, width;
		startStep = (startBeat / prStepBeats).round.asInteger;
		endStep = (endBeat / prStepBeats).round.asInteger;
		left = prOrigin + (startStep * prSlot);
		width = ((endStep - startStep - 1) * prSlot) + prSquareSize;
		^Rect(left, 0, width, 20);
	}

	prStepIndex {
		|x|
		var index;
		index = ((x - prOrigin) / prSlot).round.asInteger;
		^index.clip(0, prStepCount);
	}

	prStripTop {
		^(this.view.bounds.height - 20);
	}

	selectionEnd {
		if (prSelectionBeats.isNil, { ^nil });
		^prSelectionBeats[1];
	}

	selectionStart {
		if (prSelectionBeats.isNil, { ^nil });
		^prSelectionBeats[0];
	}
}
