FxBankSynth {
	var prActiveOutputIds;
	var prAudioStarted = false;
	var prChainChangeFunc;
	var prChainCheckBox;
	var prChainLayout;
	var prChainOn = false;
	var prEffects;
	var prId;
	var prInputNdefId;
	var prInputSource;
	var prIsMaster = false;
	var prNextEffectNumber = 0;
	var prOutputNdefId;
	var prSetupHardwareSynth;
	var prSlots;
	var prSynthConfig;
	var prTempo;

	applyChain {
		var chain, idle, monitorOutput;
		// Ndef buses must wait until Setup has reserved the soundcard buses.
		// Allocating during boot uses the allocator that clientID_ then replaces.
		if (prAudioStarted.not, { ^this });
		chain = if (prChainOn, {
			[prInputNdefId] ++ this.prSelectedEffects.collect({ |effect| effect.ndefId }) ++ [prOutputNdefId]
		}, {
			[]
		});
		// Hardware chains never monitor. The master output is the only soundcard monitor, and only while a hardware chain is feeding it.
		monitorOutput = prIsMaster && { prActiveOutputIds.size > 0 };
		idle = this.prAllNdefIds.reject({ |ndefId| chain.includes(ndefId) });
		if (monitorOutput.not && { Ndef(prOutputNdefId).isMonitoring }, {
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
		if (monitorOutput && { Ndef(prOutputNdefId).isMonitoring.not }, {
			Ndef(prOutputNdefId).play(fadeTime: 0.02);
		});
		// Master is created first, so it would otherwise run before the chains it reads.
		if (prIsMaster, {
			this.prOrderSourcesBeforeMaster;
		});
	}

	init {
		|synthConfig,uiContainer|
		var channels;
		prEffects = [];
		prSlots = IdentityDictionary.new;
		prSynthConfig = synthConfig;
		prId = prSynthConfig.id;
		prIsMaster = false;
		prActiveOutputIds = [];
		prInputNdefId = format("%_in",prId).asSymbol;
		prOutputNdefId = format("%_out",prId).asSymbol;
		Ndef(prInputNdefId).fadeTime = 0.02;
		Ndef(prOutputNdefId).fadeTime = 0.02;
		channels = prSynthConfig.inputBusChannels.copy;
		if (channels.size == 1, {
			prInputSource = {
				SoundIn.ar(channels[0]) ! 2;
			};
		},{
			prInputSource = {
				SoundIn.ar(channels);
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
				prChainCheckBox = CheckBox().action_({
					|checkBox|
					this.prSetChainEnabled(checkBox.value);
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

			this.prAddPage(uiContainer, headerLayout);

			if (prSynthConfig.logoImage.isKindOf(Image),{
				logoView.drawFunc_({
					prSynthConfig.logoImage.drawInRect(Rect(0, 0, 170,120), Rect(0, 0, 170,120), 2, 1.0);
				});
			},{
				StaticText(logoView, Rect(0,60,210,20)).string_(prSynthConfig.id).stringColor_(palette.extreme1).align_(\center);
			});
		};

		prSetupHardwareSynth.value(uiContainer);
	}

	insertEffect {
		|effectType, index|
		this.prInsertEffect(effectType, index);
		this.applyChain;
	}

	*master {
		|uiContainer|
		Validator.validateMethodParameterType(uiContainer,StackLayout,"uiContainer","FxBankSynth","master");
		^super.new.prInitMaster(uiContainer);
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

	prAddPage {
		|uiContainer, headerLayout|
		var palette;
		palette = GuiPalette.default;
		uiContainer.add(
			View().background_(palette.colour2).layout_(VLayout(
				View().minHeight_(120).maxHeight_(120).background_(palette.colour4).layout_(headerLayout),
				ScrollView().background_(palette.colour1).canvas_(
					View().background_(palette.colour2).layout_(
						prChainLayout = VLayout().spacing_(5)
					)
				)
			).margins_(0).spacing_(0))
		);
		prChainLayout.add(this.prMakeInsertStrip({ prEffects.size }));
		prChainLayout.add(nil,1);
	}

	prAllNdefIds {
		^([prInputNdefId] ++ prEffects.collect({ |effect| effect.ndefId }) ++ [prOutputNdefId]);
	}

	prEffectWithNdefId {
		|ndefId|
		^prEffects.detect({ |effect| effect.ndefId === ndefId });
	}

	prInitMaster {
		|uiContainer|
		var headerLayout, logoView;
		prEffects = [];
		prSlots = IdentityDictionary.new;
		prId = \master;
		prIsMaster = true;
		prChainOn = true;
		prActiveOutputIds = [];
		prInputNdefId = format("%_in",prId).asSymbol;
		prOutputNdefId = format("%_out",prId).asSymbol;
		Ndef(prInputNdefId).fadeTime = 0.02;
		Ndef(prOutputNdefId).fadeTime = 0.02;
		prInputSource = this.prMixSource;
		logoView = View().background_(Color.black).minSize_(170@120).maxSize_(170@120).layout_(VLayout(
			[nil, stretch: 1],
			StaticText().string_("Master").stringColor_(Color.white).align_(\center).minHeight_(20).maxHeight_(20),
			[nil, stretch: 1]
		).margins_(0));
		headerLayout = HLayout(logoView);
		headerLayout.add(nil, stretch: 1);
		this.prAddPage(uiContainer, headerLayout);
	}

	prIsChainOn {
		^prChainOn;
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

	prMixSource {
		var ndefIds;
		ndefIds = prActiveOutputIds.copy;
		if (ndefIds.size == 0, {
			^{ Silent.ar ! 2 };
		});
		^{
			var mix;
			mix = Silent.ar ! 2;
			ndefIds.do({
				|ndefId|
				mix = mix + Ndef.ar(ndefId, 2);
			});
			mix
		};
	}

	prOnChainChange_ {
		|func|
		Validator.validateMethodParameterType(func,Function,"func","FxBankSynth","prOnChainChange_");
		prChainChangeFunc = func;
	}

	prOutputId {
		^prOutputNdefId;
	}

	prPopUpEffectMenu {
		|gap|
		Menu(*FxBankEffect.menuEffects.collect({
			|effectType|
			MenuAction(effectType.title, { this.insertEffect(effectType, gap) });
		})).front;
	}

	prOrderSourcesBeforeMaster {
		var lastId;
		if (prActiveOutputIds.isEmpty, { ^this });
		lastId = prActiveOutputIds.last;
		if (Ndef(lastId).isPlaying.not or: { Ndef(prInputNdefId).isPlaying.not }, { ^this });
		// Pull master, and its monitor, to after the last hardware output.
		// Each chain's input group was created before its output and stays there.
		Ndef(lastId).orderNodes(Ndef(prInputNdefId), Ndef(prOutputNdefId));
	}

	prSelectedEffects {
		^prEffects.select({ |effect| effect.isSelected });
	}

	prSetSources {
		|ndefIds|
		Validator.validateMethodParameterType(ndefIds,Array,"ndefIds","FxBankSynth","prSetSources");
		ndefIds.do({
			|ndefId|
			Validator.validateMethodParameterType(ndefId,Symbol,"ndefIds","FxBankSynth","prSetSources");
		});
		prActiveOutputIds = ndefIds;
		prInputSource = this.prMixSource;
		if (Ndef(prInputNdefId).isPlaying, {
			Ndef(prInputNdefId, prInputSource);
		});
		this.applyChain;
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

	prStartAudio {
		prAudioStarted = true;
		if (prIsMaster or: { prChainOn }, {
			this.applyChain;
		});
	}

	removeEffect {
		|effect|
		this.prDetachEffect(effect, true);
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

	chainEnabled {
		^prChainOn;
	}

	fxInserts {
		^(prEffects.collect({
			|effect|
			FxInsert(effect.class, effect.synthValues, effect.isSelected);
		}));
	}

	id {
		^prId;
	}

	isMaster {
		^prIsMaster;
	}

	replaceChain {
		|inserts, enabled|
		var old;
		Validator.validateMethodParameterType(inserts, Array, "inserts", "FxBankSynth", "replaceChain");
		Validator.validateMethodParameterType(enabled, Boolean, "enabled", "FxBankSynth", "replaceChain");
		inserts.do({
			|insert|
			Validator.validateMethodParameterType(insert, FxInsert, "inserts", "FxBankSynth", "replaceChain");
			if (FxBankEffect.menuEffects.includes(insert.effectClass).not, {
				Error(format("The inserts parameter provided to FxBankSynth.replaceChain must contain effects from the menu. The value % was provided.", insert.effectClass)).throw;
			});
		});
		if (prIsMaster and: { enabled.not }, {
			warn("FxBankSynth: the master chain is always on. Ignoring enabled: false.");
			enabled = true;
		});
		old = prEffects.copy;
		old.do({
			|effect|
			this.prDetachEffect(effect, false);
		});
		inserts.do({
			|insert|
			var effect;
			effect = this.prInsertEffect(insert.effectClass, prEffects.size);
			effect.applySynthValues(insert.values);
			effect.selected_(insert.enabled);
		});
		this.prSetChainEnabled(enabled);
	}

	prDetachEffect {
		|effect, apply|
		if (prEffects.includes(effect).not, {
			Error(format("The effect parameter provided to FxBankSynth.removeEffect must be an effect in this chain. The value % was provided.", effect)).throw;
		});
		prEffects.remove(effect);
		if (apply, {
			this.applyChain;
		});
		effect.free;
		prSlots.removeAt(effect).remove;
	}

	prInsertEffect {
		|effectType, index|
		var effect, menuEffects, slot;
		menuEffects = FxBankEffect.menuEffects;
		if (menuEffects.includes(effectType).not, {
			Error(format("The effectType parameter provided to FxBankSynth.insertEffect must be one of %. The value % was provided.", menuEffects, effectType)).throw;
		});
		Validator.validateMethodParameterType(index, Integer, "index", "FxBankSynth", "insertEffect");
		if ((index < 0) || (index > prEffects.size), {
			Error(format("The index parameter provided to FxBankSynth.insertEffect must be between 0 and %. The value % was provided.", prEffects.size, index)).throw;
		});
		effect = effectType.new(this, format("%_%_%", prId, effectType.name, prNextEffectNumber).asSymbol);
		prNextEffectNumber = prNextEffectNumber + 1;
		if (prTempo.notNil, {
			effect.tempo_(prTempo);
		});
		prEffects = prEffects.insert(index, effect);
		slot = this.prMakeSlot(effect);
		prSlots.put(effect, slot);
		prChainLayout.insert(slot, index);
		^effect;
	}

	prSetChainEnabled {
		|enabled|
		prChainOn = enabled;
		if (prChainCheckBox.notNil, {
			prChainCheckBox.value_(enabled);
		});
		// Remove this output from the master sum before freeing the chain. Add it only after the chain is running.
		if (prChainOn, {
			this.applyChain;
			if (prChainChangeFunc.notNil, { prChainChangeFunc.value });
		}, {
			if (prChainChangeFunc.notNil, { prChainChangeFunc.value });
			this.applyChain;
		});
	}
}
