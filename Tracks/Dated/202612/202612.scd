Seq().showGui;

( // setup
Seq().tempo_(2.203);
Synths(\rev2).programChange(2,26); // Propheteering BN
Synths(\unodrum).programChange(1,24);
Synths(\hydrasynth).programChange(8,3); // Bin Pad BN
)

( // note patterns
Seq().addMidiSequence(\horses,\crave,Pbind(
    \midinote, Pseq([41,41,57,57,45,45,57,57]),
    \amp, Pseq([0.52,0.38,0.36,0.5,0.6,0.64,0.54,0.46]),
    \dur, Pseq([1.5,2.5,1.5,2.5,1.5,2.5,1.5,2.5]),
    \legato, Pseq([0.15,0.09,0.18,0.08,0.15,0.09,0.16,0.08])
));
Seq().addMidiSequence(\prophet,\rev2,Pbind(
    \midinote, Pseq([\,74,77,74,77,79,81,79,77,74,77,84,74,77,74,77,79,81,79,77,76,77,79]),
    \amp, Pseq([\,0.55,0.61,0.54,0.56,0.63,0.65,0.5,0.57,0.5,0.69,0.69,0.55,0.64,0.55,0.63,0.56,0.69,0.53,0.59,0.55,0.61,0.68]),
    \dur, Pseq([0.5,0.5,1,0.5,0.5,0.5,1,0.5,0.5,0.5,1,1.5,0.5,1,0.5,0.5,0.5,1,0.5,0.5,0.5,1,1]),
    \legato, Pseq([\,1.09,0.31,1.12,1.2,1.24,1.11,1.14,1.05,1.27,1.06,0.58,1.17,0.41,1.21,1.27,1.11,1.01,1.28,1.06,1.25,1.07,0.92])
));
Seq().addMidiSequence(\acid,\td3,Pbind(
    \midinote, Pseq([33,26,33,26,33,26,33,26,33,36,29,36,29,36,29,36,29,36,38,38,29,43,29,41,29]),
    \amp, Pseq([0.65,0.68,0.57,0.75,0.83,0.85,0.41,0.81,0.85,1,0.69,0.85,0.32,0.72,0.31,0.59,0.8,0.97,0.31,0.87,0.71,0.61,0.94,0.81,0.97]),
    \dur, Pseq([0.5,0.5,0.5,0.25,0.5,0.5,0.5,0.25,0.5,0.5,0.5,0.5,0.5,0.5,0.5,0.5,0.25,0.5,1,0.75,4,0.25,0.5,0.25,1]),
    \legato, Pseq([0.53,0.56,0.43,1.41,0.48,0.57,0.46,1.2,0.46,0.54,0.61,0.5,0.7,0.49,0.83,0.52,1.26,0.46,0.34,0.49,0.87,1.22,0.52,1.41,0.25])
));
Seq().addMidiSequence(\drums,\unodrum,Pseq([
	Prand([
		Ppar([
			Pbind(
				\midinote, Pseq([36]),
				\amp, 1,
				\dur, 1,
				\legato, 0.06
			),
			Pbind(
				\midinote, Pseq([\,39]),
				\amp, Pseq([\,0.36]),
				\dur, 0.5,
				\legato, Pseq([\,0.13])
			),
			Pbind(
				\midinote, Pseq([42,42,42,42]),
				\amp, Pseq([0.9,0.2,0.9,0.2]),
				\dur, 0.25,
				\legato, 0.25
			),
			Pbind(
				\midinote, Pseq([49]),
				\amp, 1,
				\dur, 1,
				\legato, 0.06
			),
			Pbind(
				\midinote, Pseq([\,56,56]),
				\amp, Pseq([\,0.61,0.34]),
				\dur, Pseq([0.5,0.25,0.25]),
				\legato, Pseq([\,0.25,0.25])
			)
		]),
		Ppar([
			Pbind(
				\midinote, Pseq([36,36]),
				\amp, Pseq([1,0.55]),
				\dur, 0.5,
				\legato, 0.13
			),
			Pbind(
				\midinote, Pseq([\,39]),
				\amp, Pseq([\,0.43]),
				\dur, Pseq([0.75,0.25]),
				\legato, Pseq([\,0.25])
			),
			Pbind(
				\midinote, Pseq([42,42,42,42]),
				\amp, Pseq([0.9,0.2,0.9,0.2]),
				\dur, 0.25,
				\legato, 0.25
			),
			Pbind(
				\midinote, Pseq([49]),
				\amp, 1,
				\dur, 1,
				\legato, 0.06
			),
			Pbind(
				\midinote, Pseq([\,56,56]),
				\amp, Pseq([\,0.61,0.34]),
				\dur, Pseq([0.5,0.25,0.25]),
				\legato, Pseq([\,0.25,0.25])
			)
		])
	]),
	Prand([
		Ppar([
			Pbind(
				\midinote, Pseq([37]),
				\amp, 0.72,
				\dur, 0.5,
				\legato, 0.13
			),
			Pbind(
				\midinote, Pseq([42,42]),
				\amp, Pseq([0.9,0.2]),
				\dur, 0.25,
				\legato, 0.25
			)
		]),
		Ppar([
			Pbind(
				\midinote, Pseq([37]),
				\amp, 0.79,
				\dur, 0.5,
				\legato, 0.13
			),
			Pbind(
				\midinote, Pseq([\,39]),
				\amp, Pseq([\,0.19]),
				\dur, 0.25,
				\legato, Pseq([\,0.25])
			),
			Pbind(
				\midinote, Pseq([42]),
				\amp, 0.75,
				\dur, 0.5,
				\legato, 0.13
			),
			Pbind(
				\midinote, Pseq([\,46]),
				\amp, Pseq([\,0.61]),
				\dur, 0.25,
				\legato, Pseq([\,0.25])
			)
		])
	]),
	Prand([
		Ppar([
			Pbind(
				\midinote, Pseq([\,35]),
				\amp, Pseq([\,0.49]),
				\dur, 0.75,
				\legato, Pseq([\,0.08])
			),
			Pbind(
				\midinote, Pseq([36,36,36]),
				\amp, Pseq([0.34,0.89,0.7]),
				\dur, Pseq([0.25,0.75,0.5]),
				\legato, Pseq([0.25,0.08,0.13])
			),
			Pbind(
				\midinote, Pseq([42,42,42,42,42,42]),
				\amp, Pseq([0.9,0.2,0.9,0.2,0.9,0.2]),
				\dur, 0.25,
				\legato, 0.25
			),
			Pbind(
				\midinote, Pseq([\,49,49]),
				\amp, Pseq([\,0.66,0.45]),
				\dur, Pseq([0.25,0.75,0.5]),
				\legato, Pseq([\,0.08,0.13])
			),
			Pbind(
				\midinote, Pseq([56,56,56]),
				\amp, Pseq([0.49,0.54,0.46]),
				\dur, Pseq([0.25,1,0.25]),
				\legato, Pseq([0.25,0.06,0.25])
			)
		]),
		Ppar([
			Pbind(
				\midinote, Pseq([\,35]),
				\amp, Pseq([\,0.49]),
				\dur, 0.75,
				\legato, Pseq([\,0.08])
			),
			Pbind(
				\midinote, Pseq([36,36,36]),
				\amp, Pseq([0.34,0.7,0.51]),
				\dur, Pseq([0.5,0.75,0.25]),
				\legato, Pseq([0.13,0.08,0.25])
			),
			Pbind(
				\midinote, Pseq([\,37,37]),
				\amp, Pseq([\,0.43,0.34]),
				\dur, Pseq([0.25,0.75,0.5]),
				\legato, Pseq([\,0.08,0.13])
			),
			Pbind(
				\midinote, Pseq([42,42,42,42,42,42]),
				\amp, Pseq([0.9,0.2,0.9,0.2,0.9,0.2]),
				\dur, 0.25,
				\legato, 0.25
			),
			Pbind(
				\midinote, Pseq([\,49,49]),
				\amp, Pseq([\,0.66,0.45]),
				\dur, 0.5,
				\legato, Pseq([\,0.13,0.13])
			),
			Pbind(
				\midinote, Pseq([56,56,56]),
				\amp, Pseq([0.49,0.54,0.46]),
				\dur, Pseq([0.25,1,0.25]),
				\legato, Pseq([0.25,0.06,0.25])
			)
		]),
		Ppar([
			Pbind(
				\midinote, Pseq([\,35]),
				\amp, Pseq([\,0.49]),
				\dur, 0.75,
				\legato, Pseq([\,0.08])
			),
			Pbind(
				\midinote, Pseq([\,36,36,36]),
				\amp, Pseq([\,0.76,0.36,0.51]),
				\dur, Pseq([0.25,0.75,0.25,0.25]),
				\legato, Pseq([\,0.08,0.25,0.25])
			),
			Pbind(
				\midinote, Pseq([\,37]),
				\amp, Pseq([\,0.7]),
				\dur, Pseq([1,0.5]),
				\legato, Pseq([\,0.13])
			),
			Pbind(
				\midinote, Pseq([42,42,42,42,42,42]),
				\amp, Pseq([0.9,0.2,0.9,0.2,0.9,0.2]),
				\dur, 0.25,
				\legato, 0.25
			),
			Pbind(
				\midinote, Pseq([\,49,49]),
				\amp, Pseq([\,0.76,0.45]),
				\dur, Pseq([0.25,0.75,0.5]),
				\legato, Pseq([\,0.08,0.13])
			),
			Pbind(
				\midinote, Pseq([56,56,56,56]),
				\amp, Pseq([0.49,0.54,0.49,0.46]),
				\dur, Pseq([0.25,0.5,0.5,0.25]),
				\legato, Pseq([0.25,0.13,0.13,0.25])
			)
		])
	]),
	Prand([
		Ppar([
			Pbind(
				\midinote, Pseq([\,36]),
				\amp, Pseq([\,0.32]),
				\dur, Pseq([0.75,0.25]),
				\legato, Pseq([\,0.25])
			),
			Pbind(
				\midinote, Pseq([37]),
				\amp, 1,
				\dur, 1,
				\legato, 0.06
			),
			Pbind(
				\midinote, Pseq([\,39]),
				\amp, Pseq([\,0.3]),
				\dur, Pseq([0.25,0.75]),
				\legato, Pseq([\,0.08])
			),
			Pbind(
				\midinote, Pseq([42,42,42,42]),
				\amp, Pseq([0.9,0.2,0.9,0.2]),
				\dur, 0.25,
				\legato, 0.25
			),
			Pbind(
				\midinote, Pseq([56]),
				\amp, 0.46,
				\dur, 1,
				\legato, 0.06
			)
		]),
		Pseq([
			Ppar([
				Pbind(
					\midinote, Pseq([37]),
					\amp, 1,
					\dur, 0.5,
					\legato, 0.13
				),
				Pbind(
					\midinote, Pseq([\,39]),
					\amp, Pseq([\,0.3]),
					\dur, 0.25,
					\legato, Pseq([\,0.25])
				),
				Pbind(
					\midinote, Pseq([42,42]),
					\amp, Pseq([0.9,0.2]),
					\dur, 0.25,
					\legato, 0.25
				),
				Pbind(
					\midinote, Pseq([56]),
					\amp, 0.46,
					\dur, 0.5,
					\legato, 0.13
				)
			]),
			Prand([
				Ppar([
					Pbind(
						\midinote, Pseq([36]),
						\amp, 0.68,
						\dur, 0.5,
						\legato, 0.13
					),
					Pbind(
						\midinote, Pseq([\,39]),
						\amp, Pseq([\,0.39]),
						\dur, 0.25,
						\legato, Pseq([\,0.25])
					),
					Pbind(
						\midinote, Pseq([46,46]),
						\amp, Pseq([0.55,0.3]),
						\dur, 0.25,
						\legato, 0.25
					)
				]),
				Ppar([
					Pbind(
						\midinote, Pseq([36]),
						\amp, 0.68,
						\dur, 0.5,
						\legato, 0.13
					),
					Pbind(
						\midinote, Pseq([\,39]),
						\amp, Pseq([\,0.39]),
						\dur, 0.25,
						\legato, Pseq([\,0.25])
					),
					Pbind(
						\midinote, Pseq([42]),
						\amp, 0.66,
						\dur, 0.5,
						\legato, 0.13
					),
					Pbind(
						\midinote, Pseq([\,46]),
						\amp, Pseq([\,0.3]),
						\dur, 0.25,
						\legato, Pseq([\,0.25])
					),
					Pbind(
						\midinote, Pseq([\,56]),
						\amp, Pseq([\,0.57]),
						\dur, 0.25,
						\legato, Pseq([\,0.25])
					)
				]),
				Pbind(
					\midinote, Pseq([46]),
					\amp, 0.57,
					\dur, 0.5,
					\legato, 0.13
				)
			])
		])
	])
]));
Seq().addMidiSequence(\micro,\microvolt,Pbind(
    \midinote, Pseq([26,26,26,26,31,38,26,26,31,41,26,26,31,38]),
    \amp, Pseq([0.6,0.61,0.57,0.52,0.57,0.6,0.3,0.47,0.46,0.6,0.61,0.54,0.57,0.65]),
    \dur, Pseq([1.5,5,0.5,0.25,0.25,3,0.5,0.25,0.25,3,0.5,0.25,0.25,0.5]),
    \legato, Pseq([0.2,0.06,0.46,0.5,0.5,0.08,0.5,0.5,0.5,0.1,0.5,0.5,0.5,0.45])
));
Seq().addMidiSequence(\prophet2,\rev2,Pbind(
    \midinote, Pseq([94,86,94,86,94,86,94,86,93,84,93,84,93,84,93,84,96,87,96,87,96,87,96,87,91,82,91,82,91,82,91,82,90,81,90,81,90,81,90,81,91,82,91,82,91,82,91,82,93,84,93,84,93,84,93,84,93,84,93,84]),
    \amp, Pseq([0.61,0.55,0.54,0.42,0.57,0.44,0.53,0.65,0.54,0.61,0.59,0.57,0.45,0.5,0.57,0.65,0.69,0.68,0.54,0.42,0.48,0.5,0.61,0.43,0.54,0.55,0.59,0.49,0.55,0.44,0.57,0.47,0.47,0.52,0.55,0.53,0.51,0.54,0.6,0.65,0.6,0.63,0.59,0.52,0.63,0.55,0.43,0.53,0.63,0.61,0.57,0.57,0.53,0.6,0.4,0.67,0.57,0.67,0.4,0.6]),
    \dur, 0.5,
    \legato, Pseq([1.02,1.13,0.79,1.02,0.84,1.03,1.08,0.96,1.11,1.05,1.03,1.1,0.85,1.18,0.83,0.89,1.02,0.95,0.83,1.05,0.88,1.15,0.93,0.73,1.18,1.03,1.14,1.11,1.16,1.08,1.2,0.89,1.1,1.04,1.04,1.2,0.9,1.08,1.4,0.96,1.05,0.94,1.01,1.05,0.82,0.94,0.86,0.78,1.09,1.1,1.08,1.09,0.96,1.07,0.97,1.02,0.95,0.79,1,0.8])
));
Seq().addMidiSequence(\hydrapads,\hydrasynth,Ppar([
	Pbind(
		\midinote, Pseq([\,77,76,74,77,76,79,81,74,77,76,74,77,76,79,74]),
		\amp, Pseq([\,0.57,0.53,0.55,0.62,0.58,0.53,0.57,0.51,0.57,0.59,0.58,0.67,0.59,0.62,0.5]),
		\dur, Pseq([0.03,7.99,7.99,16.01,7.97,4.08,3.88,8.07,8.05,7.91,7.98,16.08,8,8.01,7.92,8.03]),
		\legato, Pseq([\,1.01,1.01,0.95,1.01,1.02,1.02,1,0.93,1.01,1,0.96,1.01,1,1.01,0.93])
	),
	Pbind(
		\midinote, Pseq([\,50,48,46,50,48,46,55,50,48,46,50,48,58,60,48]),
		\amp, Pseq([\,0.63,0.57,0.57,0.56,0.52,0.49,0.49,0.65,0.6,0.56,0.49,0.65,0.47,0.42,0.59]),
		\dur, Pseq([0.04,7.98,7.97,16.03,7.98,7.89,8.15,8.01,7.92,7.95,16.06,8.06,7.97,7.94,4.08,3.97]),
		\legato, Pseq([\,1,1.01,0.95,1,1.01,1,0.91,1.01,1.01,0.97,1.01,1.01,1,1,0.86])
	)
])
);
Seq().addMidiSequence(\hydrapads3,\hydrasynth,Ppar([
	Pbind(
		\midinote, Pseq([\,77,76,74,75,74,76,71,70,73]),
		\amp, Pseq([\,0.53,0.6,0.57,0.52,0.59,0.57,0.49,0.51,0.52]),
		\dur, Pseq([0.04,8.07,7.88,16.03,7.96,8.02,8,8,15.95,16.05]),
		\legato, Pseq([\,1.01,1,0.96,0.99,0.97,2,1.01,0.98,0.97])
	),
	Pbind(
		\midinote, Pseq([\,50,48,46,47,46,48,50,53,58,49]),
		\amp, Pseq([\,0.61,0.57,0.45,0.63,0.57,0.56,0.58,0.48,0.5,0.38]),
		\dur, Pseq([0.04,8.07,7.89,16.04,7.9,8.05,16.02,15.92,8.03,3.98,4.06]),
		\legato, Pseq([\,1,0.99,0.96,0.98,0.97,0.99,0.99,1.02,1.02,0.9])
	)
])
);
)

( // composed patterns
Seq().compose(\section1,Ppar([
	Pseq([Seq().pat(\horses)],8),
	Pseq([Seq().pat(\drums)],32),
	Pseq([Seq().pat(\prophet)],8),
	Pseq([Seq().pat(\micro)],8),
	Seq().pat(\hydrapads)
]));
Seq().compose(\section3,Ppar([
	Pseq([Seq().pat(\drums)],24),
	Seq().pat(\hydrapads3)
]));
)

( // queue
Seq().queue([]);
)

( // fx
Seq().setFxChain(\hydrasynth, [], enabled: true);
Seq().setFxChain(\microvolt, [
	FxInsert(FxBankGain, (gain: 0.71697762)),
	FxInsert(FxBankDelay, (drywet: -0.75426906, decay: 3.58257569, leftdelay: 1, rightdelay: 1, wander: 0.01099935))
], enabled: true);
Seq().setFxChain(\unodrum, [
	FxInsert(FxBankGain, (gain: 1.8403753))
], enabled: true);
Seq().setFxChain(\rev2, [], enabled: true);
Seq().setFxChain(\crave, [
	FxInsert(FxBankNHHall, (drywet: -0.60961083, decay: 3.58257569, stereo: 0.5, lowfreq: 150.71318589, lowratio: 0.5, hifreq: 3785.74406688, hiratio: 0.5, earlydiffusion: 0.5, latediffusion: 0.5, modrate: 0.2, moddepth: 0.3, predelay: 0.01258925))
], enabled: true);
)

// arranger layout
(
Seq().arrange((
	\section2: 830@66
));
)