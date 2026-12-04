FxBankEffect {
	var <ndefId;
	var prControlMappings;
	var prControlsContainer;
	var prEnabledCheckBox;
	var prEverythingContainer;
	var prFxBankSynth;
	var prNdefFunction;
	var prTempo;

	free {
		var ndef;
		ndef = Ndef(ndefId);
		ndef.clear(0.02);
		ndef.proxyspace.envir.removeAt(ndefId);
	}

	init {
		|fxBankSynth, effectNdefId|
		var controlMappings, palette, removeButton;
		prFxBankSynth = fxBankSynth;
		ndefId = effectNdefId;
		Ndef(ndefId).fadeTime = 0.02;
		palette = GuiPalette.default;

		removeButton = EnhancedButton().background_(palette.colour3).borderRadius_(3).borderWidth_(2).minSize_(30@30).maxSize_(30@30).font_(Font(size:16)).string_("X").stringColor_(palette.colour5).align_(\center).mouseEnterBorderColour_(palette.extreme2).mouseEnterStringColour_(palette.extreme2).mouseDownBackgroundColour_(palette.colour2);
		removeButton.mouseUpAction_({
			prFxBankSynth.removeEffect(this);
		});

		prEverythingContainer = View().background_(palette.colour3).layout_(
			VLayout(
				// Drag handle, check box, title of effect and remove button
				View().minHeight_(50).maxHeight_(50).background_(palette.colour4).layout_(
					HLayout(
						DragSource().string_("=").align_(\center).minSize_(30@30).maxSize_(30@30)
						.beginDragAction_({ ndefId })
						.dragLabel_(this.class.title),
						prEnabledCheckBox = CheckBox().value_(true).action_({
							|checkBox|
							prControlsContainer.visible_(checkBox.value);
							prFxBankSynth.applyChain;
						}),
						StaticText().background_(palette.colour5).stringColor_(palette.extreme1).string_(this.class.title),
						removeButton
					)
				),
				// Controls
				prControlsContainer = this.prRenderControlsView().visible_(true)
			)
		);

		// You must do this AFTER calling prRenderControlsView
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
		|fxBankSynth, effectNdefId|
		Validator.validateMethodParameterType(fxBankSynth,FxBankSynth,"fxBankSynth","FxBankEffect","new");
		Validator.validateMethodParameterType(effectNdefId,Symbol,"effectNdefId","FxBankEffect","new");
		^super.new.init(fxBankSynth, effectNdefId);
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

	view {
		^prEverythingContainer;
	}
}
