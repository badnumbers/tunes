Tuner {
	classvar prAdapter;
	classvar prVolume = 0;

	*prFree {
		if (prAdapter.notNil, {
			prAdapter.free;
			prAdapter = nil;
		});
	}

	*volume {
		^prVolume;
	}

	*volume_ {
		|newValue|
		var clipped;
		Validator.validateMethodParameterType(newValue, SimpleNumber, "newValue", "Tuner", "volume_");
		clipped = newValue.clip(0, 1);
		if (clipped == 0, {
			this.prFree;
			prVolume = 0;
		}, {
			prVolume = clipped;
			if (prAdapter.isNil, {
				prAdapter = MidiToScAdapter(\default, volume: prVolume);
			}, {
				prAdapter.volume_(prVolume);
			});
		});
	}
}
