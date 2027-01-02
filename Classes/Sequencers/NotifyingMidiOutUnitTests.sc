NotifyingMidiOutProbe {
	var prCalls;

	calls {
		^prCalls;
	}

	init {
		prCalls = List.new;
	}

	latency {
		^0.2;
	}

	*new {
		^super.new.init;
	}

	noteOff {
		|chan, note, veloc|
		prCalls.add([\noteOff, chan, note, veloc]);
	}

	noteOn {
		|chan, note, veloc|
		prCalls.add([\noteOn, chan, note, veloc]);
	}

	uid {
		^7;
	}
}

NotifyingMidiOutUnitTests : BNUnitTest {
	test_listener__nilStopsNotifications {
		var heard, port, wrapper;
		port = NotifyingMidiOutProbe();
		heard = List.new;
		wrapper = NotifyingMidiOut(port, { |cmd, note, chan|
			heard.add([cmd, note, chan]);
		});
		wrapper.noteOn(1, 60, 100);
		wrapper.listener_(nil);
		wrapper.noteOff(1, 60, 0);
		this.assertEquals(heard.size, 1, "a cleared listener is not called");
		this.assertEquals(heard[0], [\noteOn, 60, 1], "noteOn reports the channel");
		this.assertEquals(port.calls.size, 2, "the port still receives the note-off");
	}

	test_new_rejectsAnObjectThatDoesNotQuack {
		this.assertException({
			NotifyingMidiOut((), { });
		}, Error, "an object that does not respond to noteOn is refused");
	}

	test_noteOff_forwardsBeforeTheListener {
		var forwardedFirst, heard, port, wrapper;
		port = NotifyingMidiOutProbe();
		heard = List.new;
		forwardedFirst = false;
		wrapper = NotifyingMidiOut(port, { |cmd, note, chan|
			forwardedFirst = port.calls.size == 1;
			heard.add([cmd, note, chan]);
		});
		wrapper.noteOff(2, 61, 0);
		this.assertEquals(forwardedFirst, true, "the port receives noteOff before the listener");
		this.assertEquals(port.calls[0], [\noteOff, 2, 61, 0], "noteOff reaches the inner port");
		this.assertEquals(heard[0], [\noteOff, 61, 2], "noteOff reaches the listener");
	}

	test_noteOn_forwardsBeforeTheListener {
		var forwardedFirst, heard, port, wrapper;
		port = NotifyingMidiOutProbe();
		heard = List.new;
		forwardedFirst = false;
		wrapper = NotifyingMidiOut(port, { |cmd, note, chan|
			forwardedFirst = port.calls.size == 1;
			heard.add([cmd, note, chan]);
		});
		wrapper.noteOn(1, 60, 90);
		this.assertEquals(forwardedFirst, true, "the port receives noteOn before the listener");
		this.assertEquals(port.calls[0], [\noteOn, 1, 60, 90], "noteOn reaches the inner port");
		this.assertEquals(heard[0], [\noteOn, 60, 1], "noteOn reaches the listener");
	}

	test_uid_isForwarded {
		var wrapper;
		wrapper = NotifyingMidiOut(NotifyingMidiOutProbe(), { });
		this.assertEquals(wrapper.uid, 7, "uid is forwarded");
		this.assertEquals(wrapper.latency, 0.2, "latency is forwarded");
	}
}
