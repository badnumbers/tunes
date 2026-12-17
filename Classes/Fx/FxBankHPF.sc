FxBankHPF : FxBankEffect {
	*controlProperties {
		^[
			[\freq, "FREQ", ControlSpec(10, 16000, \exp), 0]
		];
	}

	*title {
		^"High-pass filter";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var freq =  NamedControl.kr(\freq, 0);
			HPF.ar(audio, freq);
		};
	}
}
