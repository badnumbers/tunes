SequenceLengthControl : SCViewHolder {
	classvar <>maxBeats = 256;
	classvar minBeats = 1;

	var prAllowUnlimited;
	var prCommittedLength;
	var prField;
	var prLabel;
	var prOnLengthChange;
	var prPalette;
	var prSuppressCommit = false;
	var prUnlimitedBox;
	var prView;

	commit {
		var parsed, text;
		if (prField.isNil, { ^true });
		if (prSuppressCommit, { ^true });
		text = prField.string.stripWhiteSpace;
		if (prCommittedLength.isNil and: { text.size == 0 }, {
			this.prShowCommittedValue;
			^true;
		});
		parsed = this.class.parseLength(text, prCommittedLength);
		if (parsed.isNil, {
			"Length must be an integer from % to % beats.".format(minBeats, this.prTypedMaximum).warn;
			this.prShowCommittedValue;
			^false;
		});
		if (parsed == prCommittedLength, {
			this.prShowCommittedValue;
			^true;
		});
		prCommittedLength = parsed;
		this.prShowCommittedValue;
		this.prRefreshUnlimited;
		if (prOnLengthChange.notNil, {
			prOnLengthChange.value(parsed);
		});
		^true;
	}

	init {
		|palette, allowUnlimited, initialLength|
		prPalette = palette;
		prAllowUnlimited = allowUnlimited;
		prCommittedLength = initialLength;
		prLabel = StaticText().string_("Length (beats)").stringColor_(prPalette.colour5).align_(\center).font_(Font(size: 16)).minWidth_(130);
		prField = TextField().font_(Font(size: 16)).minWidth_(70).maxWidth_(70).align_(\center);
		prField.action_({
			this.commit;
		});
		prField.focusLostAction_({
			this.commit;
		});
		prView = View().layout_(
			HLayout(
				prLabel,
				prField
			).margins_(0).spacing_(10)
		);
		if (prAllowUnlimited, {
			prUnlimitedBox = CheckBox().string_("Unlimited").font_(Font(size: 16));
			prUnlimitedBox.action_({
				|box|
				this.prUnlimitedAction(box);
			});
			prView.layout.add(prUnlimitedBox);
		});
		this.prShowCommittedValue;
		this.prRefreshUnlimited;
		this.view = prView;
	}

	*isIntegerBeats {
		|duration|
		if (duration.isNumber.not, { ^false });
		^((duration - duration.round).abs < 1e-8);
	}

	length {
		^prCommittedLength;
	}

	length_ {
		|newLength|
		if (newLength.notNil, {
			Validator.validateMethodParameterType(newLength, Integer, "newLength", "SequenceLengthControl", "length_");
			if (newLength < minBeats, {
				Error(format("The newLength parameter provided to SequenceLengthControl.length_ must be at least %. The value % was provided.", minBeats, newLength)).throw;
			});
		});
		prCommittedLength = newLength;
		this.prShowCommittedValue;
		this.prRefreshUnlimited;
	}

	*new {
		|palette, allowUnlimited = false, initialLength|
		Validator.validateMethodParameterType(palette, GuiPalette, "palette", "SequenceLengthControl", "new");
		Validator.validateMethodParameterType(allowUnlimited, Boolean, "allowUnlimited", "SequenceLengthControl", "new");
		if (initialLength.notNil, {
			Validator.validateMethodParameterType(initialLength, Integer, "initialLength", "SequenceLengthControl", "new");
			if (initialLength < minBeats, {
				Error(format("The initialLength parameter provided to SequenceLengthControl.new must be at least %. The value % was provided.", minBeats, initialLength)).throw;
			});
		});
		^super.new.init(palette, allowUnlimited, initialLength);
	}

	onLengthChange_ {
		|action|
		Validator.validateMethodParameterType(action, Function, "action", "SequenceLengthControl", "onLengthChange_", allowNil: true);
		prOnLengthChange = action;
		^this;
	}

	*parseLength {
		|text, currentLength|
		var value;
		Validator.validateMethodParameterType(text, String, "text", "SequenceLengthControl", "parseLength");
		if (currentLength.notNil, {
			Validator.validateMethodParameterType(currentLength, Integer, "currentLength", "SequenceLengthControl", "parseLength");
		});
		if (Validator.stringIsInteger(text).not, { ^nil });
		value = text.asInteger;
		if (value < minBeats, { ^nil });
		if (value > maxBeats, {
			if (currentLength.isNil or: { value > currentLength }, { ^nil });
		});
		^value;
	}

	prRefreshUnlimited {
		if (prUnlimitedBox.isNil, { ^this });
		prSuppressCommit = true;
		prUnlimitedBox.visible_(prCommittedLength.isNil);
		prUnlimitedBox.value_(prCommittedLength.isNil);
		prSuppressCommit = false;
	}

	prShowCommittedValue {
		if (prField.isNil, { ^this });
		prSuppressCommit = true;
		if (prCommittedLength.isNil, {
			prField.string_("");
		}, {
			prField.string_(prCommittedLength.asString);
		});
		prSuppressCommit = false;
	}

	prTypedMaximum {
		if (prCommittedLength.notNil and: { prCommittedLength > maxBeats }, {
			^prCommittedLength;
		});
		^maxBeats;
	}

	prUnlimitedAction {
		|box|
		if (prSuppressCommit, { ^this });
		if (box.value, {
			box.value_(false);
			^this;
		});
		if (this.commit.not or: { prCommittedLength.isNil }, {
			prSuppressCommit = true;
			box.value_(true);
			prSuppressCommit = false;
		});
	}

	unlimited {
		^prCommittedLength.isNil;
	}
}
