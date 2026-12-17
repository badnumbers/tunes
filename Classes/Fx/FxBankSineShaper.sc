FxBankSineShaper : FxBankEffect {
	*controlProperties {
		^[
			[\limit, "LIMIT", ControlSpec(0, 1, \lin), 1.0]
		];
	}

	*title {
		^"Sine shaper";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var limit =  NamedControl.kr(\limit, 1.0);
			SineShaper.ar(audio, limit);
		};
	}
}
