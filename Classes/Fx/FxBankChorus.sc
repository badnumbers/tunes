FxBankChorus : FxBankEffect {
	*controlProperties {
		^[
			[\drywet, "DRY / WET", ControlSpec(-1, 1, \lin), 1],
			[\wander, "WANDER", ControlSpec(0.001, 0.01, \exp), 0.5]
		];
	}

	*title {
		^"Chorus";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var drywet =  NamedControl.kr(\drywet, 0);
			var wander =  NamedControl.kr(\wander, 0.003);
			var modifiedaudio = audio * 1; // Create a copy of the signal
			modifiedaudio[0] = modifiedaudio[0] + DelayC.ar(audio[0], 0.1, SinOsc.kr(LFNoise1.kr(0.2).range(0.2,0.8)).range(0.03,0.03+wander));
			modifiedaudio[1] = modifiedaudio[1] + DelayC.ar(audio[1], 0.1, SinOsc.ar(LFNoise1.kr(0.2).range(0.2,0.8)).range(0.03,0.03+wander));
			[XFade2.ar(audio[0], modifiedaudio[0], drywet),XFade2.ar(audio[1], modifiedaudio[1], drywet)];
		};
	}
}
