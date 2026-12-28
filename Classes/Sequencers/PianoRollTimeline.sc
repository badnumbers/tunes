PianoRollTimeline : SCViewHolder {
	var prChoiceRows;
	var prHorizontalScale;
	var prMenuViews;
	var prSelectionBeats;
	var prSelectionView;
	var prTickColour;

	choiceRows_ {
		|rows|
		if (rows.notNil, {
			Validator.validateMethodParameterType(rows, Array, "rows", "PianoRollTimeline", "choiceRows_");
		});
		prChoiceRows = rows ?? { [] };
		this.prLayoutChoices;
	}

	horizontalScale_ {
		|horizontalScale, width|
		Validator.validateMethodParameterType(horizontalScale, Number, "horizontalScale", "PianoRollTimeline", "horizontalScale_");
		Validator.validateMethodParameterType(width, Number, "width", "PianoRollTimeline", "horizontalScale_");
		prHorizontalScale = horizontalScale;
		this.view.bounds = Rect(this.view.bounds.left, this.view.bounds.top, width, this.view.bounds.height);
		this.prLayoutChoices;
	}

	init {
		|parent, width, palette, horizontalScale, playheadFunc, loopEndFunc, loopStartFunc|
		var dragOriginX;
		var previousScrollAction = parent.action;
		var selectionMoved = false;
		var timelineHeight = 20;
		prHorizontalScale = horizontalScale;
		prTickColour = palette.colour1.multiply(0.5);
		prChoiceRows = [];
		prMenuViews = [];
		this.view = View(parent, Rect(0, 0, width, timelineHeight)).background_(palette.colour1);
		prSelectionView = View(this.view, Rect(0, 0, 0, timelineHeight)).background_(palette.colour4).acceptsMouse_(false).visible_(false);
		this.prLayoutChoices;
		this.view.mouseDownAction_({
			|view, x, y, modifiers, buttonNumber, clickCount|
			if ((buttonNumber == 1) && { clickCount == 1 }, {
				if (loopEndFunc.notNil, {
					loopEndFunc.value(this.prClampedX(x) / prHorizontalScale);
				});
			});
			if (buttonNumber == 0, {
				if (clickCount == 2, {
					dragOriginX = nil;
					selectionMoved = false;
					this.prApplySelectionBeats;
					if (playheadFunc.notNil, {
						playheadFunc.value(this.prClampedX(x) / prHorizontalScale);
					});
				}, {
					if (clickCount == 1, {
						dragOriginX = x;
						selectionMoved = false;
					});
				});
			});
			nil;
		});
		this.view.mouseMoveAction_({
			|view, x, y, modifiers|
			var range;
			if (dragOriginX.notNil && { (x - dragOriginX).abs > 3 }, {
				selectionMoved = true;
				range = this.prBeatRange(
					this.prClampedX(dragOriginX) / prHorizontalScale,
					this.prClampedX(x) / prHorizontalScale
				);
				if (range.isNil, {
					this.prApplySelectionBeats;
				}, {
					this.prPlaceSelectionBand(
						range[0] * prHorizontalScale,
						(range[1] - range[0]) * prHorizontalScale
					);
				});
			});
			nil;
		});
		this.view.mouseUpAction_({
			|view, x, y, modifiers, buttonNumber|
			var range;
			if (dragOriginX.notNil && { buttonNumber == 0 }, {
				if (selectionMoved, {
					range = this.prBeatRange(
						this.prClampedX(dragOriginX) / prHorizontalScale,
						this.prClampedX(x) / prHorizontalScale
					);
					if (range.notNil, {
						prSelectionBeats = range;
					});
				}, {
					if (loopStartFunc.notNil, {
						loopStartFunc.value(this.prClampedX(dragOriginX) / prHorizontalScale);
					});
				});
				this.prApplySelectionBeats;
				dragOriginX = nil;
				selectionMoved = false;
			});
			nil;
		});
		parent.action_({
			if (previousScrollAction.notNil, {
				previousScrollAction.value(parent);
			});
			this.view.bounds = Rect(
				this.view.bounds.left,
				parent.visibleOrigin.y,
				this.view.bounds.width,
				this.view.bounds.height
			);
		});
	}

	*new {
		|parent, width, palette, horizontalScale, playheadFunc, loopEndFunc, loopStartFunc|
		Validator.validateMethodParameterType(parent, ScrollView, "parent", "PianoRollTimeline", "new");
		Validator.validateMethodParameterType(width, Number, "width", "PianoRollTimeline", "new");
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "PianoRollTimeline", "new");
		Validator.validateMethodParameterType(horizontalScale, Number, "horizontalScale", "PianoRollTimeline", "new");
		if (playheadFunc.notNil, {
			Validator.validateMethodParameterType(playheadFunc, Function, "playheadFunc", "PianoRollTimeline", "new");
		});
		if (loopEndFunc.notNil, {
			Validator.validateMethodParameterType(loopEndFunc, Function, "loopEndFunc", "PianoRollTimeline", "new");
		});
		if (loopStartFunc.notNil, {
			Validator.validateMethodParameterType(loopStartFunc, Function, "loopStartFunc", "PianoRollTimeline", "new");
		});
		^super.new.init(parent, width, palette, horizontalScale, playheadFunc, loopEndFunc, loopStartFunc);
	}

	prApplySelectionBeats {
		var endBeat, left, startBeat, width;
		if (prSelectionBeats.isNil, {
			prSelectionView.visible_(false);
		}, {
			startBeat = prSelectionBeats[0];
			endBeat = prSelectionBeats[1];
			left = startBeat.min(endBeat) * prHorizontalScale;
			width = (endBeat - startBeat).abs * prHorizontalScale;
			prSelectionView.bounds = Rect(left, this.prStripTop, width.max(1), 20);
			prSelectionView.visible_(true);
		});
	}

	prBeatRange {
		|startBeat, endBeat|
		var snappedEnd, snappedStart;
		snappedStart = this.prSnapToBeat(startBeat.min(endBeat));
		snappedEnd = this.prSnapToBeat(startBeat.max(endBeat));
		if (snappedEnd <= snappedStart, { ^nil });
		^[snappedStart, snappedEnd];
	}

	prClampedX {
		|x|
		^x.clip(0, this.view.bounds.width);
	}

	prExtendWidth {
		|width|
		var fromTick, stripTop, toTick;
		fromTick = (this.view.bounds.width / prHorizontalScale).asInteger;
		this.view.bounds = Rect(this.view.bounds.left, this.view.bounds.top, width, this.view.bounds.height);
		toTick = (width / prHorizontalScale).asInteger;
		if (toTick > fromTick, {
			stripTop = this.prStripTop;
			(fromTick .. (toTick - 1)).do({
				|index|
				View(this.view, Rect(index * prHorizontalScale, stripTop, 1, 20)).background_(prTickColour).acceptsMouse_(false);
			});
		});
	}

	prLayoutChoices {
		var height, rowHeight, stripHeight;
		rowHeight = 20;
		stripHeight = 20;
		if (prMenuViews.notNil, {
			prMenuViews.do({ |menu| menu.remove });
		});
		prMenuViews = [];
		height = (prChoiceRows.size * rowHeight) + stripHeight;
		this.view.bounds = Rect(this.view.bounds.left, this.view.bounds.top, this.view.bounds.width, height);
		this.prRebuildTicks;
		prChoiceRows.do({
			|row, depth|
			row.do({
				|spec|
				var left, menu, width;
				left = spec[\startBeat] * prHorizontalScale;
				width = (spec[\endBeat] - spec[\startBeat]) * prHorizontalScale;
				menu = PopUpMenu(this.view, Rect(left, depth * rowHeight, width.max(28), rowHeight));
				menu.items = (1 .. spec[\count]).collect({ |number| number.asString });
				menu.value = spec[\index];
				menu.font = Font(size: 12);
				menu.action = {
					|view|
					if (spec[\action].notNil, { spec[\action].value(view.value) });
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

	prPlaceSelectionBand {
		|left, width|
		prSelectionView.bounds = Rect(left, this.prStripTop, width.max(1), 20);
		prSelectionView.visible_(true);
	}

	prRebuildTicks {
		var stripTop;
		stripTop = this.prStripTop;
		this.view.children.copy.do({
			|child|
			if ((child !== prSelectionView) && { prMenuViews.includes(child).not }, {
				child.remove;
			});
		});
		(this.view.bounds.width / prHorizontalScale).do({
			|index|
			View(this.view, Rect(index * prHorizontalScale, stripTop, 1, 20)).background_(prTickColour).acceptsMouse_(false);
		});
		this.prApplySelectionBeats;
	}

	prSnapToBeat {
		|beat|
		var maxBeat, snapped;
		snapped = beat.round.max(0);
		maxBeat = (this.view.bounds.width / prHorizontalScale).floor;
		^snapped.min(maxBeat);
	}

	prStripTop {
		^(this.view.bounds.height - 20);
	}

	selectionBeats_ {
		|startBeat, endBeat|
		if (startBeat.isNil || { endBeat.isNil }, {
			prSelectionBeats = nil;
			this.prApplySelectionBeats;
		}, {
			Validator.validateMethodParameterType(startBeat, Number, "startBeat", "PianoRollTimeline", "selectionBeats_");
			Validator.validateMethodParameterType(endBeat, Number, "endBeat", "PianoRollTimeline", "selectionBeats_");
			prSelectionBeats = [startBeat, endBeat];
			this.prApplySelectionBeats;
		});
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
