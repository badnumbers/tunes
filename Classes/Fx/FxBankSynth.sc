FxBankSynth {
	var prChainOn = false;
	var prEffectTypes;
	var prEffectTypeDictionary;
	var prInputNdefId;
	var prInputSource;
	var prOutputNdefId;
	var prSetupHardwareSynth;
	var prSynthConfig;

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
		prEffectTypeDictionary = Dictionary();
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
			var logoView, headerLayout, effectsLayout, channelLabelFunc, showGuiButton;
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
					prEffectTypes.do({
						|effectType|
						prEffectTypeDictionary[effectType].shown_(prChainOn);
					});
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
							effectsLayout = VLayout()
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

			prEffectTypes.do({
				|effectType|
				prEffectTypeDictionary.put(effectType, effectType.new(this, effectsLayout));
			});
			effectsLayout.add(nil,1);
		};

		prSetupHardwareSynth.value(uiContainer);
	}

	*new {
		|synthConfig, uiContainer|
		Validator.validateMethodParameterType(synthConfig,HardwareSynthesizerConfig,"synthConfig","FxBankSynth","new");
		Validator.validateMethodParameterType(uiContainer,StackLayout,"uiContainer","FxBankSynth","new");
		^super.new.init(synthConfig,uiContainer);
	}

	prAllNdefIds {
		^([prInputNdefId] ++ prEffectTypes.collect({ |effectType| prEffectTypeDictionary[effectType].ndefId }) ++ [prOutputNdefId]);
	}

	prSelectedEffects {
		^(prEffectTypes.collect({ |effectType| prEffectTypeDictionary[effectType] }).select({ |effect| effect.isSelected }));
	}

	prStartNdef {
		|ndefId|
		var effect;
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
		effect = prEffectTypeDictionary.values.detect({ |candidate| candidate.ndefId == ndefId });
		effect.startNdef;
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
		prEffectTypeDictionary.do({
			|effect|
			effect.tempo_(newTempo);
		});
	}
}








