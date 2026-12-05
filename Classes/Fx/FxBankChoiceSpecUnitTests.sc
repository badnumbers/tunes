FxBankChoiceSpecUnitTests : BNUnitTest {
	test_map_clipsIndexToChoices {
		var spec;
		spec = FxBankChoiceSpec([1, 2, 4]);
		this.assertEquals(spec.map(0), 1);
		this.assertEquals(spec.map(1), 2);
		this.assertEquals(spec.map(2), 4);
		this.assertEquals(spec.map(-3), 1);
		this.assertEquals(spec.map(9), 4);
		this.assertEquals(spec.map(1.9), 2);
	}

	test_map_keepsCallerArrayFromChangingTheSpec {
		var choices, spec;
		choices = [1, 2, 4];
		spec = FxBankChoiceSpec(choices);
		choices[0] = 9;
		this.assertEquals(spec.map(0), 1);
	}

	test_new_rejectsAnEmptyList {
		this.assertException({
			FxBankChoiceSpec([]);
		}, Error);
	}

	test_new_rejectsANonArray {
		this.assertException({
			FxBankChoiceSpec(1);
		}, Error);
	}

	test_new_rejectsANonNumber {
		this.assertException({
			FxBankChoiceSpec([1, "half"]);
		}, Error);
	}

	test_unmap_returnsTheNearestIndex {
		var spec;
		spec = FxBankChoiceSpec([0, 10, 30]);
		this.assertEquals(spec.unmap(10), 1);
		this.assertEquals(spec.unmap(19), 1);
		this.assertEquals(spec.unmap(21), 2);
		this.assertEquals(spec.unmap(5), 0);
	}
}
