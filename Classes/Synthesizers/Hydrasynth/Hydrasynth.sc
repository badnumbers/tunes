Hydrasynth : Synthesizer {
	classvar <expressionCcNo = 11;
	classvar <>midiChannel = 6;
	classvar <modCcNo = 1;
	classvar <sustainPedal = 64;

	init {
		|id|
		Validator.validateMethodParameterType(id, Symbol, "id", "Hydrasynth", "init");
		super.init(id,nil,nil,nil);
	}

	programChange {
		|bankNumber, programNumber|
		Validator.validateMethodParameterType(bankNumber, Integer, "bankNumber", "Hydrasynth", "programChange");
		Validator.validateMethodParameterType(programNumber, Integer, "programNumber", "Hydrasynth", "programChange");
		midiout.control(midiChannel,32,bankNumber-1);
		midiout.program(midiChannel, programNumber-1);
	}
}