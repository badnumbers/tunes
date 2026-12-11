(
var startNote = 0;
var endNote = 127;
var viewSize = 960;
var margin = 18;
var radius, depth, rise, samples, span, centre, minY, maxY, midY, beadRadius;
var background, lightColour, darkColour, colourAt, sampleAt, maths, points, facings, beads, window, view;

radius = (viewSize / 2) - margin;
// Depth and rise fit notes 0–127 in a square when the helix is turned by 7 degrees.
depth = radius * 33 / 350;
rise = (radius - depth) * 2 / 127;
span = endNote - startNote;
samples = span * 6;
centre = Point(viewSize / 2, viewSize / 2);
background = Color.fromHexString("#101114");
lightColour = Color.fromHexString("#f7f5f0");
darkColour = Color.fromHexString("#4a453c");
beadRadius = radius * 6 / 350;

colourAt = { |facing|
	// Positive sine is the near side. Paint that side dark.
	lightColour.blend(darkColour, (facing + 1) * 0.5);
};

sampleAt = { |note|
	var theta, x, y, facing;
	// One turn per octave, rotated 7 degrees so the near and far sides do not share a column.
	// Positive sine is the near side: the look-down tilt lifts it.
	theta = (note * 2pi / 12) + (7.degrad);
	facing = sin(theta);
	x = radius * cos(theta);
	y = (depth * facing) + (rise * (note - startNote));
	[Point(x, y), facing];
};

maths = Array.fill(samples + 1, { |step|
	sampleAt.(startNote + (span * step / samples));
});
minY = maths[0][0].y;
maxY = maths[0][0].y;
maths.do({ |sample|
	minY = minY.min(sample[0].y);
	maxY = maxY.max(sample[0].y);
});
midY = (minY + maxY) / 2;
points = maths.collect({ |sample|
	Point(centre.x + sample[0].x, centre.y - (sample[0].y - midY));
});
facings = maths.collect({ |sample|
	sample[1];
});
beads = (startNote..endNote).collect({ |note|
	var sample;
	sample = sampleAt.(note);
	[
		Point(centre.x + sample[0].x, centre.y - (sample[0].y - midY)),
		sample[1]
	];
});

window = Window("Helix coil", Rect(80, 40, viewSize, viewSize)).front;
window.view.background = background;
view = UserView(window, Rect(0, 0, viewSize, viewSize))
.background_(background)
.focusColor_(Color.clear)
.drawFunc_({
	Pen.width = 2;
	(points.size - 1).do({ |index|
		Pen.strokeColor = colourAt.(facings[index]);
		Pen.moveTo(points[index]);
		Pen.lineTo(points[index + 1]);
		Pen.stroke;
	});
	beads.do({ |bead|
		var point;
		point = bead[0];
		Pen.fillColor = colourAt.(bead[1]);
		Pen.fillOval(Rect(
			point.x - beadRadius,
			point.y - beadRadius,
			beadRadius * 2,
			beadRadius * 2
		));
	});
});
)
