FxBankEffect {
	var <ndefId;
	var prControlMappings;
	var prControlsContainer;
	var prEnabledCheckBox;
	var prEverythingContainer;
	var prFxBankSynth;
	var prNdefFunction;
	var prRenderControls;
	var prTempo;

	init {
		|fxBankSynth,uiContainer|
		var controlMappings;
		prFxBankSynth = fxBankSynth;
		ndefId = format("%_%",prFxBankSynth.synthConfig.id, this.class.name).asSymbol;
		Ndef(ndefId).fadeTime = 0.02;

		prRenderControls = {
			|fxBankSynth, uiContainer|
			var palette;
			palette = GuiPalette.default;
			uiContainer.add(prEverythingContainer = View().background_(palette.colour3).layout_(
				VLayout(
					// Title of effect and check box
					View().minHeight_(50).maxHeight_(50).background_(palette.colour4).layout_(
						HLayout(
							prEnabledCheckBox = CheckBox().action_({
								|checkBox|
								prControlsContainer.visible_(checkBox.value);
								prFxBankSynth.applyChain;
							}),
							StaticText().background_(palette.colour5).stringColor_(palette.extreme1).string_(this.prGetTitle())
						)
					),
					// Controls
					prControlsContainer = this.prRenderControlsView()
				)
			));
		};

		prRenderControls.value(fxBankSynth, uiContainer);
		prEverythingContainer.visible_(false);

		// You must do this AFTER calling prRenderControls
		// Otherwise the controls dictionary will get keys will nil values put into it, and it won't actually add them
		controlMappings = this.prGetControlMappings();

		// Map all defined controls to their synth parameters
		controlMappings.keys.do({
			|key|
			Ndef(ndefId).set(key, controlMappings[key][\mappingFunction].value(controlMappings[key][\control].value));
			if (controlMappings[key][\control].action.isNil,{
				controlMappings[key][\control].action_({
					Ndef(ndefId).set(key,controlMappings[key][\mappingFunction].value(controlMappings[key][\control].value));
				});
			});
		});
	}

	isSelected {
		^prEnabledCheckBox.value;
	}

	*new {
		|fxBankSynth,uiContainer|
		Validator.validateMethodParameterType(fxBankSynth,FxBankSynth,"fxBankSynth","FxBankEffect","new");
		Validator.validateMethodParameterType(uiContainer,VLayout,"uiContainer","FxBankEffect","new");
		^super.new.init(fxBankSynth,uiContainer);
	}

	shown_ {
		|bool|
		Validator.validateMethodParameterType(bool, Boolean, "bool", "FxBankEffect", "shown_");
		prEverythingContainer.visible_(bool);
	}

	startNdef {
		Ndef(ndefId, this.prNdefFunction);
	}

	tempo_ {
		|newTempo|
		Validator.validateMethodParameterType(newTempo, SimpleNumber, "newTempo", "FxBankEffect", "tempo_");
		if (newTempo <= 0, {
			Error(format("The newTempo parameter provided to FxBankEffect.tempo_ must be greater than 0. The value % was provided.", newTempo)).throw;
		});
		prTempo = newTempo;
		Ndef(ndefId).set(\tempo, prTempo);
	}
}








