Seq().showGui

( // setup
Seq().tempo_(2.462*60);
Synths(\unodrum).programChange(1,24);
var patch = UnoSynthPatch();
patch.name = "Unnamed patch";
patch.kvps[103]=0;patch.kvps[22]=83;patch.kvps[79]=0;patch.kvps[17]=64;patch.kvps[5]=0;patch.kvps[67]=58;patch.kvps[45]=37;patch.kvps[48]=64;patch.kvps[105]=64;patch.kvps[18]=64;patch.kvps[13]=0;patch.kvps[68]=0;patch.kvps[23]=91;patch.kvps[71]=0;patch.kvps[21]=55;patch.kvps[15]=86;patch.kvps[102]=127;patch.kvps[51]=64;patch.kvps[90]=0;patch.kvps[16]=40;patch.kvps[73]=0;patch.kvps[104]=0;patch.kvps[12]=127;patch.kvps[27]=0;patch.kvps[26]=127;patch.kvps[66]=0;patch.kvps[69]=0;patch.kvps[44]=0;patch.kvps[24]=0;patch.kvps[50]=64;patch.kvps[81]=123;patch.kvps[25]=64;patch.kvps[77]=0;patch.kvps[80]=45;patch.kvps[75]=0;patch.kvps[49]=64;patch.kvps[74]=0;patch.kvps[47]=0;patch.kvps[46]=0;patch.kvps[78]=0;patch.kvps[92]=0;patch.kvps[19]=0;patch.kvps[70]=0;patch.kvps[20]=23;patch.kvps[76]=0;patch.kvps[14]=0;patch.kvps[72]=0;patch.kvps[89]=0;patch.kvps[91]=0;patch.kvps[7]=64;
Synths(\unosynth).setWorkingPatch(patch);
var patch = Jp08Patch();
patch.name = "Unnamed patch";
patch.kvps[4102]=128;patch.kvps[4358]=0;patch.kvps[1282]=128;patch.kvps[1286]=128;patch.kvps[268]=3;patch.kvps[770]=0;patch.kvps[1284]=128;patch.kvps[4]=0;patch.kvps[274]=165;patch.kvps[264]=1;patch.kvps[280]=128;patch.kvps[1288]=3;patch.kvps[768]=255;patch.kvps[1032]=1;patch.kvps[260]=1;patch.kvps[278]=1;patch.kvps[522]=1;patch.kvps[524]=0;patch.kvps[4098]=0;patch.kvps[270]=2;patch.kvps[276]=128;patch.kvps[1026]=128;patch.kvps[1024]=0;patch.kvps[272]=0;patch.kvps[4352]=0;patch.kvps[4360]=2;patch.kvps[514]=255;patch.kvps[262]=0;patch.kvps[4100]=128;patch.kvps[258]=0;patch.kvps[1028]=128;patch.kvps[518]=0;patch.kvps[516]=0;patch.kvps[0]=128;patch.kvps[266]=0;patch.kvps[526]=160;patch.kvps[512]=0;patch.kvps[4354]=128;patch.kvps[4096]=0;patch.kvps[520]=0;patch.kvps[1280]=0;patch.kvps[256]=0;patch.kvps[2]=128;patch.kvps[1030]=128;
Synths(\jp08).setWorkingPatch(patch);
)

( // note patterns
Seq().addMidiSequence(\mydrums,\unodrum,Ppar([
	Pbind(
		\midinote, Pseq([\,35]),
		\amp, Pseq([\,0.87]),
		\dur, Pseq([2.5,1.5]),
		\legato, Pseq([\,0.04])
	),
	Pbind(
		\midinote, 36,
		\amp, Pseq([0.87,0.7,0.54]),
		\dur, Pseq([2,1.75,0.25]),
		\legato, Pseq([0.03,0.04,0.25])
	),
	Pbind(
		\midinote, Pseq([\,37,37]),
		\amp, Pseq([\,0.6,0.87]),
		\dur, Pseq([1,2,1]),
		\legato, Pseq([\,0.03,0.06])
	),
	Pbind(
		\midinote, Pseq([\,38,38]),
		\amp, Pseq([\,1,0.91]),
		\dur, Pseq([1,2,1]),
		\legato, Pseq([\,0.03,0.06])
	),
	Pbind(
		\midinote, Pseq([\,39,39]),
		\amp, Pseq([\,0.24,0.21]),
		\dur, Pseq([0.75,1.5,1.75]),
		\legato, Pseq([\,0.04,0.04])
	),
	Pbind(
		\midinote, 42,
		\amp, Pseq([0.9,0.3,0.9,0.3,0.9,0.3,0.9,0.3,0.9,0.3,0.9,0.3,0.9,0.3,0.9,0.3]),
		\dur, 0.25,
		\legato, 0.25
	),
	Pbind(
		\midinote, Pseq([\,56,56,56,56,56,56,56,56]),
		\amp, Pseq([\,0.32,0.61,0.28,0.72,0.17,0.7,0.24,0.75]),
		\dur, Pseq([0.75,0.25,0.75,0.25,0.75,0.25,0.5,0.25,0.25]),
		\legato, Pseq([\,0.25,0.08,0.25,0.08,0.25,0.13,0.25,0.25])
	)
])
);
Seq().addMidiSequence(\bass,\unosynth,Pbind(
    \midinote, Pseq([39,39,39,44,39,44,49,39,44,49]),
    \amp, Pseq([0.41,0.59,0.54,0.55,0.54,0.54,0.61,0.52,0.46,0.53]),
    \dur, Pseq([1.5,1,0.5,3.5,0.5,0.5,3,0.5,0.5,4.5]),
    \legato, Pseq([0.26,0.37,0.9,0.08,0.86,0.92,0.08,0.91,0.71,0.07])
));
Seq().addMidiSequence(\jp,\jp08,Pbind(
    \midinote, Pseq([80,75,80,78,75,82,70,73,83,82,83,75,71]),
    \amp, Pseq([0.6,0.57,0.56,0.57,0.57,0.6,0.59,0.58,0.68,0.61,0.7,0.49,0.62]),
    \dur, Pseq([0.02,0.98,0.5,1,1,0.48,3.99,1.03,0.5,1,1,0.5,4]),
    \legato, Pseq([25.81,4.07,1.37,0.77,0.37,1.84,1.02,3.91,1.31,0.78,0.39,3.09,0.88])
));
)

( // composed patterns
Seq().compose(\together,Ppar([
	Pseq([Seq().pat(\mydrums)],4),
	Seq().pat(\bass),
	Seq().pat(\jp)
]))
)

( // queue
Seq().queue([]);
)

( // fx
Seq().setFxChain(\unodrum, [], enabled: true);
Seq().setFxChain(\jp08, [
	FxInsert(FxBankGain, (gain: 0.47302882)),
	FxInsert(FxBankNHHall, (drywet: -0.60961083, decay: 3.58257569, stereo: 0.5, lowfreq: 150.71318589, lowratio: 0.5, hifreq: 3785.74406688, hiratio: 0.5, earlydiffusion: 0.5, latediffusion: 0.5, modrate: 0.2, moddepth: 0.3, predelay: 0.01258925)),
	FxInsert(FxBankTanh, (inputgain: 11.48153621, outputgain: 0.07585776))
], enabled: true);
Seq().setFxChain(\unosynth, [
	FxInsert(FxBankDelay, (drywet: -0.88387683, decay: 3.58257569, leftdelay: 1, rightdelay: 1, wander: 0))
], enabled: true);
)
