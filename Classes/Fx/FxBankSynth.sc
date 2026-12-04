FxBankSynth {
	var prChainLayout;
	var prChainOn = false;
	var prEffects;
	var prEffectTypes;
	var prInputNdefId;
	var prInputSource;
	var prNextEffectNumber = 0;
	var prOutputNdefId;
	var prSetupHardwareSynth;
	var prSlots;
	var prSynthConfig;
	var prTempo;

	applyChain {
		var chain, idle;
		chain = if (prChainOn, {
			[prInputNdefId] ++ this.prSelectedEffects.collect({ |effect| effect.ndefId }) ++ [prOutputNdefId]
		}, {
			[]
		});
		idle = this.prAllNdefIds.reject({ |ndefId| chain.includes(ndefId) });
		if (chain.includes(prOutputNdefId).not && { Ndef(prOutputNdefId).isMonitoring }, {
			Ndef(prOutputNdefId).stop(0.02);
		});
		// A stopped proxy must not keep a proxy in \in: defining a source wakes every proxy its node map points at.
		idle.do({
			|ndefId|
			if (Ndef(ndefId).isPlaying, {
				Ndef(ndefId).free(0.02);
			});
			if (ndefId != prInputNdefId, {
				Ndef(ndefId).unset(\in);
			});
		});
		chain.do({
			|ndefId, index|
			if (index > 0, {
				Ndef(ndefId).set(\in, Ndef(chain[index - 1]));
			});
			if (Ndef(ndefId).isPlaying.not, {
				this.prStartNdef(ndefId);
			});
		});
		if (prChainOn && { Ndef(prOutputNdefId).isMonitoring.not }, {
			Ndef(prOutputNdefId).play(fadeTime: 0.02);
		});
	}

	init {
		|synthConfig,uiContainer|
		prEffectTypes = [FxBankGain,FxBankChorus,FxBankPowerChorus,FxBankDelay,FxBankNHHall,FxBankLPF,FxBankHPF];
		prEffects = [];
		prSlots = IdentityDictionary.new;
		prSynthConfig = synthConfig;
		prInputNdefId = format("%_in",prSynthConfig.id).asSymbol;
		prOutputNdefId = format("%_out",prSynthConfig.id).asSymbol;
		Ndef(prInputNdefId).fadeTime = 0.02;
		Ndef(prOutputNdefId).fadeTime = 0.02;
		if (prSynthConfig.inputBusChannels.size == 1, {
			prInputSource = {
				SoundIn.ar(prSynthConfig.inputBusChannels[0]) ! 2;
			};
		},{
			prInputSource = {
				SoundIn.ar(prSynthConfig.inputBusChannels);
			};
		});

		prSetupHardwareSynth = {
			|uiContainer|
			var logoView, headerLayout, channelLabelFunc, showGuiButton;
			var palette = GuiPalette.default;

			channelLabelFunc = {
				|label, value|
				View().layout_(VLayout(
					StaticText().string_(label).stringColor_(palette.colour5).align_(\left),
					StaticText().string_(value).stringColor_(palette.extreme1).align_(\left)
				).margins_(0).spacing_(0));
			};

			headerLayout = HLayout(
				logoView = UserView().minSize_(170@120).maxSize_(170@120).background_(Color.rand),
				CheckBox().action_({
					|checkBox|
					prChainOn = checkBox.value;
					this.applyChain;
				}),
				channelLabelFunc.value("MIDI", prSynthConfig.midiChannels.collect({ |channel| channel + 1 }).join(", ")),
				channelLabelFunc.value("Audio", prSynthConfig.inputBusChannels.join(", "))
			);
			if (prSynthConfig.synthesizerClass.hasGui, {
				showGuiButton = EnhancedButton().background_(palette.colour3).borderRadius_(3).borderWidth_(2).minSize_(100@50).maxSize_(100@50).font_(Font(size:16)).string_("Show GUI").stringColor_(palette.colour5).align_(\center).mouseEnterBorderColour_(palette.extreme2).mouseEnterStringColour_(palette.extreme2).mouseDownBackgroundColour_(palette.colour2);
				showGuiButton.mouseUpAction_({
					Synths(prSynthConfig.id).showGui;
				});
				headerLayout.add(showGuiButton);
			});
			headerLayout.add(nil, stretch: 1);

			uiContainer.add(
				View().background_(palette.colour2).layout_(VLayout(
					// Header section
					View().minHeight_(120).maxHeight_(120).background_(palette.colour4).layout_(headerLayout),
					//Effects section
					ScrollView().background_(palette.colour1).canvas_(
						View().background_(palette.colour2).layout_(
							prChainLayout = VLayout().spacing_(5)
						)
					)
				).margins_(0).spacing_(0)));

			if (prSynthConfig.logoImage.isKindOf(Image),{
				logoView.drawFunc_({
					prSynthConfig.logoImage.drawInRect(Rect(0, 0, 170,120), Rect(0, 0, 170,120), 2, 1.0);
				});
			},{
				StaticText(logoView, Rect(0,60,210,20)).string_(prSynthConfig.id).stringColor_(palette.extreme1).align_(\center);
			});

			prChainLayout.add(this.prMakeInsertStrip({ prEffects.size }));
			prChainLayout.add(nil,1);
		};

		prSetupHardwareSynth.value(uiContainer);
	}

	insertEffect {
		|effectType, index|
		var effect, slot;
		if (prEffectTypes.includes(effectType).not, {
			Error(format("The effectType parameter provided to FxBankSynth.insertEffect must be one of %. The value % was provided.", prEffectTypes, effectType)).throw;
		});
		Validator.validateMethodParameterType(index, Integer, "index", "FxBankSynth", "insertEffect");
		if ((index < 0) || (index > prEffects.size), {
			Error(format("The index parameter provided to FxBankSynth.insertEffect must be between 0 and %. The value % was provided.", prEffects.size, index)).throw;
		});
		effect = effectType.new(this, format("%_%_%", prSynthConfig.id, effectType.name, prNextEffectNumber).asSymbol);
		prNextEffectNumber = prNextEffectNumber + 1;
		if (prTempo.notNil, {
			effect.tempo_(prTempo);
		});
		prEffects = prEffects.insert(index, effect);
		slot = this.prMakeSlot(effect);
		prSlots.put(effect, slot);
		prChainLayout.insert(slot, index);
		this.applyChain;
	}

	moveEffect {
		|effect, gap|
		var from, to;
		from = prEffects.indexOf(effect);
		if (from.isNil, {
			Error(format("The effect parameter provided to FxBankSynth.moveEffect must be an effect in this chain. The value % was provided.", effect)).throw;
		});
		Validator.validateMethodParameterType(gap, Integer, "gap", "FxBankSynth", "moveEffect");
		if ((gap < 0) || (gap > prEffects.size), {
			Error(format("The gap parameter provided to FxBankSynth.moveEffect must be between 0 and %. The value % was provided.", prEffects.size, gap)).throw;
		});
		if ((gap == from) || (gap == (from + 1)), {
			^this;
		});
		to = if (gap > from, { gap - 1 }, { gap });
		prEffects.removeAt(from);
		prEffects = prEffects.insert(to, effect);
		prChainLayout.insert(prSlots[effect], to);
		this.applyChain;
	}

	*new {
		|synthConfig, uiContainer|
		Validator.validateMethodParameterType(synthConfig,HardwareSynthesizerConfig,"synthConfig","FxBankSynth","new");
		Validator.validateMethodParameterType(uiContainer,StackLayout,"uiContainer","FxBankSynth","new");
		^super.new.init(synthConfig,uiContainer);
	}

	prAllNdefIds {
		^([prInputNdefId] ++ prEffects.collect({ |effect| effect.ndefId }) ++ [prOutputNdefId]);
	}

	prEffectWithNdefId {
		|ndefId|
		^prEffects.detect({ |effect| effect.ndefId === ndefId });
	}

	prMakeInsertStrip {
		|gapFunc|
		var label, palette, strip;
		palette = GuiPalette.default;
		strip = View().background_(palette.colour1).minHeight_(20).maxHeight_(20).layout_(
			HLayout(
				label = StaticText().string_("+").align_(\center).stringColor_(palette.extreme2).acceptsMouse_(false)
			).margins_(0)
		);
		strip.mouseEnterAction_({
			strip.background_(palette.extreme2);
			label.stringColor_(palette.colour1);
		});
		strip.mouseLeaveAction_({
			strip.background_(palette.colour1);
			label.stringColor_(palette.extreme2);
		});
		strip.mouseUpAction_({
			|view, x, y, modifiers, buttonNumber|
			if (buttonNumber == 0, {
				this.prPopUpEffectMenu(gapFunc.value);
			});
		});
		strip.canReceiveDragHandler_({
			this.prEffectWithNdefId(View.currentDrag).notNil;
		});
		strip.receiveDragHandler_({
			var effect, gap;
			effect = this.prEffectWithNdefId(View.currentDrag);
			gap = gapFunc.value;
			{ this.moveEffect(effect, gap) }.defer;
		});
		^strip;
	}

	prMakeSlot {
		|effect|
		^View().layout_(
			VLayout(
				this.prMakeInsertStrip({ prEffects.indexOf(effect) }),
				effect.view
			).margins_(0).spacing_(5)
		);
	}

	prPopUpEffectMenu {
		|gap|
		Menu(*prEffectTypes.collect({
			|effectType|
			MenuAction(effectType.title, { this.insertEffect(effectType, gap) });
		})).front;
	}

	prSelectedEffects {
		^prEffects.select({ |effect| effect.isSelected });
	}

	prStartNdef {
		|ndefId|
		if (ndefId == prInputNdefId, {
			Ndef(ndefId, prInputSource);
			^this;
		});
		if (ndefId == prOutputNdefId, {
			Ndef(ndefId, {
				NamedControl.ar(\in, 0!2);
			});
			^this;
		});
		this.prEffectWithNdefId(ndefId).startNdef;
	}

	removeEffect {
		|effect|
		if (prEffects.includes(effect).not, {
			Error(format("The effect parameter provided to FxBankSynth.removeEffect must be an effect in this chain. The value % was provided.", effect)).throw;
		});
		prEffects.remove(effect);
		this.applyChain;
		effect.free;
		prSlots.removeAt(effect).remove;
	}

	synthConfig {
		^prSynthConfig;
	}

	tempo_ {
		|newTempo|
		Validator.validateMethodParameterType(newTempo, SimpleNumber, "newTempo", "FxBankSynth", "tempo_");
		if (newTempo <= 0, {
			Error(format("The newTempo parameter provided to FxBankSynth.tempo_ must be greater than 0. The value % was provided.", newTempo)).throw;
		});
		prTempo = newTempo;
		prEffects.do({
			|effect|
			effect.tempo_(newTempo);
		});
	}
}
