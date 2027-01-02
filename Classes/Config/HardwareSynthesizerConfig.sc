HardwareSynthesizerConfig {
	var prColour;
	var prId;
	var prInputBusChannels;
	var prLogoImage;
	var prMidiChannels;
	var prSynthesizerClass;

	id {
		^prId;
	}

	colour {
		var channel, index, palette;
		if (prColour.notNil, {
			^prColour;
		});
		palette = GuiPalette.default;
		channel = prMidiChannels.minItem + 1;
		index = channel % 5;
		if (index == 1, { ^palette.colour1 });
		if (index == 2, { ^palette.colour2 });
		if (index == 3, { ^palette.colour3 });
		if (index == 4, { ^palette.colour4 });
		^palette.colour5;
	}

	*colourFromHex {
		|text|
		var alpha, hex, rgb;
		if (text.isKindOf(String).not, {
			^nil;
		});
		hex = text;
		if (hex.size > 0 and: { hex[0] == $# }, {
			hex = hex[1..];
		});
		if ((hex.size != 6) and: { hex.size != 8 }, {
			^nil;
		});
		if (hex.every({ |char| "0123456789abcdefABCDEF".includes(char) }).not, {
			^nil;
		});
		rgb = Color.fromHexString(hex[0..5]);
		if (hex.size == 6, {
			^rgb;
		});
		alpha = ((hex[6].digit * 16) + hex[7].digit) / 255;
		^(Color.new(rgb.red, rgb.green, rgb.blue, alpha));
	}

	init {
		|id, synthesizerClass, midiChannels, inputBusChannels, colour|
		prId = id;
		prInputBusChannels = inputBusChannels;
		prMidiChannels = midiChannels;
		prSynthesizerClass = synthesizerClass;
		prColour = colour;
	}

	lowerMidiChannel {
		^(prMidiChannels.minItem);
	}

	inputBusChannels {
		^prInputBusChannels;
	}

	logoImage {
		// Originally I used Image.openSVG for this, but the size parameter just seems to be ignored and you get a very large image
		// So instead we'll have to pre-create a png of the expected size and return that.
		var path;

		if (prLogoImage.notNil,{
			^prLogoImage;
		});

		path = format("%logo.png", PathName(prSynthesizerClass.filenameSymbol.asString).pathOnly);
		if (File.exists(path), {
			postln(format("Loading image at %.", path));
			prLogoImage = Image.open(path);
			^prLogoImage;
		}, {
			postln(format("No logo file exists for the % hardware synthesizer at the expected location of %.", prSynthesizerClass, path));
		});

	}

	midiChannels {
		^prMidiChannels;
	}

	*new {
		|id, synthesizerClass, midiChannels, inputBusChannels, colour|
		Validator.validateMethodParameterType(id, Symbol, "id", "HardwareSynthesizerConfig", "new");
		Validator.validateMethodParameterType(inputBusChannels, Array, "inputBusChannels", "HardwareSynthesizerConfig", "new");
		Validator.validateMethodParameterType(midiChannels, Array, "midiChannels", "HardwareSynthesizerConfig", "new");
		Validator.validateMethodParameterType(synthesizerClass, Class, "synthesizerClass", "HardwareSynthesizerConfig", "new");
		Validator.validateMethodParameterType(colour, Color, "colour", "HardwareSynthesizerConfig", "new", allowNil: true);

		^super.new.init(id, synthesizerClass, midiChannels, inputBusChannels, colour);
	}

	synthesizerClass {
		^prSynthesizerClass;
	}
}