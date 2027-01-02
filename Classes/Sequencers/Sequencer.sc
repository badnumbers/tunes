Sequencer {

	classvar prByDocument;
	classvar prEmbedStacks;

	var prChipOrigins;
	var prDocument;
	var prEventStreamPlayer;
	var prFxChains;
	var prGui;
	var prHolders;
	var prNoteOffGeneration = 0;
	var prNotifyingMidiOut;
	var prPatternFinished = false;
	var prPatternHolder;
	var prPlaybackClock;
	var prPlayingId;
	var prPlayingQueueIndex;
	var prPostKeySets;
	var prPreKeySets;
	var prPreviousOnClose;
	var prQueue;
	var prQueueGeneration = 0;
	var prQueuePlaying = false;
	var prSequences;
	var prSoundingNotes;
	var prSubTempo = 1;
	var prTempo = 2;

	acquirePlaybackClock {
		|holder|
		var isTransportStart;
		if (holder.isNil, {
			Error("The 'holder' parameter of Sequencer.acquirePlaybackClock() must not be nil.").throw;
		});
		if (prHolders.includes(holder), {
			^(clock: prPlaybackClock, isTransportStart: false);
		});
		isTransportStart = prPlaybackClock.isNil;
		if (isTransportStart, {
			prPlaybackClock = TempoClock.new(this.prClockTempo);
			prPlaybackClock.beats_(0);
		});
		prHolders.add(holder);
		if (isTransportStart, {
			Metronome.clockStarted(prPlaybackClock);
		});
		^(clock: prPlaybackClock, isTransportStart: isTransportStart);
	}

	addGlobalPreKeys {
		|keysArray|
		Validator.validateMethodParameterType(keysArray, Array, "keysArray", "Sequencer", "addGlobalPreKeys");

		// TODO validate keysArray - even numbered, every even numbered element is a Symbol

		this.prAddKeySet(prPreKeySets,AutoKeySet({true},keysArray));
	}

	addMidiSequence {
		|id,synthId,pattern|
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "addMidiSequence");
		Validator.validateMethodParameterType(synthId, Symbol, "synthId", "Sequencer", "addMidiSequence");
		Validator.validateMethodParameterType(pattern, Pattern, "pattern", "Sequencer", "addMidiSequence");

		if (prSequences.includesKey(id),{
			warn(format("Overwrote sequence %.", id));
		});
		prSequences.put(id, Sequence(id,pattern,\midi,synthId));
		this.changed(\midiSequenceAdded, id);
	}

	addSynthesizerPostKeys {
		|synthId,keysArray|
		Validator.validateMethodParameterType(synthId, Symbol, "synthId", "Sequencer", "addSynthesizerPostKeys");
		Validator.validateMethodParameterType(keysArray, Array, "keysArray", "Sequencer", "addSynthesizerPostKeys");

		// TODO validate keysArray - even numbered, every even numbered element is a Symbol

		this.prAddKeySet(prPostKeySets,AutoKeySet({|sequence|sequence.synthId==synthId},keysArray));
	}

	arrange {
		|origins|
		var copy;
		Validator.validateMethodParameterType(origins, Dictionary, "origins", "Sequencer", "arrange");
		copy = Dictionary.new;
		origins.keysValuesDo({
			|key, value|
			Validator.validateMethodParameterType(key, Symbol, "key", "Sequencer", "arrange");
			Validator.validateMethodParameterType(value, Point, "value", "Sequencer", "arrange");
			copy.put(key, value);
		});
		prChipOrigins = copy;
		this.changed(\arrangement, this.chipOrigins);
	}

	chipOrigin {
		|id|
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "chipOrigin");
		^prChipOrigins[id];
	}

	chipOrigins {
		^prChipOrigins.copy;
	}

	compose {
		|id, pattern|
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "compose");
		Validator.validateMethodParameterType(pattern, Pattern, "pattern", "Sequencer", "compose");
		if (prSequences.includesKey(id), {
			warn(format("Overwrote sequence %.", id));
		});
		prSequences.put(id, Sequence(id, pattern, \composition, nil));
		this.changed(\midiSequenceAdded, id);
	}

	document {
		^prDocument;
	}

	fxChain {
		|synthId|
		var stored;
		Validator.validateMethodParameterType(synthId, Symbol, "synthId", "Sequencer", "fxChain");
		stored = prFxChains[synthId];
		if (stored.isNil, { ^nil });
		^(inserts: stored.inserts.copy, enabled: stored.enabled);
	}

	fxChainIds {
		^prFxChains.keys.asArray;
	}

	init {
		prPreKeySets = List();
		prPostKeySets = List();
		prSequences = Dictionary();
		prHolders = IdentitySet.new;
		prPlaybackClock = nil;
		prTempo = 2;
		prPatternHolder = Object.new;
		prSoundingNotes = OrderedIdentitySet.new;
		prNoteOffGeneration = 0;
		prPatternFinished = false;
		prChipOrigins = Dictionary.new;
		prFxChains = IdentityDictionary.new;
		prPlayingId = nil;
		prQueue = [];
		prPlayingQueueIndex = nil;
		prQueuePlaying = false;
		prQueueGeneration = 0;
		Setup.midi;
		PipeWire.connectMidiKeyboards;
		Setup.server;
	}

	*initClass {
		prByDocument = IdentityDictionary.new;
		prEmbedStacks = IdentityDictionary.new;
	}

	midiChannelFor {
		|id|
		var sequence;
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "midiChannelFor");
		sequence = prSequences[id];
		if (sequence.isNil or: { sequence.synthId.isNil }, { ^nil });
		^Synths(sequence.synthId).midiChannel;
	}

	*new {
		|document|
		var existing;
		Validator.validateMethodParameterType(document, Document, "document", "Sequencer", "new", allowNil: true);
		if (document.isNil, {
			^super.new.init;
		});
		if (prByDocument.isNil, {
			prByDocument = IdentityDictionary.new;
		});
		existing = prByDocument[document];
		if (existing.notNil, {
			^existing;
		});
		existing = super.new.init;
		existing.prBindDocument(document);
		^existing;
	}

	notifyingMidiOut_ {
		|midiOut|
		Validator.validateMethodParameterType(midiOut, NotifyingMidiOut, "midiOut", "Sequencer", "notifyingMidiOut_", allowNil: true);
		prNotifyingMidiOut = midiOut;
	}

	pat {
		|id|
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "pat");
		^SeqPat(this, id);
	}

	patternStructure {
		|id|
		var sequence;
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "patternStructure");
		sequence = prSequences[id];
		if (sequence.isNil or: { sequence.type != \composition }, {
			^nil;
		});
		^(PatternStructure.from(sequence.pattern, this, id));
	}

	placeChip {
		|id, origin|
		var point;
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "placeChip");
		Validator.validateMethodParameterType(origin, Point, "origin", "Sequencer", "placeChip");
		point = origin.x.round.asInteger @ origin.y.round.asInteger;
		prChipOrigins.put(id, point);
		this.changed(\arrangement, this.chipOrigins);
	}

	play {
		|sequenceId,loop=false|
		var acquired, repeats, sequencer;
		if (loop == true, {
			repeats = inf;
		}, {
			repeats = 1;
		});
		Validator.validateMethodParameterType(sequenceId, Symbol, "sequenceId", "Sequencer", "play");
		this.stop;
		prPatternFinished = false;
		prPlayingQueueIndex = nil;
		prQueuePlaying = false;
		prPlayingId = sequenceId;
		this.changed(\playing, sequenceId);
		sequencer = this;
		acquired = this.acquirePlaybackClock(prPatternHolder);
		prEventStreamPlayer = Pfset(
			{},
			Pspawner({
				|sp|
				repeats.do({
					sp.seq(sequencer.pat(sequenceId));
				});
			}),
			{
				prPatternFinished = true;
				if (prSoundingNotes.isEmpty, {
					sequencer.releasePlaybackClock(prPatternHolder);
				});
			}
		).play(acquired.clock);
	}

	playQueue {
		|fromIndex=0|
		var acquired, first, generation, items, sequencer, startIndex;
		Validator.validateMethodParameterType(fromIndex, Integer, "fromIndex", "Sequencer", "playQueue");
		if (prQueue.isEmpty, {
			warn("The playback queue is empty.");
			^this;
		});
		if ((fromIndex < 0) or: { fromIndex >= prQueue.size }, {
			Error(format("The fromIndex parameter of Sequencer.playQueue() must be between 0 and %. The value % was provided.", prQueue.size - 1, fromIndex)).throw;
		});
		this.stop;
		items = this.prCopyQueue(prQueue).copyRange(fromIndex, prQueue.size - 1);
		startIndex = fromIndex;
		first = items[0];
		prPatternFinished = false;
		prQueuePlaying = true;
		prPlayingQueueIndex = startIndex;
		prPlayingId = first.id;
		this.changed(\playing, first.id);
		this.changed(\queuePlaying, startIndex);
		sequencer = this;
		generation = prQueueGeneration;
		acquired = this.acquirePlaybackClock(prPatternHolder);
		prEventStreamPlayer = Pfset(
			{},
			Pspawner({
				|sp|
				items.do({
					|item, offset|
					var index;
					index = startIndex + offset;
					if (offset > 0, {
						sequencer.prBeginQueueItem(generation, index, item.id);
					});
					item.repeats.do({
						sp.seq(sequencer.pat(item.id));
					});
				});
			}),
			{
				prPatternFinished = true;
				sequencer.prQueuePlaybackFinished(generation);
				if (prSoundingNotes.isEmpty, {
					sequencer.releasePlaybackClock(prPatternHolder);
				});
			}
		).play(acquired.clock);
	}

	playingId {
		^prPlayingId;
	}

	prAddKeySet {
		|existingkeysets,newkeyset|
		existingkeysets.do({
			|existingkeyset|
			if (existingkeyset.hash == newkeyset.hash, {
				warn(postln("A keyset is being replaced."));
				existingkeysets.remove(existingkeyset);
			});
		});

		existingkeysets.add(newkeyset);
	}

	prApplyClockTempo {
		if (prPlaybackClock.notNil, {
			prPlaybackClock.tempo_(this.prClockTempo);
		});
	}

	*prAt {
		|document|
		if (prByDocument.isNil, { ^nil });
		^prByDocument[document];
	}

	prBeginQueueItem {
		|generation, index, id|
		if (generation != prQueueGeneration, { ^this });
		if (prQueuePlaying.not, { ^this });
		prPlayingQueueIndex = index;
		prPlayingId = id;
		{
			if (generation == prQueueGeneration and: { prQueuePlaying }, {
				this.changed(\playing, id);
				this.changed(\queuePlaying, index);
			});
		}.defer;
	}

	prBindDocument {
		|document|
		var previous;
		previous = document.onClose;
		prPreviousOnClose = previous;
		prDocument = document;
		if (prByDocument.isNil, {
			prByDocument = IdentityDictionary.new;
		});
		prByDocument[document] = this;
		document.onClose_({ |doc|
			this.prCloseWithDocument;
			previous.value(doc);
		});
	}

	prClockTempo {
		^(prTempo * prSubTempo);
	}

	prCloseWithDocument {
		var document, gui, previous;
		previous = prPreviousOnClose;
		prPreviousOnClose = nil;
		document = prDocument;
		prDocument = nil;
		if (document.notNil, {
			document.onClose_(previous);
			if (prByDocument.notNil and: { prByDocument.includesKey(document) }, {
				prByDocument.removeAt(document);
			});
		});
		this.stop;
		gui = prGui;
		prGui = nil;
		if (gui.notNil, {
			{ gui.close }.defer;
		});
	}

	prCopyQueue {
		|items|
		^items.collect({
			|item|
			(id: item.id, repeats: item.repeats);
		});
	}

	prEmbedNamed {
		|id, inval|
		var sequence, stack;
		if (prEmbedStacks.isNil, {
			prEmbedStacks = IdentityDictionary.new;
		});
		stack = prEmbedStacks[thisThread];
		if (stack.isNil, {
			stack = IdentitySet.new;
			prEmbedStacks[thisThread] = stack;
		});
		if (stack.includes(id), {
			Error(format("The sequence % contains itself.", id)).throw;
		});
		sequence = prSequences[id];
		if (sequence.isNil, {
			Error(format("The sequence % was not found.", id)).throw;
		});
		stack.add(id);
		protect {
			if (sequence.type == \composition, {
				inval = sequence.pattern.embedInStream(inval);
			}, {
				inval = this.prWrapSequence(sequence).embedInStream(inval);
			});
		} {
			stack.remove(id);
			if (stack.isEmpty, {
				prEmbedStacks.removeAt(thisThread);
			});
		};
		^inval;
	}

	prGuiClosed {
		|gui|
		if (prGui === gui, {
			prGui = nil;
		});
	}

	prQueuePlaybackFinished {
		|generation|
		if (generation != prQueueGeneration, { ^this });
		if (prQueuePlaying.not, { ^this });
		prQueuePlaying = false;
		prPlayingId = nil;
		prPlayingQueueIndex = nil;
		prEventStreamPlayer = nil;
		{
			if (generation == prQueueGeneration, {
				this.changed(\playing, nil);
				this.changed(\queuePlaying, nil);
			});
		}.defer;
	}

	prReleaseSoundingNotes {
		var notes;
		prNoteOffGeneration = prNoteOffGeneration + 1;
		notes = prSoundingNotes.asArray;
		prSoundingNotes.clear;
		notes.do({ |note|
			note.midiout.noteOff(note.chan, note.midinote, note.veloc);
		});
	}

	prSequenceAt {
		|id|
		^prSequences[id];
	}

	prTrackMidiEvent {
		|event|
		var amps, chan, clock, generation, lag, midiout, notes, sustain;
		if (event.isRest, { ^nil });
		if ((event.midicmd ? \noteOn) != \noteOn, { ^nil });
		midiout = event.midiout;
		chan = event.chan ? 0;
		notes = event.midinote.asArray;
		amps = event.amp.asArray;
		sustain = event.sustain ? 0;
		lag = event.lag;
		generation = prNoteOffGeneration;
		clock = thisThread.clock;
		notes.do({ |midinote, index|
			var amp, noteSustain, sounding, veloc;
			amp = if (amps.size == 1, { amps[0] }, { amps.wrapAt(index) });
			veloc = (amp * 127).clip(0, 127).asInteger;
			noteSustain = if (sustain.isSequenceableCollection, { sustain.wrapAt(index) }, { sustain });
			if (lag.isNumber, { noteSustain = noteSustain + lag });
			sounding = (midiout: midiout, chan: chan, midinote: midinote, veloc: veloc);
			prSoundingNotes.add(sounding);
			clock.sched(noteSustain, {
				if (generation == prNoteOffGeneration, {
					midiout.noteOff(chan, midinote, veloc);
					prSoundingNotes.remove(sounding);
					if (prPatternFinished and: { prSoundingNotes.isEmpty }, {
						this.releasePlaybackClock(prPatternHolder);
					});
				});
				nil
			});
		});
	}

	prValidatedQueue {
		|items|
		var copy;
		Validator.validateMethodParameterType(items, Array, "items", "Sequencer", "queue");
		copy = [];
		items.do({
			|item|
			var id, repeats;
			Validator.validateMethodParameterType(item, Dictionary, "items", "Sequencer", "queue");
			id = item.id;
			repeats = item.repeats;
			Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "queue");
			Validator.validateMethodParameterType(repeats, Integer, "repeats", "Sequencer", "queue");
			if (repeats < 1, {
				Error(format("The repeats value of Sequencer.queue() must be at least 1. The value % was provided.", repeats)).throw;
			});
			copy = copy.add((id: id, repeats: repeats));
		});
		^copy;
	}

	prWrapSequence {
		|sequence|
		var midiout, postKeys, preKeys, synthClass;
		preKeys = List.newUsing([
			\amp, 0.5,
			\timingOffset, 0
		]);
		postKeys = List();

		if (sequence.type == \midi, {
			// A synth created while test mode is on keeps the silent test port.
			// Drum notes must use the live port the notifier already holds, and must not notify.
			if (prNotifyingMidiOut.isNil, {
				midiout = Synths(sequence.synthId).midiout;
			}, {
				synthClass = this.synthesizerClassFor(sequence.id);
				if (synthClass.isNil or: { synthClass.isDrumMachine.not }, {
					midiout = prNotifyingMidiOut;
				}, {
					midiout = prNotifyingMidiOut.midiOut;
				});
			});
			[
				\type, \midi,
				\midiout, midiout,
				\chan, this.midiChannelFor(sequence.id),
			].do({
				|element|
				preKeys.add(element);
			});
			[
				\hasGate, false,
				\callback, Pfunc({ |event|
					var previous;
					previous = event.callback;
					{ |played|
						this.prTrackMidiEvent(played);
						if (previous.notNil, { previous.value(played) });
					}
				})
			].do({
				|element|
				postKeys.add(element);
			});
		});

		prPreKeySets.do({
			|preKeySet, index|
			if (preKeySet.selectFunc.value(sequence), {
				preKeySet.keysArray.do({
					|newKey, newKeyIndex|
					if (newKeyIndex % 2 == 0, {
						preKeys.do({
							|existingKey, existingIndex|
							if (index % 2 == 0, {
								if (newKey == existingKey, {
									warn(format("The new pre-key % duplicates the existing pre-key % for sequence ID %.", newKey, existingKey, sequence.id));
								});
							});
						});
					});
					preKeys.add(newKey);
				});
			});
		});

		prPostKeySets.do({
			|postKeySet, index|
			if (postKeySet.selectFunc.value(sequence), {
				postKeySet.keysArray.do({
					|newKey, newKeyIndex|
					if (newKeyIndex % 2 == 0, {
						postKeys.do({
							|existingKey, existingIndex|
							if (index % 2 == 0, {
								if (newKey == existingKey, {
									warn(format("The new post-key % duplicates the existing post-key % for sequence ID %.", newKey, existingKey, sequence.id));
								});
							});
						});
					});
					postKeys.add(newKey);
				});
			});
		});

		if (sequence.type == \midi, {
			[
				\lag, Pkey(\timingOffset)
			].do({
				|element|
				postKeys.add(element);
			});
		});

		^Pchain(
			Pbind(*postKeys),
			sequence.pattern,
			Pbind(*preKeys)
		);
	}

	queue {
		|items|
		prQueue = this.prValidatedQueue(items);
		this.changed(\queue, this.queueItems);
	}

	queueItems {
		^this.prCopyQueue(prQueue);
	}

	queuePlayingIndex {
		^prPlayingQueueIndex;
	}

	releasePlaybackClock {
		|holder|
		var clock;
		if (holder.isNil, {
			Error("The 'holder' parameter of Sequencer.releasePlaybackClock() must not be nil.").throw;
		});
		prHolders.remove(holder);
		if (prHolders.isEmpty && { prPlaybackClock.notNil }, {
			clock = prPlaybackClock;
			prPlaybackClock = nil;
			Metronome.clockStopped(clock);
			{ if (clock.isRunning, { clock.stop }); nil }.defer;
		});
	}

	sequenceIds {
		^prSequences.keys.asArray;
	}

	setFxChain {
		|synthId, inserts, enabled = true|
		Validator.validateMethodParameterType(synthId, Symbol, "synthId", "Sequencer", "setFxChain");
		Validator.validateMethodParameterType(inserts, Array, "inserts", "Sequencer", "setFxChain");
		Validator.validateMethodParameterType(enabled, Boolean, "enabled", "Sequencer", "setFxChain");
		inserts.do({
			|insert|
			Validator.validateMethodParameterType(insert, FxInsert, "inserts", "Sequencer", "setFxChain");
		});
		prFxChains.put(synthId, (inserts: inserts.copy, enabled: enabled));
		this.changed(\fxChain, synthId);
	}

	showGui {
		if (prGui.notNil, {
			prGui.front;
			^this;
		});
		prGui = SequencerGui(this);
		^this;
	}

	stop {
		var wasPlaying, wasQueuePlaying;
		wasPlaying = prPlayingId.notNil;
		wasQueuePlaying = prQueuePlaying;
		prQueueGeneration = prQueueGeneration + 1;
		prQueuePlaying = false;
		this.prReleaseSoundingNotes;
		if (prEventStreamPlayer.isMemberOf(EventStreamPlayer), {
			prEventStreamPlayer.stop;
			prEventStreamPlayer = nil;
		});
		this.releasePlaybackClock(prPatternHolder);
		prPlayingId = nil;
		prPlayingQueueIndex = nil;
		if (wasPlaying, {
			this.changed(\playing, nil);
		});
		if (wasQueuePlaying, {
			this.changed(\queuePlaying, nil);
		});
	}

	subTempo {
		^prSubTempo;
	}

	*subTempoMax {
		^1;
	}

	*subTempoMin {
		^0.5;
	}

	subTempo_ {
		|newSubTempo|
		Validator.validateMethodParameterType(newSubTempo, SimpleNumber, "newSubTempo", "Sequencer", "subTempo_");
		if (newSubTempo <= 0, {
			Error(format("The newSubTempo parameter provided to Sequencer.subTempo_ must be greater than 0. The value % was provided.", newSubTempo)).throw;
		});
		prSubTempo = newSubTempo.clip(this.class.subTempoMin, this.class.subTempoMax);
		this.prApplyClockTempo;
		this.changed(\subTempo, prSubTempo);
	}

	synthesizerClassFor {
		|id|
		var config, sequence;
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "synthesizerClassFor");
		sequence = prSequences[id];
		if (sequence.isNil or: { sequence.synthId.isNil }, { ^nil });
		config = Config.hardwareSynthesizers[sequence.synthId];
		if (config.isNil, { ^nil });
		^config.synthesizerClass;
	}

	sequenceTypeFor {
		|id|
		var sequence;
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "sequenceTypeFor");
		sequence = prSequences[id];
		if (sequence.isNil, { ^nil });
		^sequence.type;
	}

	synthIdFor {
		|id|
		var sequence;
		Validator.validateMethodParameterType(id, Symbol, "id", "Sequencer", "synthIdFor");
		sequence = prSequences[id];
		if (sequence.isNil, { ^nil });
		^sequence.synthId;
	}

	tempo {
		^prTempo;
	}

	*tempoMax {
		^4;
	}

	*tempoMin {
		^1;
	}

	tempo_ {
		|newTempo|
		Validator.validateMethodParameterType(newTempo, SimpleNumber, "newTempo", "Sequencer", "tempo_");
		if (newTempo <= 0, {
			Error(format("The newTempo parameter provided to Sequencer.tempo_ must be greater than 0. The value % was provided.", newTempo)).throw;
		});
		prTempo = newTempo.clip(this.class.tempoMin, this.class.tempoMax);
		this.prApplyClockTempo;
		this.changed(\tempo, prTempo);
	}
}
