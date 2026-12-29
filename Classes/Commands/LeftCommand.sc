LeftCommand : Command {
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
		var delta, image;
		delta = this.prMoveDelta(args[\beats]);
		if (delta.isNil || { delta == 0 }, { ^nil });
		image = IdentityDictionary.new;
		this.prEachNote(args, { |note|
			if (this.prNoteWouldMove(note, delta), {
				image.put(note, note.timeImage);
			});
		});
		if (image.size == 0, { ^nil });
		^image;
	}

	execute {
		|args|
		var delta;
		delta = this.prMoveDelta(args[\beats]);
		if (delta.isNil || { delta == 0 }, { ^this });
		this.prEachNote(args, { |note|
			if (note.respondsTo(\moveTo) && { note.respondsTo(\startTime) && { note.respondsTo(\noteNumber) } }, {
				note.moveTo(note.startTime + delta, note.noteNumber);
			});
		});
	}

	*new {
		^super.new("left", [
			Parameter("selectedNotes", Array),
			Parameter("beats", SimpleNumber)
		]);
	}

	prEachNote {
		|args, func|
		var selectedNotes;
		selectedNotes = args[\selectedNotes] ? [];
		selectedNotes.do(func);
	}

	prMoveDelta {
		|beats|
		if (beats.isNil, { ^nil });
		if (beats.isKindOf(SimpleNumber).not, { ^nil });
		^beats.neg;
	}

	prNoteWouldMove {
		|note, delta|
		var newStart;
		if (note.respondsTo(\timeImage).not || { note.respondsTo(\startTime).not }, { ^false });
		newStart = (note.startTime + delta).max(0);
		^(newStart != note.startTime);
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
