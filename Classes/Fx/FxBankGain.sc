FxBankGain : FxBankEffect {
	*controlProperties {
		^[
			[\gain, "GAIN", ControlSpec(0.25, 4, \exp), 0.5]
		];
	}

	*title {
		^"Gain";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var gain =  NamedControl.kr(\gain, 0);
			audio * gain;
		};
	}
}
