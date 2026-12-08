(
var noteCount = 128;
var notesPerTurn = 12;
var viewSize = 960;
var captionHeight = 40;
var width = viewSize;
var height = viewSize + captionHeight;
var margin = 18;
var hole = 22;
// Spiral index 0 is the inside. Low MIDI notes sit on the outside, so each C
// (MIDI note 12k) lands on spiral index 7, and 7.5 puts that column at 12 o'clock.
var centreAngle = 7.5;
var maxRadius, pitch, centre, background, resting, lit;
var held, caption, draw, pointAt, segmentPoints, window, view, noteOnDef, noteOffDef;
var segments = 14;
var upperThickness = 0.5;

maxRadius = (viewSize / 2) - margin;
// One turn advances the radius by `pitch`. The lower spiral fills each segment.
// The upper spiral runs the full length of the segment and half its thickness.
pitch = (maxRadius - hole) / (1 + (noteCount / notesPerTurn));
centre = Point(viewSize / 2, viewSize / 2);
background = Color.fromHexString("#101114");
resting = Color.fromHexString("#f7f5f0");
lit = Color.fromHexString("#e39b2b");
held = Array.fill(noteCount, 0);
caption = "Play a MIDI note. Low notes are on the outside.";

pointAt = { |t, radius|
	var phi;
	// Reflected across the vertical axis, so pitch rises clockwise and the C column stays at 12 o'clock.
	phi = (t - centreAngle) * 2pi / notesPerTurn;
	Point(
		centre.x - (radius * sin(phi)),
		centre.y - (radius * cos(phi))
	)
};

segmentPoints = { |spiralIndex, radialInset, angularOutset = 0|
	var points, t0, t1, span;
	t0 = spiralIndex - angularOutset;
	t1 = spiralIndex + 1 + angularOutset;
	span = t1 - t0;
	points = Array.new((segments + 1) * 2);
	(segments + 1).do({ |step|
		var t;
		t = t0 + (step / segments * span);
		points.add(pointAt.(t, hole + (pitch * radialInset) + ((t / notesPerTurn) * pitch)));
	});
	(segments + 1).do({ |step|
		var t;
		t = t1 - (step / segments * span);
		points.add(pointAt.(t, hole + pitch - (pitch * radialInset) + ((t / notesPerTurn) * pitch)));
	});
	points
};

draw = {
	Pen.fillColor = background;
	Pen.fillRect(Rect(0, 0, width, height));
	noteCount.do({ |spiralIndex|
		var points;
		points = segmentPoints.(spiralIndex, 0);
		// Same colour as the window, so the lower spiral disappears into the background.
		Pen.fillColor = background;
		Pen.moveTo(points[0]);
		points.do({ |point, index|
			if (index > 0, { Pen.lineTo(point) });
		});
		Pen.lineTo(points[0]);
		Pen.fill;
	});
	noteCount.do({ |spiralIndex|
		var note, points;
		note = noteCount - 1 - spiralIndex;
		points = segmentPoints.(spiralIndex, (1 - upperThickness) / 2, 0.02);
		Pen.fillColor = if (held[note] > 0, { lit }, { resting });
		Pen.moveTo(points[0]);
		points.do({ |point, index|
			if (index > 0, { Pen.lineTo(point) });
		});
		Pen.lineTo(points[0]);
		Pen.fill;
	});
	Pen.stringCenteredIn(
		caption,
		Rect(0, viewSize, width, captionHeight),
		Font("DejaVu Sans", 13),
		Color.fromHexString("#c8c2b8")
	);
};

window = Window("Spiral keyboard", Rect(80, 40, width, height)).front;
window.view.background = background;
view = UserView(window, Rect(0, 0, width, height))
.background_(background)
.focusColor_(Color.clear)
.drawFunc_({ draw.value });

if (MIDIClient.initialized.not, {
	MIDIClient.init;
});
// One input port per source that was opened at init. Later sources have no port.
MIDIClient.sources.do({ |src, index|
	if (index < (MIDIClient.myinports ? 0), {
		MIDIIn.connect(index, src);
	});
});

noteOnDef = MIDIdef.noteOn(\spiralKeyboardNoteOn, { |veloc, note|
	if (note.inclusivelyBetween(0, noteCount - 1), {
		held[note] = held[note] + 1;
		{ view.refresh }.defer;
	});
});
noteOffDef = MIDIdef.noteOff(\spiralKeyboardNoteOff, { |veloc, note|
	if (note.inclusivelyBetween(0, noteCount - 1), {
		held[note] = (held[note] - 1).max(0);
		{ view.refresh }.defer;
	});
});
window.onClose_({
	noteOnDef.free;
	noteOffDef.free;
});
)
