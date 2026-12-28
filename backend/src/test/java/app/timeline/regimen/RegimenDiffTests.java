package app.timeline.regimen;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import app.timeline.regimen.RegimenChange.Type;
import app.timeline.regimen.RegimenDiff.Count;

import org.junit.jupiter.api.Test;

class RegimenDiffTests {

	private static final Count NONE = new Count(0, 0);

	@Test
	void sameRegimenHasNoChanges() {
		var diff = RegimenDiff.between(List.of(intake("A", "08:00", "50")), List.of(intake("A", "08:00", "50.0")));
		assertThat(diff.changes()).isEmpty();
		assertCounts(diff, NONE, NONE, NONE);
	}

	@Test
	void startingAndStoppingCountOnlyUnderMeds() {
		var diff = RegimenDiff.between(List.of(intake("A", "08:00", "50")),
				List.of(intake("B", "08:00", "10"), intake("B", "20:00", "10")));
		assertThat(types(diff)).containsExactly(Type.STOPPED, Type.STARTED);
		assertThat(diff.changes().get(1).after()).hasSize(2);
		assertCounts(diff, new Count(1, 1), NONE, NONE);
	}

	@Test
	void differentDoseAtTheSameTimeIsADoseChange() {
		var raised = RegimenDiff.between(List.of(intake("A", "08:00", "50")), List.of(intake("A", "08:00", "100")));
		assertThat(types(raised)).containsExactly(Type.DOSE_CHANGED);
		assertCounts(raised, NONE, new Count(1, 0), NONE);

		var lowered = RegimenDiff.between(List.of(intake("A", "08:00", "50")), List.of(intake("A", "08:00", "25")));
		assertCounts(lowered, NONE, new Count(0, 1), NONE);
	}

	@Test
	void movedIntakeIsOneTimeAddedAndOneRemoved() {
		var diff = RegimenDiff.between(List.of(intake("A", "08:00", "50")), List.of(intake("A", "21:00", "50")));
		assertThat(types(diff)).containsExactly(Type.TIME_CHANGED);
		assertThat(diff.changes().getFirst().clockBefore()).isEqualTo("08:00");
		assertThat(diff.changes().getFirst().clockAfter()).isEqualTo("21:00");
		assertCounts(diff, NONE, NONE, new Count(1, 1));
	}

	@Test
	void movedIntakeWithAnotherDoseIsOneChangeThatCountsUnderBoth() {
		var diff = RegimenDiff.between(List.of(intake("A", "08:00", "50")), List.of(intake("A", "21:00", "25")));
		assertThat(types(diff)).containsExactly(Type.TIME_CHANGED);
		assertCounts(diff, NONE, new Count(0, 1), new Count(1, 1));
	}

	@Test
	void unpairedIntakesAreAddedOrRemoved() {
		var one = List.of(intake("A", "08:00", "50"));
		var two = List.of(intake("A", "08:00", "50"), intake("A", "20:00", "50"));

		var added = RegimenDiff.between(one, two);
		assertThat(types(added)).containsExactly(Type.INTAKE_ADDED);
		assertCounts(added, NONE, NONE, new Count(1, 0));

		var removed = RegimenDiff.between(two, one);
		assertThat(types(removed)).containsExactly(Type.INTAKE_REMOVED);
		assertCounts(removed, NONE, NONE, new Count(0, 1));
	}

	@Test
	void sameTimeIsMatchedBeforeTheRestIsPairedInTimeOrder() {
		var diff = RegimenDiff.between(
				List.of(intake("A", "08:00", "50"), intake("A", "14:00", "50"), intake("A", "20:00", "50")),
				List.of(intake("A", "22:00", "50"), intake("A", "14:00", "75"), intake("A", "09:00", "50")));
		assertThat(types(diff)).containsExactly(Type.DOSE_CHANGED, Type.TIME_CHANGED, Type.TIME_CHANGED);
		assertThat(diff.changes().get(1).clockBefore()).isEqualTo("08:00");
		assertThat(diff.changes().get(1).clockAfter()).isEqualTo("09:00");
		assertThat(diff.changes().get(2).clockBefore()).isEqualTo("20:00");
		assertThat(diff.changes().get(2).clockAfter()).isEqualTo("22:00");
	}

	private static List<Type> types(RegimenDiff diff) {
		return diff.changes().stream().map(RegimenChange::type).toList();
	}

	private static void assertCounts(RegimenDiff diff, Count meds, Count dose, Count timing) {
		assertThat(diff.counts()).isEqualTo(new RegimenDiff.Counts(meds, dose, timing));
	}

	private static Intake intake(String med, String clock, String dose) {
		return new Intake(new Med(null, med, "mg"), LocalTime.parse(clock), new BigDecimal(dose));
	}

}
