SequencerKeyRouter {
	var prActiveContext = \record;
	var prBindings;
	var prHandlers;

	activeContext {
		^prActiveContext;
	}

	activeContext_ {
		|context|
		Validator.validateMethodParameterType(context, Symbol, "context", "SequencerKeyRouter", "activeContext_");
		prActiveContext = context;
	}

	*defaultBindings {
		^(
			\assignPart1: (
				contexts: [\record],
				char: $1,
				consume: true
			),
			\assignPart2: (
				contexts: [\record],
				char: $2,
				consume: true
			),
			\assignPart3: (
				contexts: [\record],
				char: $3,
				consume: true
			),
			\assignPart4: (
				contexts: [\record],
				char: $4,
				consume: true
			),
			\assignPart5: (
				contexts: [\record],
				char: $5,
				consume: true
			),
			\assignPart6: (
				contexts: [\record],
				char: $6,
				consume: true
			),
			\assignPart7: (
				contexts: [\record],
				char: $7,
				consume: true
			),
			\assignPart8: (
				contexts: [\record],
				char: $8,
				consume: true
			),
			\assignPart9: (
				contexts: [\record],
				char: $9,
				consume: true
			),
			\delete: (
				contexts: [\record, \step],
				qtKeys: [ViewQtKey.delete],
				consume: true
			),
			\focusCommandPrompt: (
				contexts: [\record],
				qtKeys: [ViewQtKey.escape],
				consume: true
			),
			\redo: (
				contexts: [\record, \drums],
				qtKeys: [ViewQtKey.z],
				modifiers: [\ctrl, \shift],
				consume: true
			),
			\redoY: (
				contexts: [\record, \drums],
				qtKeys: [ViewQtKey.y],
				modifiers: [\ctrl],
				withoutModifiers: [\shift],
				consume: true
			),
			\undo: (
				contexts: [\record, \drums],
				qtKeys: [ViewQtKey.z],
				modifiers: [\ctrl],
				withoutModifiers: [\shift],
				consume: true
			),
			\stepBack: (
				contexts: [\step],
				keycodes: [ViewKeycode.leftArrow],
				consume: true
			),
			\stepForward: (
				contexts: [\step],
				keycodes: [ViewKeycode.rightArrow],
				consume: true
			),
			\insertJump: (
				contexts: [\step],
				qtKeys: [ViewQtKey.insert],
				consume: true
			),
			\jumpPoint1: (
				contexts: [\step],
				char: $1,
				consume: true
			),
			\jumpPoint2: (
				contexts: [\step],
				char: $2,
				consume: true
			),
			\jumpPoint3: (
				contexts: [\step],
				char: $3,
				consume: true
			),
			\jumpPoint4: (
				contexts: [\step],
				char: $4,
				consume: true
			),
			\jumpPoint5: (
				contexts: [\step],
				char: $5,
				consume: true
			),
			\jumpPoint6: (
				contexts: [\step],
				char: $6,
				consume: true
			),
			\jumpPoint7: (
				contexts: [\step],
				char: $7,
				consume: true
			),
			\jumpPoint8: (
				contexts: [\step],
				char: $8,
				consume: true
			),
			\jumpPoint9: (
				contexts: [\step],
				char: $9,
				consume: true
			),
			\jumpPoint10: (
				contexts: [\step],
				char: $0,
				consume: true
			),
			\togglePlayback: (
				contexts: [\step],
				char: $ ,
				qtKeys: [ViewQtKey.space],
				consume: true
			)
		);
	}

	handleKeyDown {
		|char, modifiers, unicode, keycode, key|
		var action;

		action = this.prMatchingAction(char, modifiers, keycode, key);
		if (action.notNil, {
			this.prInvokeHandler(action);
			^(isHandled: true, consume: (prBindings[action][\consume] == true));
		});

		^(this.prUnmatchedKeyDown(char, modifiers, keycode));
	}

	handleKeyUp {
		|char, modifiers, unicode, keycode, key|
		^(isHandled: false, consume: nil);
	}

	init {
		prBindings = this.class.defaultBindings;
		prHandlers = IdentityDictionary.new;
	}

	keyDownReturnValue {
		|char, modifiers, unicode, keycode, key|
		var result;
		result = this.handleKeyDown(char, modifiers, unicode, keycode, key);
		^(this.prReturnValueFromResult(result));
	}

	keyUpReturnValue {
		|char, modifiers, unicode, keycode, key|
		var result;
		result = this.handleKeyUp(char, modifiers, unicode, keycode, key);
		^(this.prReturnValueFromResult(result));
	}

	*new {
		^super.new.init;
	}

	on {
		|context, action, handler|
		Validator.validateMethodParameterType(context, Symbol, "context", "SequencerKeyRouter", "on");
		Validator.validateMethodParameterType(action, Symbol, "action", "SequencerKeyRouter", "on");
		Validator.validateMethodParameterType(handler, Function, "handler", "SequencerKeyRouter", "on");
		if (prHandlers[context].isNil, {
			prHandlers[context] = IdentityDictionary.new;
		});
		prHandlers[context][action] = handler;
	}

	prBindingMatches {
		|action, char, modifiers, keycode, key|
		var binding, contexts;

		binding = prBindings[action];
		if (binding.isNil, { ^false });

		contexts = binding[\contexts];
		if (contexts.notNil && { contexts.includes(prActiveContext).not }, { ^false });
		if (this.prModifiersMatch(modifiers, binding[\modifiers]).not, { ^false });
		if (this.prForbiddenModifiersAbsent(modifiers, binding[\withoutModifiers]).not, { ^false });

		if (binding[\char].notNil && (char == binding[\char]), { ^true });
		if (binding[\charAscii].notNil && char.notNil && { binding[\charAscii].includes(char.ascii) }, { ^true });
		if (binding[\qtKeys].notNil && { binding[\qtKeys].includes(key) }, { ^true });
		if (binding[\keycodes].notNil && { binding[\keycodes].includes(keycode) }, { ^true });

		^false;
	}

	prForbiddenModifiersAbsent {
		|modifiers, names|
		if (names.isNil or: { names.size == 0 }, { ^true });
		if (modifiers.isNil, { ^true });
		^names.every({
			|name|
			switch (name,
				\ctrl, { modifiers.isCtrl.not },
				\shift, { modifiers.isShift.not },
				\alt, { modifiers.isAlt.not },
				{ true }
			);
		});
	}

	prInvokeHandler {
		|action, handlerArg|
		var handler, contextHandlers;

		contextHandlers = prHandlers[prActiveContext];
		if (contextHandlers.notNil, {
			handler = contextHandlers[action];
			if (handler.notNil, {
				if (handlerArg.notNil, { handler.value(handlerArg); }, { handler.value; });
			});
		});
	}

	prMatchingAction {
		|char, modifiers, keycode, key|
		var match;

		prBindings.keysValuesDo({
			|action, binding|
			if (match.isNil && { this.prBindingMatches(action, char, modifiers, keycode, key) }, {
				match = action;
			});
		});

		^match;
	}

	prModifiersMatch {
		|modifiers, requiredModifiers|
		if (requiredModifiers.isNil, { ^true });
		if (requiredModifiers.size == 0, { ^true });
		^requiredModifiers.every({
			|modifier|
			switch (modifier,
				\ctrl, { modifiers.isCtrl },
				\shift, { modifiers.isShift },
				\alt, { modifiers.isAlt },
				{ false }
			);
		});
	}

	prReturnValueFromResult {
		|result|
		if (result.isNil, { ^nil });
		if (result.consume == true, { ^true });
		if (result.consume == false, { ^false });
		^nil;
	}

	prUnmatchedKeyDown {
		|char, modifiers, keycode|
		if ([ViewKeycode.leftArrow, ViewKeycode.rightArrow].includes(keycode) && modifiers.isCtrl.not, {
			^(isHandled: false, consume: false);
		});
		^(isHandled: false, consume: nil);
	}
}
