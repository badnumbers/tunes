NudgeCommand : Command {
	afterImage {
		|args, before|
		var image;
		if (before.isNil, { ^nil });
		image = IdentityDictionary.new;
		before.keysDo({
			|note|
			if (note.respondsTo(\timeImage), {
				image.put(note, note.timeImage);
			});
		});
		if (image.size == 0, { ^nil });
		^image;
	}

	beforeImage {
		|args|
		var direction, image, spacing;
		spacing = this.prGridSpacing(args[\resolution]);
		if (spacing.isNil, { ^nil });
		direction = this.prNudgeDirection(args[\direction]);
		if (direction.isNil, { ^nil });
		image = IdentityDictionary.new;
		this.prEachNote(args, { |note|
			var snapshot;
			if (note.respondsTo(\timeImageIfNudged), {
				snapshot = note.timeImageIfNudged(spacing, direction);
				if (snapshot.notNil, {
					image.put(note, snapshot);
				});
			});
		});
		if (image.size == 0, { ^nil });
		^image;
	}

	execute {
		|args|
		var direction, spacing;
		spacing = this.prGridSpacing(args[\resolution]);
		if (spacing.isNil, { ^this });
		direction = this.prNudgeDirection(args[\direction]);
		if (direction.isNil, { ^this });
		this.prEachNote(args, { |note|
			if (direction == -1, {
				if (note.respondsTo(\nudgeLeft), {
					note.nudgeLeft(spacing);
				});
			}, {
				if (note.respondsTo(\nudgeRight), {
					note.nudgeRight(spacing);
				});
			});
		});
	}

	*new {
		^super.new("nudge", [
			Parameter("selectedNotes", Array),
			Parameter("direction", String, constraint: ["left", "right"]),
			Parameter("resolution", Integer, constraint: { |v| v.inclusivelyBetween(1, 16) })
		]);
	}

	prEachNote {
		|args, func|
		var selectedNotes;
		selectedNotes = args[\selectedNotes] ? [];
		selectedNotes.do(func);
	}

	prGridSpacing {
		|resolution|
		if (resolution.isNil, { ^nil });
		if (resolution.isKindOf(Integer).not, { ^nil });
		if (resolution.inclusivelyBetween(1, 16).not, { ^nil });
		^(1.0 / resolution);
	}

	prNudgeDirection {
		|direction|
		if (direction == "left", { ^-1 });
		if (direction == "right", { ^1 });
		^nil;
	}

	restore {
		|image|
		if (image.isNil, { ^this });
		image.keysValuesDo({
			|note, previous|
			if (note.respondsTo(\restoreTimeImage), {
				note.restoreTimeImage(previous);
			});
		});
	}
}
