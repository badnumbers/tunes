Setup {
	classvar prMidiOut;
	classvar prSoundcardBusesReserved = 0;
	classvar prTestMidiOut;
	classvar prTestMode = false;

	*initClass {
		Class.initClassTree(ServerBoot);
		// Boot builds a new allocator from clientID_ before ServerBoot runs.
		// A reservation made earlier is gone, so reserve again from here.
		ServerBoot.add({
			Setup.prOnServerBoot;
		});
	}

	*midi {
		if (prTestMode, {
			if (prTestMidiOut.isNil, {
				prTestMidiOut = SetupTestMidiOut();
			});
			^prTestMidiOut;
		});
		if (prMidiOut.isMemberOf(MIDIOut) == false, {
			if (MIDIClient.initialized, {
				MIDIClient.list;
			}, {
				MIDIClient.init;
			});
			prMidiOut = MIDIOut.newByName(Config.midi.deviceName, Config.midi.portName).latency_(Server.default.latency);
		});

		^prMidiOut;
	}

	*prOnServerBoot {
		prSoundcardBusesReserved = 0;
		this.prReserveSoundcardBuses;
	}

	*prReserveSoundcardBuses {
		var allocator, server, start;
		server = Server.default;
		start = server.options.firstPrivateBus;
		allocator = server.audioBusAllocator;
		if (allocator.isNil, { ^this });
		if (allocator.addrOffset >= start, {
			prSoundcardBusesReserved = start;
			^this;
		});
		if (prSoundcardBusesReserved >= start, { ^this });
		(allocator.addrOffset .. (start - 1)).do({
			|busIndex|
			allocator.reserve(busIndex, 1, false);
		});
		prSoundcardBusesReserved = start;
	}

	*server {
		|condition|
		var numInputBusChannels = 2;
		var numOutputBusChannels = 2;
		var server = Server.default;
		if (prTestMode, {
			^this;
		});
		postln("STARTING SERVER");
		if (Config.server.notNil, {
			numInputBusChannels = Config.server.numInputBusChannels;
			numOutputBusChannels = Config.server.numOutputBusChannels;
		});
		server.options.numInputBusChannels_(numInputBusChannels);
		server.options.numOutputBusChannels_(numOutputBusChannels);
		// Already running: boot will not rebuild the allocator, so reserve now.
		// Not running: clientID_ builds a new allocator during boot and drops any
		// reservation made before that. ServerBoot reserves again afterwards.
		if (server.serverRunning, {
			this.prReserveSoundcardBuses;
		});
		if (condition.isMemberOf(Condition), {
			server.bootSync(condition);
		}, {
			server.boot;
		});
		if (condition.isMemberOf(Condition), {
			server.sync(condition);
		});
	}

	*testMode {
		^prTestMode;
	}

	*testMode_ {
		|value|
		Validator.validateMethodParameterType(value, Boolean, "value", "Setup", "testMode_");
		prTestMode = value;
	}
}