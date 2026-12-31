SequencerKeyRouterUnitTests : BNUnitTest {
	test_bindingWithNilModifiers_doesNotError {
		var router, result;
		router = SequencerKeyRouter.new;
		router.activeContext_(\record);
		result = router.handleKeyDown(
			nil,
			ViewKeyModifier.ctrl,
			ViewUnicode.none,
			ViewKeycode.control,
			ViewQtKey.control
		);
		this.assertEquals(result.isHandled, false);
	}

	test_ctrlShiftZ_invokesRedoNotUndo {
		var redo, router, undo;
		redo = false;
		undo = false;
		router = SequencerKeyRouter.new;
		router.activeContext_(\record);
		router.on(\record, \undo, { undo = true });
		router.on(\record, \redo, { redo = true });
		router.handleKeyDown(
			nil,
			ViewKeyModifier.ctrl | ViewKeyModifier.shift,
			ViewUnicode.none,
			ViewKeycode.none,
			ViewQtKey.z
		);
		this.assertEquals(undo, false);
		this.assertEquals(redo, true);
	}

	test_ctrlY_invokesRedo {
		var invoked, result, router;
		invoked = false;
		router = SequencerKeyRouter.new;
		router.activeContext_(\record);
		router.on(\record, \redoY, { invoked = true });
		result = router.handleKeyDown(
			nil,
			ViewKeyModifier.ctrl,
			ViewUnicode.none,
			ViewKeycode.none,
			ViewQtKey.y
		);
		this.assertEquals(invoked, true);
		this.assertEquals(result.isHandled, true);
		this.assertEquals(result.consume, true);
	}

	test_ctrlZ_invokesUndoInRecordAndDrumsButNotArrange {
		var arrangeInvoked, drumsInvoked, recordInvoked, router;
		recordInvoked = false;
		drumsInvoked = false;
		arrangeInvoked = false;
		router = SequencerKeyRouter.new;
		router.activeContext_(\record);
		router.on(\record, \undo, { recordInvoked = true });
		router.on(\drums, \undo, { drumsInvoked = true });
		router.on(\arrange, \undo, { arrangeInvoked = true });
		router.handleKeyDown(nil, ViewKeyModifier.ctrl, ViewUnicode.none, ViewKeycode.none, ViewQtKey.z);
		router.activeContext_(\drums);
		router.handleKeyDown(nil, ViewKeyModifier.ctrl, ViewUnicode.none, ViewKeycode.none, ViewQtKey.z);
		router.activeContext_(\arrange);
		router.handleKeyDown(nil, ViewKeyModifier.ctrl, ViewUnicode.none, ViewKeycode.none, ViewQtKey.z);
		this.assertEquals(recordInvoked, true);
		this.assertEquals(drumsInvoked, true);
		this.assertEquals(arrangeInvoked, false);
	}

	test_deleteKey_invokesDeleteBinding {
		var invoked, result, router;
		invoked = false;
		router = SequencerKeyRouter.new;
		router.activeContext_(\record);
		router.on(\record, \delete, { invoked = true });
		result = router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.delete);
		this.assertEquals(invoked, true);
		this.assertEquals(result.isHandled, true);
		this.assertEquals(result.consume, true);
	}

	test_recordBindings_ignoredInArrangeContext {
		var router, invoked;
		invoked = false;
		router = SequencerKeyRouter.new;
		router.activeContext_(\arrange);
		router.on(\record, \assignPart1, { invoked = true; });
		router.handleKeyDown($1, 0, $1.ascii, $1.ascii, $1.ascii);
		this.assertEquals(invoked, false);
	}

	test_unhandledKey_keyDownReturnValue_doesNotError {
		var router, returnValue;
		router = SequencerKeyRouter.new;
		router.activeContext_(\record);
		returnValue = router.keyDownReturnValue($`, 0, $`.ascii, $`.ascii, $`.ascii);
		this.assertEquals(returnValue.isNil, true);
	}

	test_unhandledKey_returnsEventNotRouter {
		var router, result;
		router = SequencerKeyRouter.new;
		router.activeContext_(\record);
		result = router.handleKeyDown($`, 0, $`.ascii, $`.ascii, $`.ascii);
		this.assertEquals(result.isKindOf(Event), true);
		this.assertEquals(result.isHandled, false);
	}

	test_stepContext_arrowsInvokeAndConsume {
		var back, forward, result, router;
		back = false;
		forward = false;
		router = SequencerKeyRouter.new;
		router.activeContext_(\step);
		router.on(\step, \stepBack, { back = true });
		router.on(\step, \stepForward, { forward = true });
		result = router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.leftArrow, ViewQtKey.left);
		this.assertEquals(back, true, "left arrow steps back in the step context");
		this.assertEquals(result.consume, true, "left arrow is consumed so the scroll view does not move");
		result = router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.rightArrow, ViewQtKey.right);
		this.assertEquals(forward, true, "right arrow steps forward in the step context");
		this.assertEquals(result.consume, true, "right arrow is consumed so the scroll view does not move");
	}

	test_arrangeContext_arrowsStayUnconsumed {
		var result, router;
		router = SequencerKeyRouter.new;
		router.activeContext_(\arrange);
		result = router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.leftArrow, ViewQtKey.left);
		this.assertEquals(result.isHandled, false, "arrange does not treat arrows as steps");
		this.assertEquals(result.consume, false, "unmatched arrows stay available for scrolling");
	}

	test_stepContext_insertDeleteAndDigitsInvokeAndConsume {
		var deleted, inserted, jumped, result, router;
		deleted = false;
		inserted = false;
		jumped = false;
		router = SequencerKeyRouter.new;
		router.activeContext_(\step);
		router.on(\step, \insertJump, { inserted = true });
		router.on(\step, \delete, { deleted = true });
		router.on(\step, \jumpPoint10, { jumped = true });
		result = router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.insert);
		this.assertEquals(inserted, true, "Insert stores a jump point in the step context");
		this.assertEquals(result.consume, true, "Insert is consumed in the step context");
		result = router.handleKeyDown(nil, 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.delete);
		this.assertEquals(deleted, true, "Delete removes a jump point in the step context");
		this.assertEquals(result.consume, true, "Delete is consumed in the step context");
		result = router.handleKeyDown($0, 0, ViewUnicode.none, ViewKeycode.none, 48);
		this.assertEquals(jumped, true, "0 seeks to jump point 10 in the step context");
		this.assertEquals(result.consume, true, "0 is consumed in the step context");
	}

	test_stepContext_spaceInvokesAndConsumes {
		var invoked, result, router;
		invoked = false;
		router = SequencerKeyRouter.new;
		router.activeContext_(\step);
		router.on(\step, \togglePlayback, { invoked = true });
		result = router.handleKeyDown($ , 0, ViewUnicode.none, ViewKeycode.none, ViewQtKey.space);
		this.assertEquals(invoked, true, "Space toggles playback in the step context");
		this.assertEquals(result.consume, true, "Space is consumed in the step context");
	}
}
