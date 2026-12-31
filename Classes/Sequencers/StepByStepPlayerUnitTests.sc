StepByStepPlayerUnitTests : BNUnitTest {
	prNote {
		|startTime, stopTime, noteNumber, velocity = 100, midiChannel = 0|
		var playableNote;
		playableNote = PlayableNote(startTime, noteNumber, velocity).stopTime_(stopTime);
		^(
			midiChannel: midiChannel,
			noteNumber: noteNumber,
			playableNote: playableNote,
			startTime: startTime,
			stopTime: stopTime,
			velocity: velocity
		);
	}

	prPlayer {
		|notes, duration, midiOut|
		var player;
		player = StepByStepPlayer(midiOut);
		player.duration = duration;
		player.notes = notes;
		^player;
	}

	prAssertEvents {
		|midiOut, expected, message|
		var actual;
		actual = midiOut.sentMidiEvents.collect({
			|event|
			(type: event.type, midiChannel: event.midiChannel, noteNumber: event.noteNumber, velocity: event.velocity)
		});
		this.assertEquals(actual, expected, message);
	}

	test_grid_noteOnLineWaitsForItsSlice {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([this.prNote(0.25, 0.5, 60)], 1, midiOut);
		player.step;
		this.prAssertEvents(midiOut, [], "a note on the next line does not fire in the previous slice");
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100)
		], "the note on the line starts and ends in the slice that contains those times");
	}

	test_grid_noteJustBeforeLinePlaysInPreviousSlice {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([this.prNote(0.24, 0.4, 62)], 1, midiOut);
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 62, velocity: 100)
		], "a note just before the line starts in the previous slice");
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 62, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 62, velocity: 100)
		], "that note ends in the slice that contains its stop");
	}

	test_grid_twoOnsetsInOneSliceFireTogether {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([
			this.prNote(0.26, 0.4, 60),
			this.prNote(0.3, 0.45, 64)
		], 1, midiOut);
		player.step;
		this.prAssertEvents(midiOut, [], "neither onset belongs to the first quarter");
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "both onsets inside the same quarter fire on that step, in time order");
	}

	test_event_restThenChord {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([
			this.prNote(1, 2, 60),
			this.prNote(1, 2, 64)
		], 2, midiOut);
		player.stepMode = \event;
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "one event step crosses the rest and starts the chord");
		this.assertEquals(player.playheadTime, 1, "the playhead parks on the chord onset");
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "a later event step loops and starts the chord again");
		this.assertEquals(player.playheadTime, 1, "the looped event step parks on the chord onset");
	}

	test_event_nextOnsetEndsThePreviousChord {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([
			this.prNote(0, 0.99, 60),
			this.prNote(0, 1, 64),
			this.prNote(1, 2, 62),
			this.prNote(1, 2, 65)
		], 2, midiOut);
		player.stepMode = \event;
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "the first event step starts the first chord");
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 62, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 65, velocity: 100)
		], "the next onset ends both previous notes and starts the next chord");
	}

	test_hold_noteStaysUntilItsStopStep {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([this.prNote(0, 1, 67)], 1, midiOut);
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 67, velocity: 100)
		], "the first grid step starts the held note");
		player.step;
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 67, velocity: 100)
		], "later steps leave the note sounding");
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 67, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 67, velocity: 100)
		], "the note ends on the step that reaches its stop");
	}

	test_seek_hearsHarmonyMidChord {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([
			this.prNote(0, 2, 60),
			this.prNote(0.5, 1.5, 64),
			this.prNote(2, 3, 67)
		], 3, midiOut);
		player.seek(1);
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "seek starts every note that should be sounding at the destination");
		player.seek(1.75);
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "seek ends a note that has already stopped and keeps a note that still sounds");
		player.seek(2);
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 67, velocity: 100)
		], "seek to a later onset starts that note");
	}

	test_seek_thenGridStepDoesNotRetrigger {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([this.prNote(1, 2, 60)], 2, midiOut);
		player.seek(1);
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100)
		], "a grid step after seek does not start the same note again");
	}

	test_multiChannel_notesKeepTheirChannels {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([
			this.prNote(0, 1, 36, 100, 1),
			this.prNote(0, 1, 60, 90, 2)
		], 1, midiOut);
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 1, noteNumber: 36, velocity: 100),
			(type: \noteOn, midiChannel: 2, noteNumber: 60, velocity: 90)
		], "each note is sent on its own MIDI channel");
	}

	test_isPlaying_followsStartAndStop {
		var player;
		player = this.prPlayer([this.prNote(0, 1, 60)], 1, MockMIDIOut());
		this.assertEquals(player.isPlaying, false, "a new player is not playing");
		player.step;
		this.assertEquals(player.isPlaying, true, "a step starts the player");
		player.stop;
		this.assertEquals(player.isPlaying, false, "stop ends playback");
		player.seek(0.5);
		this.assertEquals(player.isPlaying, true, "seek starts the player");
	}

	test_stop_sendsNoteOffsAndKeepsPlayhead {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([this.prNote(0, 2, 60)], 2, midiOut);
		player.step;
		player.stop;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100)
		], "stop ends every sounding note");
		this.assertEquals(player.playheadTime, 0.25, "stop leaves the playhead where it is");
		player.step;
		this.assertEquals(player.playheadTime, 0.5, "a later step continues from the parked playhead");
		this.assertEquals(midiOut.sentMidiEvents.size, 2, "a later step does not restart a note whose onset was earlier");
		player.seek(0.25);
		this.assertEquals(midiOut.sentMidiEvents.last.type, \noteOn, "seek after stop sounds the harmony at the playhead");
	}

	test_event_stopThenStepContinuesFromPlayhead {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([
			this.prNote(0, 1, 60),
			this.prNote(1, 2, 64),
			this.prNote(2, 3, 67)
		], 3, midiOut);
		player.stepMode = \event;
		player.step;
		player.step;
		this.assertEquals(player.playheadTime, 1, "the second event step parks on the middle onset");
		player.stop;
		this.assertEquals(player.playheadTime, 1, "stop leaves the event playhead where it is");
		player.step;
		this.assertEquals(player.playheadTime, 2, "a later event step continues from the parked playhead");
	}

	test_step_atEndLoops {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([this.prNote(0, 0.25, 60)], 0.25, midiOut);
		player.step;
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100)
		], "a grid step at the end starts the pattern again");
		this.assertEquals(player.playheadTime, 0.25, "the looped grid step parks at the end of the first slice");
	}

	test_event_atEndLoopsToFirstOnset {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([
			this.prNote(0, 1, 60),
			this.prNote(1, 2, 64)
		], 2, midiOut);
		player.stepMode = \event;
		player.step;
		player.step;
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 64, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100)
		], "an event step after the last onset starts the first onset again");
		this.assertEquals(player.playheadTime, 0, "the looped event step parks on the first onset");
	}

	prPlaced {
		|startTime, stopTime, noteNumber, partNumber = 1, sequenceId = \part, midiChannel = 0|
		var note;
		note = this.prNote(startTime, stopTime, noteNumber, 100, midiChannel);
		note[\partNumber] = partNumber;
		note[\sequenceId] = sequenceId;
		note.playableNote.partNumber_(partNumber);
		^note;
	}

	test_load_defaultSnapStartsNearbyChordTogether {
		var midiOut, placed, player;
		midiOut = MockMIDIOut();
		placed = CompositionNotes(2, [
			this.prPlaced(0.02, 1, 60),
			this.prPlaced(0.04, 1, 64)
		]);
		player = StepByStepPlayer(midiOut);
		player.load(placed);
		player.stepMode = \event;
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "the default snap gathers nearby chord onsets onto one event step");
		this.assertEquals(player.notes[0].playableNote.startTime, 0, "the first chord tone snaps to beat 0");
		this.assertEquals(player.notes[1].playableNote.startTime, 0, "the second chord tone snaps to beat 0");
	}

	test_load_snapNilKeepsOriginalOnsets {
		var placed, player;
		placed = CompositionNotes(2, [
			this.prPlaced(0.02, 1, 60),
			this.prPlaced(0.04, 1, 64)
		]);
		player = StepByStepPlayer(MockMIDIOut());
		player.load(placed, snap: nil, clipLegato: false);
		this.assertEquals(player.notes[0].playableNote.startTime, 0.02, "nil snap leaves the first onset");
		this.assertEquals(player.notes[1].playableNote.startTime, 0.04, "nil snap leaves the second onset");
	}

	test_load_defaultClipLegatoEndsOverlapInTheSamePart {
		var midiOut, placed, player;
		midiOut = MockMIDIOut();
		placed = CompositionNotes(2, [
			this.prPlaced(0, 1.05, 60),
			this.prPlaced(1, 2, 64)
		]);
		player = StepByStepPlayer(midiOut);
		player.load(placed, snap: nil);
		this.assertFloatEquals(player.notes[0].playableNote.stopTime, 0.99, "the earlier note is clipped to legato 0.99");
		player.stepMode = \event;
		player.step;
		player.step;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOff, midiChannel: 0, noteNumber: 60, velocity: 100),
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "the clipped note ends when the next onset arrives");
	}

	test_load_clipLegatoFalseKeepsOverlap {
		var placed, player;
		placed = CompositionNotes(2, [
			this.prPlaced(0, 1.05, 60),
			this.prPlaced(1, 2, 64)
		]);
		player = StepByStepPlayer(MockMIDIOut());
		player.load(placed, snap: nil, clipLegato: false);
		this.assertEquals(player.notes[0].playableNote.stopTime, 1.05, "turning clip off keeps the written overlap");
	}

	test_load_clipLegatoLeavesOtherPartsAlone {
		var placed, player;
		placed = CompositionNotes(2, [
			this.prPlaced(0, 1.05, 60, 1, \high),
			this.prPlaced(1, 2, 64, 1, \low)
		]);
		player = StepByStepPlayer(MockMIDIOut());
		player.load(placed, snap: nil);
		this.assertEquals(player.notes[0].playableNote.stopTime, 1.05, "a later onset in another part does not clip this note");
	}

	test_stepBack_seeksPreviousGridHarmony {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([this.prNote(0, 1, 60)], 1, midiOut);
		player.step;
		this.assertEquals(player.playheadTime, 0.25, "the first grid step parks at the end of the opening slice");
		player.stepBack;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 60, velocity: 100)
		], "stepping back to beat 0 sounds the harmony there");
		this.assertEquals(player.playheadTime, 0, "step back parks on the previous grid line");
	}

	test_stepBack_fromZeroWrapsToLastGridLine {
		var midiOut, player;
		midiOut = MockMIDIOut();
		player = this.prPlayer([
			this.prNote(0, 0.25, 60),
			this.prNote(0.75, 1, 64)
		], 1, midiOut);
		player.stepBack;
		this.prAssertEvents(midiOut, [
			(type: \noteOn, midiChannel: 0, noteNumber: 64, velocity: 100)
		], "from beat 0, step back wraps to the last grid line and sounds that harmony");
		this.assertEquals(player.playheadTime, 0.75, "the wrapped playhead parks on the last grid line");
	}

	test_load_keepsOriginalOnsetsForResnap {
		var placed, player;
		placed = CompositionNotes(2, [
			this.prPlaced(0.02, 1, 60)
		]);
		placed.notes[0][\originalStartTime] = 0.02;
		placed.notes[0][\originalStopTime] = 1;
		player = StepByStepPlayer(MockMIDIOut());
		player.load(placed, snap: 4);
		this.assertEquals(player.notes[0][\originalStartTime], 0.02, "load keeps the original onset");
		player.load(placed, snap: 2);
		this.assertEquals(player.notes[0].playableNote.startTime, 0, "a later load resnaps from the original onset");
		this.assertEquals(player.notes[0][\originalStartTime], 0.02, "resnap still stores the original onset");
	}
}
