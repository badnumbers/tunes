MidiToScAdapter {
	var prGroup;
	var prMIDIdefNameNoteOn;
	var prMIDIdefNameNoteOff;
	var prPlayingNotes;
	var prFreed = false;
	var prVolume = 1;

	free {
		prFreed = true;
		prGroup.tryPerform(\free);
		MIDIdef(prMIDIdefNameNoteOn).tryPerform(\free);
		MIDIdef(prMIDIdefNameNoteOff).tryPerform(\free);
	}

	init {
		|synthDefName,midiChannel,volume|
		Validator.validateMethodParameterType(synthDefName,Symbol,"synthDefName","MidiToScAdapter","new");
		Validator.validateMethodParameterType(midiChannel,Integer,"midiChannel","MidiToScAdapter","new",allowNil:true);

		if (midiChannel.notNil,{
			if ((midiChannel < 0) || (midiChannel > 15),{
				Error(format("The parameter midiChannel passed to the init method of MidiToScAdapter must be between 0 and 15 inclusive. The value % was provided.", midiChannel));
			});
		});

		prMIDIdefNameNoteOn = format("%_%_%", synthDefName, \noteOn, midiChannel);
		prMIDIdefNameNoteOff = format("%_%_%", synthDefName, \noteOff, midiChannel);
		prPlayingNotes = Dictionary();
		prVolume = volume;

		Setup.midi;
		Setup.server;
		Server.default.doWhenBooted({
			var releaseNoteFunc;
			if (prFreed.not, {
				prGroup = Group();
				releaseNoteFunc = { |noteNumber|
					var playing = prPlayingNotes[noteNumber];
					if (playing.notNil, {
						playing[0].set(\gate, 0);
						prPlayingNotes[noteNumber] = nil;
					});
				};
				MIDIdef(prMIDIdefNameNoteOn,{
					|velocity, noteNumber, chan, src|
					noteNumber = noteNumber.asInteger;
					if (velocity == 0, {
						releaseNoteFunc.value(noteNumber);
					}, {
						var prev = prPlayingNotes[noteNumber];
						if (prev.notNil, {
							prev[0].set(\gate, 0);
						});
						prPlayingNotes[noteNumber] = [
							Synth(synthDefName, args:[\freq, noteNumber.midicps, \amp, (velocity / 127) * prVolume], target: prGroup),
							velocity
						];
					});
				}, msgType: \noteOn, chan: midiChannel);

				MIDIdef(prMIDIdefNameNoteOff,{
					|velocity, noteNumber, chan, src|
					releaseNoteFunc.value(noteNumber.asInteger);
				}, msgType: \noteOff, chan: midiChannel);
			});
		});

	}

	*new {
		|synthDefName,midiChannel,volume=1|
		Validator.validateMethodParameterType(volume, SimpleNumber, "volume", "MidiToScAdapter", "new");
		^super.new.init(synthDefName, midiChannel, volume.clip(0, 1));
    }

	set {
		|... parameters|
		prGroup.tryPerform(\set, *parameters);
	}

	volume {
		^prVolume;
	}

	volume_ {
		|newValue|
		Validator.validateMethodParameterType(newValue, SimpleNumber, "newValue", "MidiToScAdapter", "volume_");
		prVolume = newValue.clip(0, 1);
		prPlayingNotes.do({
			|playing|
			if (playing.notNil, {
				playing[0].set(\amp, (playing[1] / 127) * prVolume);
			});
		});
	}
}