FxBankDelay : FxBankEffect {
	*title {
		^"Delay";
	}

	prRenderControlsView {
		var byName, decay, drywet, leftDelay, leftProp, palette, rightDelay, rightProp, strip, wander;
		palette = GuiPalette.default;
		byName = IdentityDictionary.new;
		this.class.controlProperties.do({
			|prop|
			byName.put(prop[0], prop);
		});
		drywet = byName[\drywet];
		decay = byName[\decay];
		leftProp = byName[\leftdelay];
		rightProp = byName[\rightdelay];
		wander = byName[\wander];
		leftDelay = PopUpMenu().items_(this.class.prDelayItems).value_(leftProp[3]).background_(palette.colour5);
		rightDelay = PopUpMenu().items_(this.class.prDelayItems).value_(rightProp[3]).background_(palette.colour2);
		this.prBind(\leftdelay, leftDelay, leftProp[2]);
		this.prBind(\rightdelay, rightDelay, rightProp[2]);
		strip = this.prControlsStrip([
			this.prKnob(drywet[0], drywet[1], drywet[2], drywet[3]),
			this.prKnob(decay[0], decay[1], decay[2], decay[3]),
			VLayout(
				HLayout(
					StaticText().string_(leftProp[1]).align_(\left).stringColor_(palette.extreme2).minSize_(80@20).maxSize_(80@20).background_(palette.colour4),
					leftDelay
				),
				HLayout(
					StaticText().string_(rightProp[1]).align_(\left).stringColor_(palette.extreme2).minSize_(80@20).maxSize_(80@20).background_(palette.colour1),
					rightDelay
				)
			),
			this.prKnob(wander[0], wander[1], wander[2], wander[3])
		]);
		^strip;
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var drywet =  NamedControl.kr(\drywet, 0);
			var decay = NamedControl.kr(\decay,3);
			var leftdelay = NamedControl.kr(\leftdelay,3);
			var rightdelay = NamedControl.kr(\rightdelay,3);
			var wander = NamedControl.kr(\wander,0);
			var tempo = NamedControl.kr(\tempo, prTempo);
			XFade2.ar(audio,CombC.ar(audio, 2, [leftdelay / tempo * LFNoise1.kr(0.25).range(1-wander,1+wander), rightdelay / tempo * LFNoise1.kr(0.2).range(1-wander,1+wander)], decay),drywet);
		};
	}

	*controlProperties {
		var delaySpec;
		if (this.prDelayItems.size != this.prDelayChoices.size, {
			Error("FxBankDelay menu labels and delay choices differ in length.").throw;
		});
		delaySpec = FxBankChoiceSpec(this.prDelayChoices);
		^[
			// Curve warp of linexp(0, 1, 1, 3) - 2. The midpoint sits dry of centre.
			[\drywet, "DRY / WET", ControlSpec(-1, 1, 3.log), 0.2],
			// Curve warp of linexp(0, 1, 1, 21) - 1. The range is 0 to 20.
			[\decay, "DECAY", ControlSpec(0, 20, 21.log), 0.5],
			[\leftdelay, "LEFT DELAY", delaySpec, 10],
			[\rightdelay, "RIGHT DELAY", delaySpec, 10],
			// Curve warp of linexp(0, 1, 1, 1.2) - 1. The range is 0 to 0.2.
			[\wander, "WANDER", ControlSpec(0, 0.2, 1.2.log), 0]
		];
	}

	*prDelayChoices {
		^([0.25, 1/3, 0.5, 0.75, 1, 1.25, 4/3, 1.5, 2, 3, 4, 5, 6, 7, 8] / 4);
	}

	*prDelayItems {
		^["1/4", "1/3", "1/2", "3/4", "1", "5/4", "4/3", "1.5", "2", "3", "4", "5", "6", "7", "8"];
	}
}
