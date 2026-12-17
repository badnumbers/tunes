FxBankChoiceSpec {
	var prChoices;

	init {
		|choices|
		prChoices = choices.copy;
	}

	map {
		|value|
		Validator.validateMethodParameterType(value, SimpleNumber, "value", "FxBankChoiceSpec", "map");
		^prChoices.clipAt(value.asInteger);
	}

	mapsValue {
		|value|
		var matches;
		Validator.validateMethodParameterType(value, SimpleNumber, "value", "FxBankChoiceSpec", "mapsValue");
		matches = 0;
		prChoices.do({
			|choice|
			var tolerance;
			tolerance = 1e-6.max(1e-4 * choice.abs);
			if ((choice - value).abs <= tolerance, {
				matches = matches + 1;
			});
		});
		^(matches == 1);
	}

	*new {
		|choices|
		Validator.validateMethodParameterType(choices, Array, "choices", "FxBankChoiceSpec", "new");
		if (choices.isEmpty, {
			Error(format("The choices parameter provided to FxBankChoiceSpec.new must contain at least one number. The value % was provided.", choices)).throw;
		});
		choices.do({
			|choice|
			Validator.validateMethodParameterType(choice, SimpleNumber, "choices", "FxBankChoiceSpec", "new");
		});
		^super.new.init(choices);
	}

	unmap {
		|value|
		var bestDistance, bestIndex;
		Validator.validateMethodParameterType(value, SimpleNumber, "value", "FxBankChoiceSpec", "unmap");
		bestIndex = 0;
		bestDistance = inf;
		prChoices.do({
			|choice, index|
			var distance;
			distance = (choice - value).abs;
			if (distance < bestDistance, {
				bestDistance = distance;
				bestIndex = index;
			});
		});
		^bestIndex;
	}
}
