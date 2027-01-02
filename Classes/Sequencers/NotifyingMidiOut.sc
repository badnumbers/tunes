NotifyingMidiOut {
	var prListener;
	var prMidiOut;

	doesNotUnderstand {
		|selector ... args, kwargs|
		if (kwargs.isNil or: { kwargs.size == 0 }, {
			^prMidiOut.perform(selector, *args);
		});
		^prMidiOut.performArgs(selector, args, kwargs);
	}

	init {
		|midiOut, listener|
		prMidiOut = midiOut;
		prListener = listener;
	}

	listener_ {
		|listener|
		Validator.validateMethodParameterType(listener, Function, "listener", "NotifyingMidiOut", "listener_", allowNil: true);
		prListener = listener;
	}

	midiOut {
		^prMidiOut;
	}

	*new {
		|midiOut, listener|
		this.prValidatePort(midiOut);
		Validator.validateMethodParameterType(listener, Function, "listener", "NotifyingMidiOut", "new");
		^super.new.init(midiOut, listener);
	}

	noteOff {
		|chan, note, veloc|
		prMidiOut.noteOff(chan, note, veloc);
		if (prListener.notNil, {
			prListener.value(\noteOff, note, chan);
		});
	}

	noteOn {
		|chan, note, veloc|
		prMidiOut.noteOn(chan, note, veloc);
		if (prListener.notNil, {
			prListener.value(\noteOn, note, chan);
		});
	}

	*prValidatePort {
		|midiOut|
		[\noteOn, \noteOff, \uid, \latency].do({ |selector|
			if (midiOut.respondsTo(selector).not, {
				Error(format("The 'midiOut' parameter of NotifyingMidiOut.new() must respond to %. The value %, which has the class %, was provided.", selector, midiOut, midiOut.class)).throw;
			});
		});
	}
}
