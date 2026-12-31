ArrangerUnitTests : BNUnitTest {
	prConfigs {
		var drumConfig, melodicConfig;
		drumConfig = Config.hardwareSynthesizers.detect({ |item|
			item.synthesizerClass.isDrumMachine;
		});
		melodicConfig = Config.hardwareSynthesizers.detect({ |item|
			item.synthesizerClass.isDrumMachine.not and: { item.midiChannels.size > 0 };
		});
		^[drumConfig, melodicConfig];
	}

	test_menuLabels_followChipType {
		var arranger, configs, sequencer;
		configs = this.prConfigs;
		this.assert(configs[0].notNil, "the configuration includes a drum machine");
		this.assert(configs[1].notNil, "the configuration includes a melodic synth");
		sequencer = Sequencer();
		sequencer.addMidiSequence(\lead, configs[1].id, Pbind(\midinote, Pseq([60], 1), \dur, 1, \legato, 1));
		sequencer.addMidiSequence(\kit, configs[0].id, Pbind(\midinote, Pseq([36], 1), \dur, 1, \legato, 1));
		sequencer.compose(\song, Pseq([sequencer.pat(\lead)], 1));
		arranger = Arranger(sequencer, nil);
		this.assertEquals(arranger.menuLabelsFor(\lead), ["Open in Piano Roll", "Open Step-By-Step"], "a synth leaf offers the piano roll and step-by-step");
		this.assertEquals(arranger.menuLabelsFor(\kit), ["Open in Drum Programmer"], "a drum leaf offers only the drum programmer");
		this.assertEquals(arranger.menuLabelsFor(\song), ["Open Step-By-Step"], "a composition has no type-specific item");
		this.assertEquals(arranger.menuLabelsFor(\missing), [], "a missing id has no menu");
	}
}
