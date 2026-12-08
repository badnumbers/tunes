Visualise : SCViewHolder {
	classvar backgroundColour;
	classvar endNote = 127;
	classvar litColour;
	classvar restingColour;
	classvar startNote = 0;

	var prHeld;
	var prNoteOffDef;
	var prNoteOnDef;
	var prPoints;
	var prShowing = false;
	var prUserView;

	freeMidi {
		if (prNoteOnDef.notNil, {
			prNoteOnDef.free;
			prNoteOnDef = nil;
		});
		if (prNoteOffDef.notNil, {
			prNoteOffDef.free;
			prNoteOffDef = nil;
		});
	}

	init {
		|devMode|
		prHeld = Array.fill(this.prNoteCount, 0);
		prShowing = false;
		this.view = View().background_(backgroundColour);
		prUserView = UserView()
			.background_(backgroundColour)
			.focusColor_(Color.clear)
			.drawFunc_({ this.prDraw });
		this.view.layout = VLayout([prUserView, s: 1]).margins_(0).spacing_(0);
		this.view.onResize_({
			if (prShowing, {
				this.prCacheGeometry;
				prUserView.refresh;
			});
		});
		if (devMode.not, {
			prNoteOnDef = MIDIdef.noteOn(\visualiseNoteOn, { |veloc, note|
				this.noteOn(note);
			});
			prNoteOffDef = MIDIdef.noteOff(\visualiseNoteOff, { |veloc, note|
				this.noteOff(note);
			});
		});
	}

	*initClass {
		// Edit these three colours, and startNote / endNote above, to change the spiral.
		backgroundColour = Color.fromHexString("#101114");
		litColour = Color.fromHexString("#e39b2b");
		restingColour = Color.fromHexString("#f7f5f0");
	}

	*new {
		|devMode = false|
		Validator.validateMethodParameterType(devMode, Boolean, "devMode", "Visualise", "new");
		this.prValidateConfiguration;
		^super.new.init(devMode);
	}

	noteOff {
		|note|
		var index;
		if (prShowing.not, { ^this });
		if (this.prInRange(note).not, { ^this });
		index = (note - startNote).asInteger;
		prHeld[index] = (prHeld[index] - 1).max(0);
		this.prRefresh;
	}

	noteOn {
		|note|
		var index;
		if (prShowing.not, { ^this });
		if (this.prInRange(note).not, { ^this });
		index = (note - startNote).asInteger;
		prHeld[index] = prHeld[index] + 1;
		this.prRefresh;
	}

	prCacheGeometry {
		var centre, centreAngle, hole, margin, maxRadius, noteCount, notesPerTurn, pitch, radialInset, segments, side, upperThickness;
		var bounds;
		bounds = prUserView.bounds;
		margin = 18;
		hole = 22;
		notesPerTurn = 12;
		upperThickness = 0.5;
		segments = 14;
		side = bounds.width.min(bounds.height);
		if (side <= ((margin * 2) + hole), {
			prPoints = nil;
			^this;
		});
		noteCount = this.prNoteCount;
		maxRadius = (side / 2) - margin;
		// One turn advances the radius by pitch. The ribbon is half that thickness.
		pitch = (maxRadius - hole) / (1 + (noteCount / notesPerTurn));
		// Spiral index 0 is the inside (endNote). A C lands on index == endNote mod 12.
		centreAngle = (endNote mod: 12) + 0.5;
		centre = Point(bounds.width / 2, bounds.height / 2);
		radialInset = (1 - upperThickness) / 2;
		prPoints = Array.fill(noteCount, { |spiralIndex|
			this.prSegmentPoints(spiralIndex, centre, pitch, hole, centreAngle, notesPerTurn, segments, radialInset, 0.02);
		});
	}

	prClearHolds {
		prHeld.size.do({ |index|
			prHeld[index] = 0;
		});
	}

	prDraw {
		Pen.fillColor = backgroundColour;
		Pen.fillRect(Rect(0, 0, prUserView.bounds.width, prUserView.bounds.height));
		if (prPoints.isNil, { ^this });
		prPoints.do({ |points, spiralIndex|
			var note;
			note = endNote - spiralIndex;
			Pen.fillColor = if (prHeld[note - startNote] > 0, { litColour }, { restingColour });
			Pen.moveTo(points[0]);
			points.do({ |point, index|
				if (index > 0, { Pen.lineTo(point) });
			});
			Pen.lineTo(points[0]);
			Pen.fill;
		});
	}

	prHold {
		|note|
		if (this.prInRange(note).not, { ^0 });
		^prHeld[(note - startNote).asInteger];
	}

	prInRange {
		|note|
		^note.inclusivelyBetween(startNote, endNote);
	}

	prNoteCount {
		^(endNote - startNote + 1);
	}

	prPointAt {
		|t, radius, centre, centreAngle, notesPerTurn|
		var phi;
		// Reflected across the vertical axis: pitch rises clockwise, and C stays at 12 o'clock.
		phi = (t - centreAngle) * 2pi / notesPerTurn;
		^Point(
			centre.x - (radius * sin(phi)),
			centre.y - (radius * cos(phi))
		);
	}

	prRefresh {
		if (prShowing, {
			{ prUserView.refresh }.defer;
		});
	}

	prSegmentPoints {
		|spiralIndex, centre, pitch, hole, centreAngle, notesPerTurn, segments, radialInset, angularOutset|
		var points, span, t0, t1;
		t0 = spiralIndex - angularOutset;
		t1 = spiralIndex + 1 + angularOutset;
		span = t1 - t0;
		points = Array.new((segments + 1) * 2);
		(segments + 1).do({ |step|
			var t, radius;
			t = t0 + (step / segments * span);
			radius = hole + (pitch * radialInset) + ((t / notesPerTurn) * pitch);
			points.add(this.prPointAt(t, radius, centre, centreAngle, notesPerTurn));
		});
		(segments + 1).do({ |step|
			var t, radius;
			t = t1 - (step / segments * span);
			radius = hole + pitch - (pitch * radialInset) + ((t / notesPerTurn) * pitch);
			points.add(this.prPointAt(t, radius, centre, centreAngle, notesPerTurn));
		});
		^points;
	}

	*prValidateConfiguration {
		if (startNote.isKindOf(Integer).not or: { startNote.inclusivelyBetween(0, 127).not }, {
			Error("The classvar startNote of Visualise must be an Integer from 0 to 127.").throw;
		});
		if (endNote.isKindOf(Integer).not or: { endNote.inclusivelyBetween(0, 127).not }, {
			Error("The classvar endNote of Visualise must be an Integer from 0 to 127.").throw;
		});
		if (startNote > endNote, {
			Error("The classvar startNote of Visualise must be less than or equal to endNote.").throw;
		});
		if (backgroundColour.isKindOf(Color).not, {
			Error("The classvar backgroundColour of Visualise must be a Color.").throw;
		});
		if (restingColour.isKindOf(Color).not, {
			Error("The classvar restingColour of Visualise must be a Color.").throw;
		});
		if (litColour.isKindOf(Color).not, {
			Error("The classvar litColour of Visualise must be a Color.").throw;
		});
	}

	showing_ {
		|showing|
		Validator.validateMethodParameterType(showing, Boolean, "showing", "Visualise", "showing_");
		if (showing, {
			prShowing = true;
			{
				this.prCacheGeometry;
				prUserView.refresh;
			}.defer;
		}, {
			prShowing = false;
			this.prClearHolds;
		});
	}
}
