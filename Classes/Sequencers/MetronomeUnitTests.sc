MetronomeUnitTests : BNUnitTest {
	var prClock;
	var prHolder;
	var prSequencer;

	setUp {
		super.setUp;
		Metronome.volume_(0);
	}

	tearDown {
		if (prSequencer.notNil and: { prHolder.notNil }, {
			prSequencer.releasePlaybackClock(prHolder);
		});
		if (prClock.notNil, {
			Metronome.clockStopped(prClock);
			if (prClock.isRunning, {
				prClock.stop;
			});
		});
		Metronome.volume_(0);
		prClock = nil;
		prHolder = nil;
		prSequencer = nil;
		0.05.wait;
		super.tearDown;
	}

	test_clockStarted_outsideAppClock_returns {
		var done;
		done = false;
		Routine({
			prClock = TempoClock.new;
			Metronome.clockStarted(prClock);
			Metronome.clockStopped(prClock);
			prClock.stop;
			done = true;
		}).play(SystemClock);
		0.2.wait;
		this.assertEquals(done, true, "clockStarted returns when called off AppClock");
	}

	test_clockStarted_nil_throws {
		this.assertException({
			Metronome.clockStarted(nil);
		}, Error, "clockStarted rejects nil");
	}

	test_clockStarted_stoppedClock_doesNotStartIt {
		prClock = TempoClock.new;
		prClock.stop;
		Metronome.volume_(0.4);
		Metronome.clockStarted(prClock);
		this.assertEquals(prClock.isRunning, false, "clockStarted leaves a stopped clock stopped");
		0.05.wait;
		this.assertEquals(prClock.isRunning, false, "a later sync still leaves the clock stopped");
		this.assertEquals(Metronome.isPlaying, false, "the metronome stays silent while the clock is stopped");
	}

	test_clockStopped_doesNotStopARunningPlaybackClock {
		prSequencer = Sequencer();
		prHolder = ();
		prClock = prSequencer.acquirePlaybackClock(prHolder).clock;
		0.05.wait;
		this.assertEquals(prClock.isRunning, true, "acquiring the clock starts it");
		this.assertEquals(Metronome.isPlaying, false, "volume 0 keeps the metronome silent");
		Metronome.clockStopped(prClock);
		0.05.wait;
		this.assertEquals(prClock.isRunning, true, "forgetting the clock leaves it running");
		prSequencer.releasePlaybackClock(prHolder);
		prHolder = nil;
		0.05.wait;
		this.assertEquals(prClock.isRunning, false, "the holder releasing stops the clock");
		this.assertEquals(Metronome.isPlaying, false, "the metronome stays off after the clock stops");
	}

	test_volume_aboveZero_doesNotPlayWithoutARunningClock {
		Metronome.volume_(1.2);
		this.assertEquals(Metronome.volume, 1, "volume clips to 1");
		0.05.wait;
		this.assertEquals(Metronome.isPlaying, false, "volume above zero does not start the metronome");
		Metronome.volume_(-1);
		this.assertEquals(Metronome.volume, 0, "volume clips to 0");
		0.05.wait;
		this.assertEquals(Metronome.isPlaying, false, "volume 0 stays silent");
	}

	test_volume_rejectsANonNumber {
		this.assertException({
			Metronome.volume_(\loud);
		}, Error, "volume must be a number");
	}

	test_volume_zero_leavesARunningPlaybackClockRunning {
		prSequencer = Sequencer();
		prHolder = ();
		prClock = prSequencer.acquirePlaybackClock(prHolder).clock;
		Metronome.volume_(0);
		0.05.wait;
		this.assertEquals(prClock.isRunning, true, "volume 0 does not stop the playback clock");
		this.assertEquals(Metronome.isPlaying, false, "volume 0 keeps the metronome silent");
	}
}
