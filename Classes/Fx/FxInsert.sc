FxInsert {
	var prEffectClass;
	var prEnabled;
	var prValues;

	effectClass {
		^prEffectClass;
	}

	enabled {
		^prEnabled;
	}

	init {
		|effectClass, values, enabled|
		prEffectClass = effectClass;
		prEnabled = enabled;
		prValues = values;
	}

	*new {
		|effectClass, values, enabled = true|
		var cleaned;
		Validator.validateMethodParameterType(effectClass, Class, "effectClass", "FxInsert", "new");
		if (FxBankEffect.menuEffects.includes(effectClass).not, {
			Error(format("The effectClass parameter provided to FxInsert.new must be one of %. The value % was provided.", FxBankEffect.menuEffects, effectClass)).throw;
		});
		Validator.validateMethodParameterType(values, Event, "values", "FxInsert", "new", allowNil: true);
		Validator.validateMethodParameterType(enabled, Boolean, "enabled", "FxInsert", "new");
		cleaned = Event.new;
		if (values.notNil, {
			values.keysValuesDo({
				|key, value|
				if (key.isKindOf(Symbol).not, {
					Error(format("The values parameter provided to FxInsert.new must use Symbol keys. The value % was provided.", key)).throw;
				});
				if (key == \tempo, {
					warn("FxInsert: tempo follows the sequencer and is not stored on an effect.");
				}, {
					if (effectClass.prControlProperty(key).isNil, {
						warn(format("FxInsert: % has no parameter %. Ignoring it.", effectClass.name, key));
					}, {
						Validator.validateMethodParameterType(value, SimpleNumber, "values", "FxInsert", "new");
						cleaned.put(key, value);
					});
				});
			});
		});
		^super.new.init(effectClass, cleaned, enabled);
	}

	values {
		^prValues.copy;
	}
}
