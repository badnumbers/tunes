PianoRollLoopMarkers {
	var prHorizontalScale;
	var prLoopEndSet = false;
	var prLoopLineColour;
	var prLoopStartSet = false;
	var prOnLoopEndMove;
	var prOnLoopStartMove;
	var prParent;
	var prPlaybackLine;
	var prPlaybackLineColour;
	var prPlayheadTime;
	var prPlayheadVisible = false;
	var prRollHeight;
	var prSnapResolutionBeats;
	var prStartBeat;
	var prStartLine;
	var prStopBeat;
	var prStopLine;
	var prDefaultStopBeat;

	horizontalScale_ {
		|horizontalScale|
		Validator.validateMethodParameterType(horizontalScale, Number, "horizontalScale", "PianoRollLoopMarkers", "horizontalScale_");
		prHorizontalScale = horizontalScale;
		if (prStartLine.notNil, {
			this.prUpdateLineViews;
		});
	}

	init {
		|parent, horizontalScale, rollHeight, palette, defaultStopBeat|
		prParent = parent;
		prHorizontalScale = horizontalScale;
		prRollHeight = rollHeight;
		prLoopLineColour = palette.colour5;
		prPlaybackLineColour = palette.colour3;
		prPlayheadTime = 0;
		prSnapResolutionBeats = 0.25;
		prStartBeat = 0;
		prDefaultStopBeat = if (defaultStopBeat.notNil, { defaultStopBeat }, { 128 });
		prStopBeat = prDefaultStopBeat;
		prPlayheadTime = 0;
		prLoopStartSet = false;
		prLoopEndSet = false;
	}

	isLoopDefined {
		^(prLoopStartSet && prLoopEndSet);
	}

	loopEnd {
		^prStopBeat;
	}

	loopEnd_ {
		|rawBeat|
		var snapped;
		Validator.validateMethodParameterType(rawBeat, Number, "rawBeat", "PianoRollLoopMarkers", "loopEnd_");
		snapped = this.prSnapBeat(rawBeat);
		if (snapped <= prStartBeat, {
			"PianoRollLoopMarkers: cannot set loop end to % beats (would be at or before loop start at %); action ignored.".format(snapped, prStartBeat).warn;
			^this;
		});
		prStopBeat = snapped;
		prLoopEndSet = true;
		this.prUpdateLineViews;
		if (prOnLoopEndMove.isNil.not,{
			prOnLoopEndMove.value(snapped);
		});
	}

	loopLength {
		if (this.isLoopDefined.not, { ^nil });
		^(prStopBeat - prStartBeat);
	}

	loopStart {
		^prStartBeat;
	}

	loopStart_ {
		|rawBeat|
		var snapped;
		Validator.validateMethodParameterType(rawBeat, Number, "rawBeat", "PianoRollLoopMarkers", "loopStart_");
		snapped = this.prSnapBeat(rawBeat);
		if (snapped >= prStopBeat, {
			"PianoRollLoopMarkers: cannot set loop start to % beats (would be at or after loop end at %); action ignored.".format(snapped, prStopBeat).warn;
			^this;
		});
		prStartBeat = snapped;
		prLoopStartSet = true;
		this.prUpdateLineViews;
		if (prOnLoopStartMove.isNil.not,{
			prOnLoopStartMove.value(snapped);
		});
	}

	*new {
		|parent, horizontalScale, rollHeight, palette, defaultStopBeat|
		Validator.validateMethodParameterType(parent, View, "parent", "PianoRollLoopMarkers", "new");
		Validator.validateMethodParameterType(horizontalScale, Number, "horizontalScale", "PianoRollLoopMarkers", "new");
		Validator.validateMethodParameterType(rollHeight, Number, "rollHeight", "PianoRollLoopMarkers", "new");
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "PianoRollLoopMarkers", "new");
		if (defaultStopBeat.notNil, {
			Validator.validateMethodParameterType(defaultStopBeat, Number, "defaultStopBeat", "PianoRollLoopMarkers", "new");
		});
		^super.new.init(parent, horizontalScale, rollHeight, palette, defaultStopBeat);
	}

	onLoopEndMove_ {
		|action|
		Validator.validateMethodParameterType(action, Function, "action", "PianoRollLoopMarkers", "onLoopEndMove_");
		prOnLoopEndMove = action;
		^this;
	}

	onLoopStartMove_ {
		|action|
		Validator.validateMethodParameterType(action, Function, "action", "PianoRollLoopMarkers", "onLoopStartMove_");
		prOnLoopStartMove = action;
		^this;
	}

	playheadTime {
		^prPlayheadTime;
	}

	playheadVisible_ {
		|visible|
		Validator.validateMethodParameterType(visible, Boolean, "visible", "PianoRollLoopMarkers", "playheadVisible_");
		prPlayheadVisible = visible;
		if (prPlaybackLine.notNil, {
			prPlaybackLine.visible_(prPlayheadVisible);
		});
	}

	setExactLoop {
		|start, end|
		Validator.validateMethodParameterType(start, Number, "start", "PianoRollLoopMarkers", "setExactLoop");
		Validator.validateMethodParameterType(end, Number, "end", "PianoRollLoopMarkers", "setExactLoop");
		if (end <= start, {
			"PianoRollLoopMarkers: cannot set an exact loop ending at % when it starts at %.".format(end, start).warn;
			^this;
		});
		prStartBeat = start;
		prStopBeat = end;
		prLoopStartSet = true;
		prLoopEndSet = true;
		prPlayheadTime = start;
		this.prUpdateLineViews;
		if (prOnLoopStartMove.notNil, { prOnLoopStartMove.value(start) });
		if (prOnLoopEndMove.notNil, { prOnLoopEndMove.value(end) });
	}

	playheadTime_ {
		|rawBeat,snap=true|
		var snapped;
		Validator.validateMethodParameterType(rawBeat, Number, "rawBeat", "PianoRollLoopMarkers", "playheadTime_");
		if (snap,{
			prPlayheadTime = this.prSnapBeat(rawBeat);
		},{
			prPlayheadTime = rawBeat;
		});
		this.prUpdateLineViews;
	}

	unsetLoop {
		prStartBeat = 0;
		prStopBeat = prDefaultStopBeat;
		prPlayheadTime = 0;
		prLoopStartSet = false;
		prLoopEndSet = false;
		if (prStartLine.notNil, {
			this.prUpdateLineViews;
		});
	}

	prSnapBeat {
		|rawBeat|
		^(rawBeat / prSnapResolutionBeats).round * prSnapResolutionBeats;
	}

	prUpdateLineViews {
		var playX = prPlayheadTime * prHorizontalScale;
		var startX = prStartBeat * prHorizontalScale;
		var stopX = prStopBeat * prHorizontalScale;
		if (prStartLine.isNil, {
			prStartLine = View(prParent, Rect(startX, 0, 1, prRollHeight)).background_(prLoopLineColour).acceptsMouse_(false);
			prStopLine = View(prParent, Rect(stopX, 0, 1, prRollHeight)).background_(prLoopLineColour).acceptsMouse_(false);
			prPlaybackLine = View(prParent, Rect(playX, 0, 1, prRollHeight)).background_(prPlaybackLineColour).acceptsMouse_(false);
		}, {
			prStartLine.bounds_(Rect(startX, 0, 1, prRollHeight));
			prStopLine.bounds_(Rect(stopX, 0, 1, prRollHeight));
			prPlaybackLine.bounds_(Rect(playX, 0, 1, prRollHeight));
		});
		prPlaybackLine.visible_(prPlayheadVisible);
	}
}
