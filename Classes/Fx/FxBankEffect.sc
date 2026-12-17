FxBankEffect {
	var <ndefId;
	var prControlMappings;
	var prControlsContainer;
	var prEnabledCheckBox;
	var prEverythingContainer;
	var prFxBankSynth;
	var prNdefFunction;
	var prNextKnobColour;
	var prTempo;

	free {
		var ndef;
		ndef = Ndef(ndefId);
		ndef.clear(0.02);
		ndef.proxyspace.envir.removeAt(ndefId);
	}

	init {
		|fxBankSynth, effectNdefId|
		var palette, removeButton;
		prFxBankSynth = fxBankSynth;
		ndefId = effectNdefId;
		Ndef(ndefId).fadeTime = 0.02;
		palette = GuiPalette.default;
		prControlMappings = Dictionary.new;
		prNextKnobColour = 0;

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
				// Controls. Knobs register themselves while this view is built.
				prControlsContainer = this.prRenderControlsView().visible_(true)
			)
		);

		prControlMappings.keys.do({
			|key|
			var mapping;
			mapping = prControlMappings[key];
			Ndef(ndefId).set(key, mapping[\spec].map(mapping[\control].value));
			if (mapping[\control].action.isNil, {
				mapping[\control].action_({
					Ndef(ndefId).set(key, mapping[\spec].map(mapping[\control].value));
				});
			});
		});
	}

	isSelected {
		^prEnabledCheckBox.value;
	}

	*menuEffects {
		var effects;
		effects = this.allSubclasses.select(_.showsInMenu).sort({ |a, b| a.title < b.title });
		^effects;
	}

	*new {
		|fxBankSynth, effectNdefId|
		Validator.validateMethodParameterType(fxBankSynth,FxBankSynth,"fxBankSynth","FxBankEffect","new");
		Validator.validateMethodParameterType(effectNdefId,Symbol,"effectNdefId","FxBankEffect","new");
		^super.new.init(fxBankSynth, effectNdefId);
	}

	prBind {
		|name, control, spec|
		Validator.validateMethodParameterType(name, Symbol, "name", "FxBankEffect", "prBind");
		Validator.validateMethodParameterType(control, View, "control", "FxBankEffect", "prBind");
		Validator.validateMethodParameterType(spec, [ControlSpec, FxBankChoiceSpec], "spec", "FxBankEffect", "prBind");
		prControlMappings.put(name, Dictionary.with(*[\control -> control, \spec -> spec]));
	}

	prControlsStrip {
		|columns|
		var items, palette, strip;
		Validator.validateMethodParameterType(columns, Array, "columns", "FxBankEffect", "prControlsStrip");
		palette = GuiPalette.default;
		items = columns.copy.add([nil, s: 1]);
		strip = View().maxHeight_(300).background_(palette.colour1).layout_(HLayout(*items));
		^strip;
	}

	prKnob {
		|name, label, spec, position|
		var colours, column, knob;
		Validator.validateMethodParameterType(name, Symbol, "name", "FxBankEffect", "prKnob");
		Validator.validateMethodParameterType(label, String, "label", "FxBankEffect", "prKnob");
		Validator.validateMethodParameterType(spec, ControlSpec, "spec", "FxBankEffect", "prKnob");
		Validator.validateMethodParameterType(position, SimpleNumber, "position", "FxBankEffect", "prKnob");
		if ((position < 0) || (position > 1), {
			Error(format("The position parameter provided to FxBankEffect.prKnob must be between 0 and 1. The value % was provided.", position)).throw;
		});
		colours = this.prKnobLabelColours(prNextKnobColour);
		prNextKnobColour = prNextKnobColour + 1;
		knob = Knob().mode_(\vert).value_(position).minSize_(80@80).maxSize_(80@80);
		this.prBind(name, knob, spec);
		column = VLayout(
			knob,
			StaticText().string_(label).align_(\center).stringColor_(colours[1]).minSize_(80@20).maxSize_(80@20).background_(colours[0])
		);
		^column;
	}

	prKnobLabelColours {
		|index|
		var background, colours, foreground, palette;
		palette = GuiPalette.default;
		background = [palette.colour2, palette.colour3, palette.colour4, palette.colour5, palette.colour1].wrapAt(index);
		foreground = palette.extreme2;
		if ((background == palette.colour4) || (background == palette.colour5), {
			foreground = palette.extreme1;
		});
		colours = [background, foreground];
		^colours;
	}

	// Each entry is [name, label, spec, position]. Position is 0 to 1 for a knob and a menu index for an FxBankChoiceSpec.
	*controlProperties {
		^[];
	}

	prRenderControlsView {
		var columns, properties, strip;
		properties = this.class.controlProperties;
		Validator.validateMethodParameterType(properties, Array, "properties", "FxBankEffect", "prRenderControlsView");
		columns = properties.collect({
			|knobProperties|
			Validator.validateMethodParameterType(knobProperties, Array, "knobProperties", "FxBankEffect", "prRenderControlsView");
			if (knobProperties.size != 4, {
				Error(format("Each entry from FxBankEffect.controlProperties must be an array of name, label, spec, and position. The value % was provided.", knobProperties)).throw;
			});
			this.prKnob(knobProperties[0], knobProperties[1], knobProperties[2], knobProperties[3]);
		});
		strip = this.prControlsStrip(columns);
		^strip;
	}

	*showsInMenu {
		^true;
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

	*title {
		^"Unnamed effect";
	}

	view {
		^prEverythingContainer;
	}

	applySynthValues {
		|values|
		Validator.validateMethodParameterType(values, Event, "values", "FxBankEffect", "applySynthValues", allowNil: true);
		if (values.isNil, { ^this });
		values.keysValuesDo({
			|key, value|
			this.prApplySynthValue(key, value);
		});
	}

	*mapsSynthValue {
		|name, value|
		var prop, spec;
		Validator.validateMethodParameterType(name, Symbol, "name", "FxBankEffect", "mapsSynthValue");
		Validator.validateMethodParameterType(value, SimpleNumber, "value", "FxBankEffect", "mapsSynthValue");
		prop = this.prControlProperty(name);
		if (prop.isNil, { ^false });
		spec = prop[2];
		if (spec.isKindOf(FxBankChoiceSpec), {
			^(spec.mapsValue(value));
		});
		if (spec.isKindOf(ControlSpec), {
			^(value >= spec.minval and: { value <= spec.maxval });
		});
		^false;
	}

	prApplySynthValue {
		|name, value|
		var mapping, position, prop;
		prop = this.class.prControlProperty(name);
		if (prop.isNil, {
			warn(format("%: % is not a parameter. Ignoring it.", this.class.name, name));
			^this;
		});
		Validator.validateMethodParameterType(value, SimpleNumber, "value", "FxBankEffect", "prApplySynthValue");
		mapping = prControlMappings[name];
		if (mapping.isNil, {
			Error(format("% has no control named %.", this.class.name, name)).throw;
		});
		if (this.class.mapsSynthValue(name, value), {
			position = mapping[\spec].unmap(value);
		}, {
			warn(format("%: % value % is not a control value. Using the default.", this.class.name, name, value));
			position = prop[3];
		});
		mapping[\control].valueAction_(position);
	}

	*prControlProperty {
		|name|
		^(this.controlProperties.detect({
			|entry|
			entry[0] == name
		}));
	}

	selected_ {
		|isSelected|
		Validator.validateMethodParameterType(isSelected, Boolean, "isSelected", "FxBankEffect", "selected_");
		prEnabledCheckBox.value_(isSelected);
		prControlsContainer.visible_(isSelected);
	}

	synthValues {
		var event;
		event = Event.new;
		this.class.controlProperties.do({
			|prop|
			var mapping, name;
			name = prop[0];
			mapping = prControlMappings[name];
			event.put(name, mapping[\spec].map(mapping[\control].value));
		});
		^event;
	}
}
