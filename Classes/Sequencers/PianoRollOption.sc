PianoRollOption {
	var prChoices;
	var prNotes;

	addChoice {
		|choice|
		if (choice.parentOption === this, { ^this });
		if (choice.parentOption.notNil, {
			choice.parentOption.removeChoice(choice);
		});
		prChoices = prChoices.add(choice);
		choice.prSetParent(this);
	}

	addNote {
		|note|
		if (prNotes.any({ |item| item === note }), { ^this });
		prNotes = prNotes.add(note);
	}

	choices {
		^prChoices.copy;
	}

	choices_ {
		|choices|
		Validator.validateMethodParameterType(choices, Array, "choices", "PianoRollOption", "choices_");
		prChoices = choices;
	}

	init {
		prChoices = [];
		prNotes = [];
	}

	*new {
		^super.new.init;
	}

	notes {
		^prNotes.copy;
	}

	notes_ {
		|notes|
		Validator.validateMethodParameterType(notes, Array, "notes", "PianoRollOption", "notes_");
		prNotes = notes;
	}

	removeChoice {
		|choice|
		prChoices = prChoices.reject({ |item| item === choice });
		if (choice.parentOption === this, {
			choice.prSetParent(nil);
		});
	}

	removeNote {
		|note|
		prNotes = prNotes.reject({ |item| item === note });
	}
}
