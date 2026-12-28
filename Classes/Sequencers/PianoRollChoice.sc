PianoRollChoice {
	var prEnd;
	var prOptions;
	var prParentOption;
	var prShowingIndex;
	var prSource;
	var prStart;

	addOption {
		|option|
		Validator.validateMethodParameterType(option, PianoRollOption, "option", "PianoRollChoice", "addOption");
		prOptions = prOptions.add(option);
		prShowingIndex = prOptions.size - 1;
	}

	containsBeat {
		|beat|
		^(prStart <= beat) && (beat < prEnd);
	}

	end {
		^prEnd;
	}

	init {
		|start, end|
		prStart = start;
		prEnd = end;
		prOptions = [];
		prParentOption = nil;
		prShowingIndex = 0;
	}

	*new {
		|start, end|
		Validator.validateMethodParameterType(start, Number, "start", "PianoRollChoice", "new");
		Validator.validateMethodParameterType(end, Number, "end", "PianoRollChoice", "new");
		if (end <= start, {
			Error(format("The end parameter provided to PianoRollChoice.new must be greater than start. The value % was provided.", end)).throw;
		});
		^super.new.init(start, end);
	}

	options {
		^prOptions.copy;
	}

	parentOption {
		^prParentOption;
	}

	prRestore {
		|entry|
		prShowingIndex = entry[\showingIndex];
		entry[\options].do({
			|optEntry|
			optEntry[\option].notes_(optEntry[\notes].copy);
			optEntry[\option].choices_(optEntry[\choices].copy);
			optEntry[\choices].do({
				|child|
				child.prSetParent(optEntry[\option]);
			});
		});
	}

	prSetParent {
		|option|
		prParentOption = option;
	}

	showingIndex {
		^prShowingIndex;
	}

	showingIndex_ {
		|index|
		Validator.validateMethodParameterType(index, Integer, "index", "PianoRollChoice", "showingIndex_");
		if (index < 0 or: { index >= prOptions.size }, {
			Error(format("The index parameter provided to PianoRollChoice.showingIndex_ must be an option index. The value % was provided.", index)).throw;
		});
		prShowingIndex = index;
	}

	showingOption {
		^prOptions[prShowingIndex];
	}

	source {
		^prSource;
	}

	source_ {
		|source|
		Validator.validateMethodParameterType(source, Event, "source", "PianoRollChoice", "source_", allowNil: true);
		prSource = source;
	}

	start {
		^prStart;
	}
}
