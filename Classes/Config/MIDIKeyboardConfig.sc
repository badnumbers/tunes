MIDIKeyboardConfig {
	var prName;
	var prPortName;

	init {
		|name, portName|
		prName = name;
		prPortName = portName;
	}

	name {
		^prName;
	}

	*new {
		|name, portName|
		Validator.validateMethodParameterType(name, String, "name", "MIDIKeyboardConfig", "new");
		Validator.validateMethodParameterType(portName, String, "portName", "MIDIKeyboardConfig", "new");

		^super.new.init(name, portName);
	}

	portName {
		^prPortName;
	}
}
