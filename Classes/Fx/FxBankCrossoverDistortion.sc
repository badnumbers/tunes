FxBankCrossoverDistortion : FxBankEffect {
	*controlProperties {
		^[
			[\amp, "AMP", ControlSpec(0, 1, \lin), 0.5],
			[\smooth, "SMOOTH", ControlSpec(0, 1, \lin), 0.5]
		];
	}

	*title {
		^"Crossover distortion";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var amp =  NamedControl.kr(\amp, 0.5);
			var smooth =  NamedControl.kr(\smooth, 0.5);
			CrossoverDistortion.ar(audio, amp, smooth);
		};
	}
}
