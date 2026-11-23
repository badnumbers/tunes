UnoDrum : Synthesizer {
	classvar <drumMappings;

	init {
		|id|
		Validator.validateMethodParameterType(id, Symbol, "id", "UnoDrum", "init");
		super.init(id,nil,nil,nil);
	}

	*initClass {
		drumMappings = Dictionary.newFrom([
			36, "Kick 1",
			35, "Kick 2",
			37, "Rim",
			38, "Snare",
			39, "Clap",
			41, "Tom 1",
			42, "Closed hi-hat",
			43, "Tom 2",
			46, "Open hi-hat",
			49, "Cymbal",
			51, "Ride",
			56, "Cowbell"
		]);
	}

	*isDrumMachine {
		^true;
	}
}
