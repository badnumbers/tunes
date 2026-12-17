FxBankNHHall : FxBankEffect {
	*controlProperties {
		^[
			// Curve warp of linexp(0, 1, 1, 3) - 2. The midpoint sits dry of centre.
			[\drywet, "DRY / WET", ControlSpec(-1, 1, 3.log), 0.3],
			// Curve warp of linexp(0, 1, 1, 21) - 1. The range is 0 to 20.
			[\decay, "DECAY", ControlSpec(0, 20, 21.log), 0.5],
			[\stereo, "STEREO", ControlSpec(0, 1, \lin), 0.5],
			[\lowfreq, "LOW FREQ", ControlSpec(60, 6000, \exp), 0.2],
			[\lowratio, "LOW RATIO", ControlSpec(0.25, 4, \exp), 0.25],
			[\hifreq, "HI FREQ", ControlSpec(60, 6000, \exp), 0.9],
			[\hiratio, "HI RATIO", ControlSpec(0.25, 4, \exp), 0.25],
			[\earlydiffusion, "EARLY DIFFUSION", ControlSpec(0, 1, \lin), 0.5],
			[\latediffusion, "LATE DIFFUSION", ControlSpec(0, 1, \lin), 0.5],
			[\modrate, "MOD RATE", ControlSpec(0, 1, \lin), 0.2],
			[\moddepth, "MOD DEPTH", ControlSpec(0, 1, \lin), 0.3],
			[\predelay, "PREDELAY RATIO", ControlSpec(0.01, 1, \exp), 0.05]
		];
	}

	*title {
		^"Lush reverb";
	}

	prNdefFunction {
		^{
			var audio = NamedControl.ar(\in, 0!2);
			var drywet =  NamedControl.kr(\drywet, 0);
			var decay = NamedControl.kr(\decay,1);
			var stereo = NamedControl.kr(\stereo,0.5);
			var lowfreq = NamedControl.kr(\lowfreq,200);
			var lowratio = NamedControl.kr(\lowratio,0.5);
			var hifreq = NamedControl.kr(\hifreq,4000);
			var hiratio = NamedControl.kr(\hiratio,0.5);
			var earlydiffusion = NamedControl.kr(\earlydiffusion,0.5);
			var latediffusion = NamedControl.kr(\latediffusion,0.5);
			var modrate = NamedControl.kr(\modrate,0.2);
			var moddepth = NamedControl.kr(\moddepth,0.3);
			var predelay = NamedControl.kr(\predelay,0.05);
			XFade2.ar(
				audio,
				DelayL.ar(
					NHHall.ar(in: audio,
						rt60: decay,
						stereo: stereo,
						lowFreq: lowfreq,
						lowRatio: lowratio,
						hiFreq: hifreq,
						hiRatio: hiratio,
						earlyDiffusion: earlydiffusion,
						lateDiffusion: latediffusion,
						modRate: modrate,
						modDepth: moddepth
					),
					maxdelaytime: 1,
					delaytime: predelay
				),
				drywet);
		};
	}
}
