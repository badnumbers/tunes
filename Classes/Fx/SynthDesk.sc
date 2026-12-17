SynthDesk : SCViewHolder {
	var prBuildDesk;
	var prFxBankSynths;
	var prMaster;
	var prSetupHardwareSynth;

	init {
		Setup.server;
		prFxBankSynths = Array.new;

		prBuildDesk = {
			var carousel, synthsStackContainer, carouselviews;
			var palette = GuiPalette.default;
			synthsStackContainer = StackLayout().mode_(0);

			// We have to create the carousel views first before adding them to the carousel
			// See https://scsynth.org/t/vlayout-minheight-is-ignored-and-views-overlap/12476
			carouselviews = Config.hardwareSynthesizers.values.sort({|a,b|a.midiChannels[0] <= b.midiChannels[0]}).select({
				|synthConfig|
				(synthConfig.inputBusChannels.size == 1) || (synthConfig.inputBusChannels.size == 2)}
			).collect({
				|synthConfig,index|
				prSetupHardwareSynth.value(synthConfig,index,synthsStackContainer);
			});
			carouselviews = carouselviews.add(this.prMakeMasterTile(carouselviews.size, synthsStackContainer));

			this.view = View().background_(palette.colour1).layout_(HLayout(
				View().layout_(synthsStackContainer),
				ScrollView()
				.minWidth_(205)
				.maxWidth_(205)
				.hasHorizontalScroller_(false)
				.background_(palette.colour2)
				.canvas_(View().background_(palette.colour2).layout_(carousel = VLayout(*carouselviews)))
			).margins_(0));

			carousel.add(nil,1);
		};

		prSetupHardwareSynth = {
			|synthConfig,index,synthsStackContainer|
			var fxBankSynth, tile;
			tile = UserView().minHeight_(135).maxHeight_(135)
			.mouseEnterAction_({
				|view|
				view.background_(Color.white);
			}).mouseLeaveAction_({
				|view|
				view.background_(Color.clear);
			}).mouseUpAction_({
				synthsStackContainer.index_(index);
			});

			if (synthConfig.logoImage.isKindOf(Image),{
				tile.drawFunc_({
					synthConfig.logoImage.drawInRect(Rect(5, 5, 170,120), Rect(0, 0, 170,120), 2, 1.0);
				});
			},{
				StaticText(tile, Rect(5,60,170,20)).string_(synthConfig.id).stringColor_(Color.black).align_(\center);
			});

			fxBankSynth = FxBankSynth(synthConfig, synthsStackContainer);
			fxBankSynth.prOnChainChange_({ this.prUpdateMasterMix });
			prFxBankSynths = prFxBankSynths.add(fxBankSynth);

			tile;
		};

		prBuildDesk.value();
		// After boot's new allocator exists, and after soundcard buses are reserved.
		Server.default.doWhenBooted({
			Setup.prReserveSoundcardBuses;
			prFxBankSynths.do({
				|fxBankSynth|
				fxBankSynth.prStartAudio;
			});
			prMaster.prStartAudio;
		});
	}

	*new {
		^super.new.init;
	}

	prMakeMasterTile {
		|index, synthsStackContainer|
		var label, tile;
		prMaster = FxBankSynth.master(synthsStackContainer);
		tile = UserView().background_(Color.black).minHeight_(135).maxHeight_(135);
		label = StaticText().string_("Master").stringColor_(Color.white).align_(\center).minHeight_(20).maxHeight_(20).background_(Color.black).acceptsMouse_(false);
		tile.layout_(VLayout(
			[nil, stretch: 1],
			label,
			[nil, stretch: 1]
		).margins_(0));
		tile.mouseEnterAction_({
			tile.background_(Color.white);
			label.stringColor_(Color.black);
			label.background_(Color.white);
		});
		tile.mouseLeaveAction_({
			tile.background_(Color.black);
			label.stringColor_(Color.white);
			label.background_(Color.black);
		});
		tile.mouseUpAction_({
			synthsStackContainer.index_(index);
		});
		^tile;
	}

	prUpdateMasterMix {
		var ndefIds;
		ndefIds = prFxBankSynths.select({ |fxBankSynth| fxBankSynth.prIsChainOn }).collect({ |fxBankSynth| fxBankSynth.prOutputId });
		prMaster.prSetSources(ndefIds);
	}

	tempo_ {
		|newTempo|
		Validator.validateMethodParameterType(newTempo, SimpleNumber, "newTempo", "SynthDesk", "tempo_");
		if (newTempo <= 0, {
			Error(format("The newTempo parameter provided to SynthDesk.tempo_ must be greater than 0. The value % was provided.", newTempo)).throw;
		});
		prFxBankSynths.do({
			|fxBankSynth|
			fxBankSynth.tempo_(newTempo);
		});
		prMaster.tempo_(newTempo);
	}

	applyFxChain {
		|synthId, inserts, enabled|
		var chain;
		Validator.validateMethodParameterType(synthId, Symbol, "synthId", "SynthDesk", "applyFxChain");
		Validator.validateMethodParameterType(inserts, Array, "inserts", "SynthDesk", "applyFxChain");
		Validator.validateMethodParameterType(enabled, Boolean, "enabled", "SynthDesk", "applyFxChain");
		chain = this.prChainWithId(synthId);
		if (chain.isNil, {
			warn(format("SynthDesk: no FX chain is named %.", synthId));
			^this;
		});
		chain.replaceChain(inserts, enabled);
	}

	chains {
		var list;
		list = prFxBankSynths.copy;
		list = list.add(prMaster);
		^list;
	}

	prChainWithId {
		|synthId|
		var chain;
		chain = prFxBankSynths.detect({
			|fxBankSynth|
			fxBankSynth.id == synthId
		});
		if (chain.notNil, { ^chain });
		if (synthId == \master, { ^prMaster });
		^nil;
	}
}
