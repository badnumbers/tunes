VisualiseUnitTests : BNUnitTest {
	test_hidden_ignoresNoteOnAndClearsOnHide {
		var view;
		view = Visualise(true);
		this.assertEquals(view.prHold(60), 0, "a new page is dark");
		view.noteOn(60);
		this.assertEquals(view.prHold(60), 0, "a hidden page ignores note-on");
		view.showing_(true);
		view.noteOn(60);
		view.noteOn(64);
		this.assertEquals(view.prHold(60), 1, "a note-on while showing lights that key");
		view.noteOn(60);
		this.assertEquals(view.prHold(60), 2, "overlapping note-ons accumulate");
		view.noteOff(60);
		this.assertEquals(view.prHold(60), 1, "one note-off leaves the key lit");
		view.noteOn(200);
		this.assertEquals(view.prHold(60), 1, "a note outside the range is ignored");
		view.showing_(false);
		this.assertEquals(view.prHold(60), 0, "hiding clears lit keys");
		this.assertEquals(view.prHold(64), 0, "hiding clears every lit key");
		view.noteOn(60);
		this.assertEquals(view.prHold(60), 0, "a note-on after hiding stays dark");
		0.05.wait;
		view.freeMidi;
		view.view.remove;
	}
}
