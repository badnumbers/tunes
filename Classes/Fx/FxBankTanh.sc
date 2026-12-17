FxBankTanh : FxBankEffect {
	*controlProperties {
		^[
			[\inputgain, "INPUT GAIN", ControlSpec(1, 100, \exp), 1],
			[\outputgain, "OUTPUT GAIN", ControlSpec(0.01, 1, \exp), 0.1]
		];
	}

	*title {
		^"Hyperbolic tangent saturation";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var inputgain =  NamedControl.kr(\inputgain, 1);
			var outputgain =  NamedControl.kr(\outputgain, 0.1);
			(audio * inputgain).tanh * outputgain;
		};
	}
}
