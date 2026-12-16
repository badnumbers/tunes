Metronome {
	classvar prVolume = 0;
	classvar synthDefSent = false;
	classvar prClocks;
	classvar prPlayingClock;

	*clockStarted {
		|clock|
		Validator.validateMethodParameterType(clock, TempoClock, "clock", "Metronome", "clockStarted");
		if (clock.isRunning.not, {
			^this;
		});
		if (prClocks.isNil, {
			prClocks = Array.new;
		});
		prClocks.remove(clock);
		prClocks = prClocks.add(clock);
		this.prSync;
	}

	*clockStopped {
		|clock|
		Validator.validateMethodParameterType(clock, TempoClock, "clock", "Metronome", "clockStopped");
		if (prClocks.notNil, {
			prClocks.remove(clock);
		});
		if (prPlayingClock === clock, {
			prPlayingClock = nil;
		});
		this.prSync;
	}

	*initClass {
		prClocks = Array.new;
	}

	*isPlaying {
		^Pdef(\metronome).isPlaying;
	}

	*prActiveClock {
		var clock;
		if (prClocks.isNil, { ^nil });
		clock = nil;
		prClocks.reverseDo({
			|each|
			if (clock.isNil and: { each.isRunning }, {
				clock = each;
			});
		});
		^clock;
	}

	*prPlay {
		|clock|
		if (clock.isNil or: { clock.isRunning.not }, {
			^this;
		});
		if (Server.default.serverRunning.not, {
			Setup.server;
			Server.default.doWhenBooted({ this.prSync });
			^this;
		});
		if (synthDefSent.not, {
			SynthDef(\metronome, { |out, gate = 0.5, amp = 0.5|
				var audio;
				audio = WhiteNoise.ar;
				audio = audio * HPF.ar(audio, 10000);
				audio = audio * Env.perc(0, 0.1, amp, -12).kr(Done.freeSelf, gate);
				Out.ar(out, audio!2);
			}).add;
			synthDefSent = true;
		});
		if (this.isPlaying, {
			Pdef(\metronome).stop;
		});
		prPlayingClock = clock;
		Pdef(\metronome,
			PmonoArtic(\metronome,
				\dur, 0.5,
				\amp, Pseq([1, 0.2], inf) * Pfunc({ prVolume }),
				\freq, Pwhite(1, 8) * 100,
				\legato, 0.2,
				\trig, 1
			)
		).play(clock, quant: 1);
	}

	*prStopClick {
		prPlayingClock = nil;
		if (this.isPlaying, {
			Pdef(\metronome).stop;
		});
	}

	*prSync {
		var clock;
		// Function.defer runs at once on the main thread. That thread's clock is not
		// AppClock, so defer would call prSync again immediately and never return.
		if (thisThread.clock != AppClock, {
			AppClock.sched(0.0, { this.prSync; nil });
			^this;
		});
		if (prVolume == 0, {
			this.prStopClick;
			^this;
		});
		clock = this.prActiveClock;
		if (clock.isNil, {
			this.prStopClick;
			^this;
		});
		if (this.isPlaying and: { prPlayingClock === clock }, {
			^this;
		});
		this.prPlay(clock);
	}

	*volume {
		^prVolume;
	}

	*volume_ {
		|newValue|
		Validator.validateMethodParameterType(newValue, SimpleNumber, "newValue", "Metronome", "volume_");
		prVolume = newValue.clip(0, 1);
		this.prSync;
	}
}
