FxBankSmoothDecimator : FxBankEffect {
	*controlProperties {
		^[
			[\rate, "RATE", ControlSpec(1, 48000, \lin), 0.5],
			[\smooth, "SMOOTH", ControlSpec(0, 1, \lin), 0.5]
		];
	}

	*title {
		^"Smooth decimator";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var rate =  NamedControl.kr(\rate, 12000);
			var smooth =  NamedControl.kr(\smooth, 0.5);
			SmoothDecimator.ar(audio, rate, smooth);
		};
	}
}
