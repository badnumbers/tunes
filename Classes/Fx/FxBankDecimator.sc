FxBankDecimator : FxBankEffect {
	*controlProperties {
		^[
			[\rate, "RATE", ControlSpec(1, 48000, \lin), 0.5],
			[\bits, "BITS", ControlSpec(1, 32, \lin), 0.5]
		];
	}

	*title {
		^"Decimator";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var rate =  NamedControl.kr(\rate, 12000);
			var smooth =  NamedControl.kr(\bits, 12);
			Decimator.ar(audio, rate, smooth);
		};
	}
}
