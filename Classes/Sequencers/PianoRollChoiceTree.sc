PianoRollChoiceTree {
	var prCopyNote;
	var prRoot;
	var prGrid = 1;
	var prLoopEnd;

	acceptsSpan {
		|start, end|
		var span;
		span = this.prSnappedSpan(start, end);
		if (span.isNil, { ^false });
		start = span[0];
		end = span[1];
		if (end <= start, { ^false });
		^this.allChoices.every({
			|choice|
			this.prCuts(choice, start, end).not;
		});
	}

	allChoices {
		var choices;
		choices = List.new;
		this.prCollectChoices(prRoot, choices);
		^choices.asArray;
	}

	allNotes {
		var notes;
		notes = List.new;
		this.prCollectNotes(prRoot, notes);
		^notes.asArray;
	}

	applySpan {
		|start, end|
		var exact, parent, span;
		span = this.prSnappedSpan(start, end);
		if (span.isNil, { ^false });
		start = span[0];
		end = span[1];
		if (this.acceptsSpan(start, end).not, {
			if (end <= start, {
				"PianoRollChoiceTree: the span snaps to a single grid line, so no choice was made.".warn;
			}, {
				"PianoRollChoiceTree: the span cuts through an existing choice, so no choice was made.".warn;
			});
			^false;
		});
		exact = this.prExactChoice(start, end);
		if (exact.notNil, {
			this.prAddShallowOption(exact);
			^true;
		});
		parent = this.prAttachmentOption(start, end);
		this.prCreateChoice(parent, start, end);
		^true;
	}

	capture {
		^(
			rootNotes: prRoot.notes.copy,
			rootChoices: prRoot.choices.copy,
			choices: this.allChoices.collect({
				|choice|
				(
					choice: choice,
					parent: choice.parentOption,
					showingIndex: choice.showingIndex,
					options: choice.options.collect({
						|option|
						(
							option: option,
							notes: option.notes.copy,
							choices: option.choices.copy
						)
					})
				)
			})
		);
	}

	init {
		|copyNote, grid|
		prCopyNote = copyNote;
		prGrid = grid;
		prRoot = PianoRollOption();
	}

	loopEnd {
		^prLoopEnd;
	}

	loopEnd_ {
		|loopEnd|
		Validator.validateMethodParameterType(loopEnd, SimpleNumber, "loopEnd", "PianoRollChoiceTree", "loopEnd_", allowNil: true);
		if (loopEnd.isNil, {
			prLoopEnd = nil;
			^this;
		});
		if (loopEnd < 0, {
			Error(format("The loopEnd parameter provided to PianoRollChoiceTree.loopEnd_ must be at least 0. The value % was provided.", loopEnd)).throw;
		});
		prLoopEnd = this.snap(loopEnd);
	}

	isShowingNote {
		|note|
		var found;
		found = false;
		this.visibleNotes.do({
			|item|
			if (item === note, { found = true });
		});
		^found;
	}

	*new {
		|copyNote, grid = 1|
		Validator.validateMethodParameterType(copyNote, Function, "copyNote", "PianoRollChoiceTree", "new", allowNil: true);
		Validator.validateMethodParameterType(grid, SimpleNumber, "grid", "PianoRollChoiceTree", "new");
		if (grid <= 0, {
			Error(format("The grid parameter provided to PianoRollChoiceTree.new must be greater than 0. The value % was provided.", grid)).throw;
		});
		^super.new.init(copyNote, grid);
	}

	owns {
		|note|
		var found;
		found = false;
		this.allNotes.do({
			|item|
			if (item === note, { found = true });
		});
		^found;
	}

	placeNew {
		|note|
		if (this.owns(note), { ^this });
		this.prOwner(prRoot, note.startTime).addNote(note);
	}

	prAddShallowOption {
		|choice|
		var option, visible;
		option = PianoRollOption();
		visible = this.prVisibleNotesInSpan(choice.showingOption, choice.start, choice.end);
		visible.do({
			|note|
			option.addNote(this.prCopy(note));
		});
		choice.addOption(option);
	}

	prAttachmentOption {
		|start, end|
		var found, option;
		option = prRoot;
		found = true;
		while { found } {
			var next;
			found = false;
			next = nil;
			option.choices.do({
				|choice|
				var equal, wholly;
				wholly = (choice.start <= start) && (end <= choice.end);
				equal = (choice.start == start) && (choice.end == end);
				if (wholly && equal.not, {
					next = choice.showingOption;
					found = true;
				});
			});
			if (found, { option = next });
		};
		^option;
	}

	prClearLinks {
		this.allChoices.do({
			|choice|
			choice.prSetParent(nil);
			choice.options.do({
				|option|
				option.notes_([]);
				option.choices_([]);
			});
		});
		prRoot.notes_([]);
		prRoot.choices_([]);
	}

	prCollectChoices {
		|option, choices|
		option.choices.do({
			|choice|
			choices.add(choice);
			choice.options.do({
				|child|
				this.prCollectChoices(child, choices);
			});
		});
	}

	prCollectNotes {
		|option, notes|
		option.notes.do({ |note| notes.add(note) });
		option.choices.do({
			|choice|
			choice.options.do({
				|child|
				this.prCollectNotes(child, notes);
			});
		});
	}

	prCollectRows {
		|option, depth, rows|
		var ordered;
		if (option.choices.size == 0, { ^this });
		while { rows.size <= depth } {
			rows.add(List.new);
		};
		ordered = option.choices.copy.sort({ |a, b| a.start < b.start });
		ordered.do({
			|choice|
			rows[depth].add(choice);
			this.prCollectRows(choice.showingOption, depth + 1, rows);
		});
	}

	prCollectShowing {
		|option, options|
		options.add(option);
		option.choices.do({
			|choice|
			this.prCollectShowing(choice.showingOption, options);
		});
	}

	prCollectVisible {
		|option, notes|
		option.notes.do({ |note| notes.add(note) });
		option.choices.do({
			|choice|
			this.prCollectVisible(choice.showingOption, notes);
		});
	}

	prCopy {
		|note|
		if (prCopyNote.notNil, { ^prCopyNote.value(note) });
		^(
			startTime: note.startTime,
			stopTime: note.stopTime,
			noteNumber: note.noteNumber,
			velocity: note.velocity,
			partNumber: note.partNumber
		);
	}

	prDepth {
		|choice|
		var depth, option;
		depth = 0;
		option = choice.parentOption;
		while { option.notNil and: { option !== prRoot } } {
			var parent;
			parent = this.prParentChoice(option);
			if (parent.isNil, { ^depth });
			depth = depth + 1;
			option = parent.parentOption;
		};
		^depth;
	}

	prExactChoice {
		|start, end|
		var best, bestDepth, stored;
		stored = this.allChoices.detect({
			|choice|
			(choice.start == start) && (choice.end == end);
		});
		if (prLoopEnd.isNil or: { stored.notNil }, { ^stored });
		best = nil;
		bestDepth = -1;
		this.prShowingChoices.do({
			|choice|
			var visibleEnd;
			visibleEnd = this.prVisibleEnd(choice);
			if (visibleEnd.notNil and: { (choice.start == start) and: { visibleEnd == end } }, {
				var depth;
				depth = this.prDepth(choice);
				if (depth > bestDepth, {
					best = choice;
					bestDepth = depth;
				});
			});
		});
		^best;
	}

	prCreateChoice {
		|parent, start, end|
		var choice, contained, movedNotes, option1, option2, visible;
		visible = this.prVisibleNotesInSpan(parent, start, end);
		contained = parent.choices.select({
			|item|
			(item.start >= start) && (item.end <= end);
		});
		movedNotes = parent.notes.select({
			|note|
			var beat;
			beat = note.startTime;
			(beat >= start) && (beat < end);
		});
		option1 = PianoRollOption();
		option2 = PianoRollOption();
		movedNotes.do({
			|note|
			parent.removeNote(note);
			option1.addNote(note);
		});
		contained.do({
			|item|
			parent.removeChoice(item);
			option1.addChoice(item);
		});
		visible.do({
			|note|
			option2.addNote(this.prCopy(note));
		});
		choice = PianoRollChoice(start, end);
		choice.addOption(option1);
		choice.addOption(option2);
		parent.addChoice(choice);
	}

	prCuts {
		|choice, start, end|
		var contained, contains, equal, overlaps;
		overlaps = (start < choice.end) && (choice.start < end);
		if (overlaps.not, { ^false });
		equal = (start == choice.start) && (end == choice.end);
		if (equal, { ^false });
		contains = (start <= choice.start) && (choice.end <= end);
		contained = (choice.start <= start) && (end <= choice.end);
		^(contains.not && contained.not);
	}

	prFindOwner {
		|option, note|
		var found;
		found = nil;
		option.notes.do({
			|item|
			if (item === note, { found = option });
		});
		if (found.notNil, { ^found });
		option.choices.do({
			|choice|
			choice.options.do({
				|child|
				var owner;
				owner = this.prFindOwner(child, note);
				if (owner.notNil, { found = owner });
			});
		});
		^found;
	}

	prIsShowing {
		|option|
		var found;
		found = false;
		this.prShowingOptions.do({
			|item|
			if (item === option, { found = true });
		});
		^found;
	}

	prParentChoice {
		|option|
		var found;
		found = nil;
		this.allChoices.do({
			|choice|
			choice.options.do({
				|item|
				if (item === option, { found = choice });
			});
		});
		^found;
	}

	prOwner {
		|option, start|
		var child;
		child = nil;
		option.choices.do({
			|choice|
			if (choice.containsBeat(start), { child = choice });
		});
		if (child.isNil, { ^option });
		^this.prOwner(child.showingOption, start);
	}

	prRemoveFrom {
		|option, note|
		option.removeNote(note);
		option.choices.do({
			|choice|
			choice.options.do({
				|child|
				this.prRemoveFrom(child, note);
			});
		});
	}

	prShowingChoices {
		var choices;
		choices = List.new;
		this.visibleRows.do({
			|row|
			row.do({ |choice| choices.add(choice) });
		});
		^choices.asArray;
	}

	prShowingOptions {
		var options;
		options = List.new;
		this.prCollectShowing(prRoot, options);
		^options.asArray;
	}

	prSnappedSpan {
		|start, end|
		if (start.isNil or: { end.isNil }, { ^nil });
		if (start.isKindOf(Number).not or: { end.isKindOf(Number).not }, { ^nil });
		^[this.snap(start), this.snap(end)];
	}

	prVisibleEnd {
		|choice|
		if (prLoopEnd.isNil, { ^choice.end });
		if (choice.start >= prLoopEnd, { ^nil });
		^(choice.end.min(prLoopEnd));
	}

	prVisibleNotesInSpan {
		|option, start, end|
		var notes;
		notes = List.new;
		option.notes.do({
			|note|
			var beat;
			beat = note.startTime;
			if ((beat >= start) && (beat < end), { notes.add(note) });
		});
		option.choices.do({
			|choice|
			if ((choice.start < end) && (start < choice.end), {
				this.prVisibleNotesInSpan(choice.showingOption, start, end).do({
					|note|
					notes.add(note);
				});
			});
		});
		^notes.asArray;
	}

	rehome {
		|note|
		var direct, owner;
		direct = this.prFindOwner(prRoot, note);
		if (direct.isNil, { ^this });
		if (this.prIsShowing(direct).not, { ^this });
		owner = this.prOwner(prRoot, note.startTime);
		if (direct === owner, { ^this });
		direct.removeNote(note);
		owner.addNote(note);
	}

	rehomeVisible {
		this.prShowingOptions.do({
			|option|
			option.notes.copy.do({ |note| this.rehome(note) });
		});
	}

	removeNote {
		|note|
		this.prRemoveFrom(prRoot, note);
	}

	restore {
		|image|
		this.prClearLinks;
		prRoot.notes_(image[\rootNotes].copy);
		prRoot.choices_(image[\rootChoices].copy);
		image[\rootChoices].do({ |choice| choice.prSetParent(prRoot) });
		image[\choices].do({ |entry| entry[\choice].prRestore(entry) });
	}

	root {
		^prRoot;
	}

	snap {
		|beat|
		Validator.validateMethodParameterType(beat, Number, "beat", "PianoRollChoiceTree", "snap");
		^((beat / prGrid).round * prGrid);
	}

	visibleNotes {
		var notes;
		notes = List.new;
		this.prCollectVisible(prRoot, notes);
		^notes.asArray;
	}

	visibleRows {
		var rows;
		rows = List.new;
		this.prCollectRows(prRoot, 0, rows);
		^rows.collect({
			|row|
			row.asArray.sort({ |a, b| a.start < b.start });
		}).asArray;
	}
}
