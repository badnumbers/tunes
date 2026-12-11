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
	var prBeadRadius;
	var prBeads;
	var prFacings;
	var prHelixDark;
	var prMenu;
	var prShape;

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
		var sidebar;
		prHeld = Array.fill(this.prNoteCount, 0);
		prShowing = false;
		prShape = \grid;
		prHelixDark = Color.fromHexString("#4a453c");
		this.view = View().background_(backgroundColour);
		prUserView = UserView()
			.background_(backgroundColour)
			.focusColor_(Color.clear)
			.drawFunc_({ this.prDraw });
		prMenu = PopUpMenu()
			.items_(["Grid", "Helix", "Spiral"])
			.value_(0)
			.minWidth_(120)
			.action_({ |menu|
				this.prSelectShape([\grid, \helix, \spiral][menu.value]);
			});
		sidebar = View().background_(backgroundColour).fixedWidth_(148);
		sidebar.layout = VLayout(
			prMenu,
			[nil, s: 1]
		).margins_(8).spacing_(8);
		this.view.layout = HLayout(
			[prUserView, s: 1],
			sidebar
		).margins_(0).spacing_(0);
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
		// Edit these three colours, and startNote / endNote above, to change the drawings.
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
		prPoints = nil;
		prFacings = nil;
		prBeads = nil;
		prBeadRadius = nil;
		if (prShape == \grid, {
			this.prCacheGrid;
			^this;
		});
		if (prShape == \helix, {
			this.prCacheHelix;
			^this;
		});
		this.prCacheSpiral;
	}

	prClearHolds {
		prHeld.size.do({ |index|
			prHeld[index] = 0;
		});
	}

	prDraw {
		Pen.fillColor = backgroundColour;
		Pen.fillRect(Rect(0, 0, prUserView.bounds.width, prUserView.bounds.height));
		if (prShape == \grid, {
			this.prDrawGrid;
			^this;
		});
		if (prShape == \helix, {
			this.prDrawHelix;
			^this;
		});
		this.prDrawSpiral;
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

	prCacheGrid {
		var bounds, cell, gap, gridHeight, gridWidth, margin, noteCount, originX, originY, rowCount, side;
		bounds = prUserView.bounds;
		margin = 18;
		side = bounds.width.min(bounds.height);
		noteCount = this.prNoteCount;
		rowCount = (noteCount / 12).ceil;
		if (side <= (margin * 2), { ^this });
		cell = ((side - (margin * 2)) / 12).min((side - (margin * 2)) / rowCount);
		if (cell <= 0, { ^this });
		gridWidth = cell * 12;
		gridHeight = cell * rowCount;
		originX = (bounds.width - gridWidth) / 2;
		originY = (bounds.height - gridHeight) / 2;
		gap = if (cell > 3, { 1 }, { 0 });
		prPoints = Array.fill(noteCount, { |index|
			var column;
			column = index mod: 12;
			Rect(
				originX + (column * cell) + gap,
				originY + (((rowCount - 1 - (index div: 12)) * cell) + gap),
				cell - (gap * 2),
				cell - (gap * 2)
			);
		});
	}

	prCacheHelix {
		var bounds, centre, depth, margin, maths, maxY, midY, minY, radius, rise, samples, side, span;
		bounds = prUserView.bounds;
		margin = 18;
		side = bounds.width.min(bounds.height);
		if (side <= (margin * 2), { ^this });
		radius = (side / 2) - margin;
		// These proportions fit notes 0–127 in a square when the helix is turned by 7 degrees.
		depth = radius * 33 / 350;
		rise = (radius - depth) * 2 / 127;
		span = endNote - startNote;
		samples = (span * 6).max(1);
		maths = Array.fill(samples + 1, { |step|
			var facing, note, theta;
			note = startNote + (span * step / samples);
			theta = (note * 2pi / 12) + (7.degrad);
			facing = sin(theta);
			[Point(radius * cos(theta), (depth * facing) + (rise * (note - startNote))), facing];
		});
		minY = maths[0][0].y;
		maxY = maths[0][0].y;
		maths.do({ |sample|
			minY = minY.min(sample[0].y);
			maxY = maxY.max(sample[0].y);
		});
		midY = (minY + maxY) / 2;
		centre = Point(bounds.width / 2, bounds.height / 2);
		prPoints = maths.collect({ |sample|
			Point(centre.x + sample[0].x, centre.y - (sample[0].y - midY));
		});
		prFacings = maths.collect({ |sample|
			sample[1];
		});
		prBeadRadius = radius * 6 / 350;
		prBeads = Array.fill(this.prNoteCount, { |index|
			var facing, note, theta, x, y;
			note = startNote + index;
			theta = (note * 2pi / 12) + (7.degrad);
			facing = sin(theta);
			x = radius * cos(theta);
			y = (depth * facing) + (rise * (note - startNote));
			[Point(centre.x + x, centre.y - (y - midY)), facing];
		});
	}

	prCacheSpiral {
		var centre, centreAngle, hole, margin, maxRadius, noteCount, notesPerTurn, pitch, radialInset, segments, side, upperThickness;
		var bounds;
		bounds = prUserView.bounds;
		margin = 18;
		hole = 22;
		notesPerTurn = 12;
		upperThickness = 0.5;
		segments = 14;
		side = bounds.width.min(bounds.height);
		if (side <= ((margin * 2) + hole), { ^this });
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

	prDrawGrid {
		if (prPoints.isNil, { ^this });
		prPoints.do({ |rect, index|
			Pen.fillColor = if (prHeld[index] > 0, { litColour }, { restingColour });
			Pen.fillRect(rect);
		});
	}

	prDrawHelix {
		if (prPoints.isNil or: { prPoints.size < 2 }, { ^this });
		Pen.width = 2;
		(prPoints.size - 1).do({ |index|
			Pen.strokeColor = this.prHelixColour(prFacings[index]);
			Pen.moveTo(prPoints[index]);
			Pen.lineTo(prPoints[index + 1]);
			Pen.stroke;
		});
		if (prBeads.isNil, { ^this });
		prBeads.do({ |bead, index|
			var point;
			point = bead[0];
			Pen.fillColor = if (prHeld[index] > 0, { litColour }, { this.prHelixColour(bead[1]) });
			Pen.fillOval(Rect(
				point.x - prBeadRadius,
				point.y - prBeadRadius,
				prBeadRadius * 2,
				prBeadRadius * 2
			));
		});
	}

	prDrawSpiral {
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

	prHelixColour {
		|facing|
		^restingColour.blend(prHelixDark, (facing + 1) * 0.5);
	}

	prSelectShape {
		|shape|
		prShape = shape;
		if (prShowing, {
			this.prCacheGeometry;
			prUserView.refresh;
		});
	}
}
