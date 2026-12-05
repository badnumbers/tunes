FxBankDelay : FxBankEffect {
	*title {
		^"Delay";
	}

	prRenderControlsView {
		var delayItems, delaySpec, leftDelay, palette, rightDelay, strip;
		palette = GuiPalette.default;
		delayItems = ["1/4", "1/3", "1/2", "3/4", "1", "5/4", "4/3", "1.5", "2", "3", "4", "5", "6", "7", "8"];
		delaySpec = FxBankChoiceSpec([0.25, 1/3, 0.5, 0.75, 1, 1.25, 4/3, 1.5, 2, 3, 4, 5, 6, 7, 8] / 4);
		leftDelay = PopUpMenu().items_(delayItems).value_(10).background_(palette.colour5);
		rightDelay = PopUpMenu().items_(delayItems).value_(10).background_(palette.colour2);
		this.prBind(\leftdelay, leftDelay, delaySpec);
		this.prBind(\rightdelay, rightDelay, delaySpec);
		strip = this.prControlsStrip([
			// Curve warp of linexp(0, 1, 1, 3) - 2. The midpoint sits dry of centre.
			this.prKnob(\drywet, "DRY / WET", ControlSpec(-1, 1, 3.log), 0.2),
			// Curve warp of linexp(0, 1, 1, 21) - 1. The range is 0 to 20.
			this.prKnob(\decay, "DECAY", ControlSpec(0, 20, 21.log), 0.5),
			VLayout(
				HLayout(
					StaticText().string_("LEFT DELAY").align_(\left).stringColor_(palette.extreme2).minSize_(80@20).maxSize_(80@20).background_(palette.colour4),
					leftDelay
				),
				HLayout(
					StaticText().string_("RIGHT DELAY").align_(\left).stringColor_(palette.extreme2).minSize_(80@20).maxSize_(80@20).background_(palette.colour1),
					rightDelay
				)
			),
			// Curve warp of linexp(0, 1, 1, 1.2) - 1. The range is 0 to 0.2.
			this.prKnob(\wander, "WANDER", ControlSpec(0, 0.2, 1.2.log), 0)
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
}
