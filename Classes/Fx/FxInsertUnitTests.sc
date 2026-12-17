FxInsertUnitTests : BNUnitTest {
	test_new_defaultsEnabledToTrue {
		var insert;
		insert = FxInsert(FxBankGain, (gain: 1.5));
		this.assertEquals(insert.effectClass, FxBankGain, "the effect class is stored");
		this.assertEquals(insert.enabled, true, "enabled defaults to true");
		this.assertEquals(insert.values[\gain], 1.5, "the synth value is stored");
	}

	test_new_storesEnabledFalse {
		var insert;
		insert = FxInsert(FxBankGain, (gain: 1), false);
		this.assertEquals(insert.enabled, false, "an explicit false is stored");
	}

	test_new_dropsTempoAndUnknownKeys {
		var insert;
		insert = FxInsert(FxBankGain, (gain: 1.5, tempo: 2, wet: 0));
		this.assertEquals(insert.values[\gain], 1.5, "a known parameter is kept");
		this.assertEquals(insert.values[\tempo], nil, "tempo is not stored");
		this.assertEquals(insert.values[\wet], nil, "an unknown parameter is not stored");
	}

	test_new_keepsACopyOfTheEvent {
		var event, insert, returned;
		event = (gain: 1.5);
		insert = FxInsert(FxBankGain, event);
		event.put(\gain, 9);
		this.assertEquals(insert.values[\gain], 1.5, "changing the caller's event does not change the insert");
		returned = insert.values;
		returned.put(\gain, 3);
		this.assertEquals(insert.values[\gain], 1.5, "changing the returned event does not change the insert");
	}

	test_new_rejectsAClassThatIsNotInTheMenu {
		this.assertException({
			FxInsert(Object, ());
		}, Error);
		this.assertException({
			FxInsert(FxBankEffect, ());
		}, Error);
	}

	test_new_rejectsANonNumber {
		this.assertException({
			FxInsert(FxBankGain, (gain: "loud"));
		}, Error);
	}

	test_new_allowsAnOmittedEvent {
		var insert;
		insert = FxInsert(FxBankGain);
		this.assertEquals(insert.values.size, 0, "a missing event stores no parameters");
		this.assertEquals(insert.enabled, true, "enabled still defaults to true");
	}
}
