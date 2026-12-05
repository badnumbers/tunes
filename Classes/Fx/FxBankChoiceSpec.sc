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
