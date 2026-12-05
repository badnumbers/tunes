ChoiceCommand : Command {
	var prOnChange;
	var prTree;

	afterImage {
		|args, before|
		if (before.isNil, { ^nil });
		^prTree.capture;
	}

	beforeImage {
		|args|
		var span;
		span = this.prSpan(args);
		if (span.isNil, { ^nil });
		if (prTree.acceptsSpan(span[0], span[1]).not, { ^nil });
		^prTree.capture;
	}

	execute {
		|args|
		var span;
		span = this.prSpan(args);
		if (span.isNil, { ^this });
		if (prTree.applySpan(span[0], span[1]), {
			if (prOnChange.notNil, { prOnChange.value });
		});
	}

	isValid {
		|argsDict|
		var end, start;
		if (argsDict.isNil, { ^false });
		start = argsDict[\start];
		end = argsDict[\end];
		if (start.isNil or: { end.isNil }, { ^false });
		if (start.isKindOf(Number).not or: { end.isKindOf(Number).not }, { ^false });
		^(prTree.snap(end) > prTree.snap(start));
	}

	*new {
		|tree, onChange|
		var instance;
		Validator.validateMethodParameterType(tree, PianoRollChoiceTree, "tree", "ChoiceCommand", "new");
		Validator.validateMethodParameterType(onChange, Function, "onChange", "ChoiceCommand", "new", allowNil: true);
		instance = super.new("choice", [
			Parameter("start", Number),
			Parameter("end", Number)
		]);
		instance.prInit(tree, onChange);
		^instance;
	}

	prInit {
		|tree, onChange|
		prTree = tree;
		prOnChange = onChange;
	}

	prSpan {
		|args|
		var end, start;
		if (args.isNil, { ^nil });
		start = args[\start];
		end = args[\end];
		if (start.isNil or: { end.isNil }, { ^nil });
		if (start.isKindOf(Number).not or: { end.isKindOf(Number).not }, { ^nil });
		^[prTree.snap(start), prTree.snap(end)];
	}

	restore {
		|image|
		if (image.isNil, { ^this });
		prTree.restore(image);
		if (prOnChange.notNil, { prOnChange.value });
	}
}
