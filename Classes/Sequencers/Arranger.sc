Arranger : SCViewHolder {
	var prCanvas;
	var prChips;
	var prOpenAction;
	var prPinned;
	var prStepOpenAction;
	var prQueue;
	var prSequencer;
	var prSequencerDocument;

	addSequence {
		|name|
		var chip, origin;
		Validator.validateMethodParameterType(name, Symbol, "name", "Arranger", "addSequence");
		if (prChips[name].notNil, {
			this.prRebuild(name);
			^this;
		});
		chip = this.prMakeChip(name);
		prChips[name] = chip;
		origin = prSequencer.chipOrigin(name);
		if (origin.notNil, {
			prPinned.add(name);
			this.prPlaceChip(chip, origin);
		}, {
			this.prPackUnpinned;
		});
		this.applyPlaying(prSequencer.playingId);
	}

	applyPlaying {
		|playingId|
		prChips.do({
			|chip|
			chip.applyPlaying(playingId);
		});
		if (prQueue.notNil, {
			prQueue.applyQueuePlaying(prSequencer.queuePlayingIndex);
		});
	}

	applyQueue {
		if (prQueue.notNil, {
			prQueue.applyQueue;
		});
	}

	applyOrigins {
		prChips.keysValuesDo({
			|id, chip|
			var origin;
			origin = prSequencer.chipOrigin(id);
			if (origin.notNil, {
				prPinned.add(id);
				this.prPlaceChip(chip, origin);
			}, {
				prPinned.remove(id);
			});
		});
		this.prPackUnpinned;
	}

	openAction_ {
		|action|
		Validator.validateMethodParameterType(action, Function, "action", "Arranger", "openAction_", allowNil: true);
		prOpenAction = action;
	}

	stepOpenAction_ {
		|action|
		Validator.validateMethodParameterType(action, Function, "action", "Arranger", "stepOpenAction_", allowNil: true);
		prStepOpenAction = action;
	}

	menuLabelsFor {
		|id|
		var sequence, synthClass;
		Validator.validateMethodParameterType(id, Symbol, "id", "Arranger", "menuLabelsFor");
		sequence = prSequencer.prSequenceAt(id);
		if (sequence.isNil, { ^[] });
		if (sequence.type == \composition, {
			^["Open Step-By-Step"];
		});
		synthClass = prSequencer.synthesizerClassFor(id);
		if (synthClass.notNil and: { synthClass.isDrumMachine }, {
			^["Open in Drum Programmer"];
		});
		^["Open in Piano Roll", "Open Step-By-Step"];
	}

	init {
		|sequencer, sequencerDocument|
		prSequencer = sequencer;
		prSequencerDocument = sequencerDocument;
		prChips = Dictionary.new;
		prPinned = IdentitySet.new;
		this.view = View().background_(GuiPalette.default.colour2);
		prCanvas = View(this.view).background_(GuiPalette.default.colour2);
		prQueue = ArrangerQueue(this.view, prSequencer);
		this.view.onResize_({
			this.prLayoutPanels;
			this.prClampPinned;
			this.prPackUnpinned;
		});
		this.applyQueue;
		^this;
	}

	*new {
		|sequencer, sequencerDocument|
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "Arranger", "new");
		Validator.validateMethodParameterType(sequencerDocument, SequencerDocument, "sequencerDocument", "Arranger", "new", allowNil: true);
		^super.new.init(sequencer, sequencerDocument);
	}

	prClamp {
		|chip, origin|
		var canvas, maxX, maxY;
		canvas = this.prCanvasBounds;
		maxX = (canvas.width - chip.bounds.width).max(0);
		maxY = (canvas.height - chip.bounds.height).max(0);
		^(origin.x.clip(canvas.left, canvas.left + maxX).round.asInteger) @ (origin.y.clip(canvas.top, canvas.top + maxY).round.asInteger);
	}

	prClampPinned {
		if (this.prViewReady.not, { ^this });
		prPinned.do({
			|id|
			var chip, origin;
			chip = prChips[id];
			origin = prSequencer.chipOrigin(id);
			if (chip.notNil and: { origin.notNil }, {
				chip.moveTo(this.prClamp(chip, origin));
			});
		});
	}

	prCommitDrag {
		|id, origin, pointer|
		var chip;
		if (this.prPointerOverQueue(pointer), {
			this.prAddToQueue(id);
			this.applyOrigins;
			^this;
		});
		chip = prChips[id];
		if (chip.notNil, {
			prSequencer.placeChip(id, this.prClamp(chip, origin));
		});
		if (prSequencerDocument.notNil, {
			prSequencerDocument.writeChipOrigins(prSequencer.chipOrigins);
		});
	}

	prPackUnpinned {
		var cursor, gap, margin, rowHeight, width;
		if (this.prViewReady.not, { ^this });
		margin = 10;
		gap = 10;
		width = this.prCanvasBounds.width;
		cursor = margin @ margin;
		rowHeight = 0;
		prSequencer.sequenceIds.do({
			|id|
			var chip;
			chip = prChips[id];
			if (chip.notNil and: { prPinned.includes(id).not }, {
				if ((cursor.x > margin) && { (cursor.x + chip.bounds.width) > width }, {
					cursor = margin @ (cursor.y + rowHeight + gap);
					rowHeight = 0;
				});
				chip.moveTo(cursor);
				rowHeight = max(rowHeight, chip.bounds.height);
				cursor = (cursor.x + chip.bounds.width + gap) @ cursor.y;
			});
		});
	}

	prPlaceChip {
		|chip, origin|
		if (this.prViewReady, {
			chip.moveTo(this.prClamp(chip, origin));
		}, {
			chip.moveTo(origin);
		});
	}

	prOpenPattern {
		|id|
		var placed, refusal, sequence, synthClass;
		sequence = prSequencer.prSequenceAt(id);
		if (sequence.isNil, {
			warn(format("Can't open sequence % in the piano roll.", id));
			^this;
		});
		synthClass = prSequencer.synthesizerClassFor(id);
		if (synthClass.notNil and: { synthClass.isDrumMachine }, {
			placed = DrumPattern.from(sequence.pattern, synthClass.drumMappings);
			if (placed.isNil, {
				"Only a finite Pbind, or a Ppar of equal-length Pbinds, using one kit note per voice on the 16th-note grid for a whole number of beats, can be opened in the drum programmer.".warn;
				^this;
			});
			if (prOpenAction.notNil, {
				prOpenAction.value(id, placed, prSequencer.midiChannelFor(id));
			});
			^this;
		});
		refusal = ViewablePattern.refusal(sequence);
		if (refusal == \composition, {
			"A composition can't be opened in the piano roll.".warn;
			^this;
		});
		if (refusal == \infinite, {
			"This pattern does not end, so it can't be opened in the piano roll.".warn;
			^this;
		});
		if (refusal.notNil, {
			"Only a Pbind, or a Ppar of Pbinds, made of constants and Pseqs can be opened in the piano roll.".warn;
			^this;
		});
		placed = PianoRollPattern.from(sequence.pattern);
		if (placed.isNil, { ^this });
		if (PianoRoll.durationIsLoadable(placed.duration).not, {
			"This pattern does not last a whole number of beats, so it can't be opened in the piano roll.".warn;
			^this;
		});
		if (prOpenAction.notNil, {
			prOpenAction.value(id, placed, prSequencer.midiChannelFor(id));
		});
	}

	prOpenStep {
		|id|
		var placed, sequence, synthClass;
		sequence = prSequencer.prSequenceAt(id);
		if (sequence.isNil, {
			warn(format("Can't open sequence % in the step-by-step player.", id));
			^this;
		});
		synthClass = prSequencer.synthesizerClassFor(id);
		if (synthClass.notNil and: { synthClass.isDrumMachine }, {
			"A drum-machine sequence can't be opened in the step-by-step player.".warn;
			^this;
		});
		placed = CompositionNotes.from(prSequencer, id);
		if (placed.isNil, { ^this });
		if (prStepOpenAction.notNil, {
			prStepOpenAction.value(id, placed);
		});
	}

	prShowMenu {
		|id|
		var labels;
		labels = this.menuLabelsFor(id);
		if (labels.isEmpty, { ^this });
		Menu(*labels.collect({
			|label|
			MenuAction(label, {
				if (label == "Open Step-By-Step", {
					this.prOpenStep(id);
				}, {
					this.prOpenPattern(id);
				});
			});
		})).front;
	}

	prSelectPattern {
		|id|
		if (prSequencerDocument.isNil, {
			warn(SequencerDocument.prPatternNotFoundWarning(id));
		}, {
			prSequencerDocument.selectPattern(id);
		});
	}

	prViewReady {
		var canvas;
		canvas = this.prCanvasBounds;
		^(canvas.width > 0 and: { canvas.height > 0 });
	}

	prMakeChip {
		|id|
		var chip, structure;
		structure = prSequencer.patternStructure(id);
		if (structure.isNil, {
			chip = PatternChip(this.view, prSequencer, id);
			chip.clickAction_({
				this.prSelectPattern(id);
			});
			chip.menuAction_({
				|selectedId|
				this.prShowMenu(selectedId);
			});
		}, {
			chip = CompositionChip(this.view, prSequencer, id, structure, {
				|selectedId|
				this.prSelectPattern(selectedId);
			});
			chip.menuAction_({
				|selectedId|
				this.prShowMenu(selectedId);
			});
		});
		chip.dragAction_({
			|origin, pointer|
			this.prCommitDrag(id, origin, pointer);
		});
		^chip;
	}

	prAddToQueue {
		|id|
		var items;
		items = prSequencer.queueItems;
		items = items.add((id: id, repeats: 1));
		prSequencer.queue(items);
	}

	prCanvasBounds {
		if (prCanvas.isNil, {
			^Rect(0, 0, this.view.bounds.width, this.view.bounds.height);
		});
		^prCanvas.bounds;
	}

	prLayoutPanels {
		var canvasWidth, height, queueWidth, width;
		width = this.view.bounds.width;
		height = this.view.bounds.height;
		queueWidth = 240;
		if (width <= queueWidth, {
			queueWidth = (width / 2).asInteger;
		});
		canvasWidth = (width - queueWidth).max(0);
		if (prCanvas.notNil, {
			prCanvas.bounds = Rect(0, 0, canvasWidth, height);
		});
		if (prQueue.notNil, {
			prQueue.view.bounds = Rect(canvasWidth, 0, queueWidth, height);
		});
	}

	prPointerOverQueue {
		|pointer|
		var bounds;
		if (pointer.isNil or: { prQueue.isNil }, { ^false });
		bounds = prQueue.view.bounds;
		^(pointer.x >= bounds.left and: { pointer.y >= bounds.top } and: { pointer.x < bounds.right } and: { pointer.y < bounds.bottom });
	}

	prRebuild {
		|id|
		var chip, origin;
		chip = prChips[id];
		origin = prSequencer.chipOrigin(id);
		if (chip.notNil, {
			chip.view.remove;
		});
		chip = this.prMakeChip(id);
		prChips[id] = chip;
		if (prPinned.includes(id) and: { origin.notNil }, {
			this.prPlaceChip(chip, origin);
		}, {
			this.prPackUnpinned;
		});
		this.applyPlaying(prSequencer.playingId);
	}
}
