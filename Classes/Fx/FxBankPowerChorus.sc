FxBankPowerChorus : FxBankEffect {
	*controlProperties {
		^[
			[\drywet, "DRY / WET", ControlSpec(-1, 1, \lin), 1],
			[\freqspread, "FREQ SPREAD", ControlSpec(1, 2, \lin), 0.25],
			[\wander, "WANDER", ControlSpec(1, 5, \exp), 0.5]
		];
	}

	*title {
		^"Power chorus";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var drywet =  NamedControl.kr(\drywet, 0);
			var freqspread = NamedControl.kr(\freqspread, 2); // 1 -> 2
			var wander =  NamedControl.kr(\wander, 2);
			var modifiedaudio = audio * 1; // Create a copy of the signal
			(1..10).collect(_*0.01).do({
				|delay|
				modifiedaudio[0] = modifiedaudio[0] + DelayC.ar(audio[0], 0.1, SinOsc.ar(LFNoise1.ar(0.2).range(0.2,0.8)).range(delay*freqspread,(delay+(0.002*wander))*freqspread));
				modifiedaudio[1] = modifiedaudio[1] + DelayC.ar(audio[1], 0.1, SinOsc.ar(LFNoise1.ar(0.2).range(0.2,0.8)).range(delay*freqspread,(delay+(0.002*wander))*freqspread));
			});
			[XFade2.ar(audio[0], modifiedaudio[0], drywet),XFade2.ar(audio[1], modifiedaudio[1], drywet)];
		};
	}
}
