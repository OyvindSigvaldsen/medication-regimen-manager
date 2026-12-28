package app.timeline.habits;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import app.timeline.habits.HabitEntry.Answer;
import app.timeline.habits.HabitEntry.Stored;

import org.junit.jupiter.api.Test;

class HabitEntryTests {

	@Test
	void theFirstEntryIsNotCompared() {
		HabitEntry entry = HabitEntry.compare(null, entry(1, answer(1, true), answer(2, false)));
		assertCounts(entry, 1, 0, 0);
		assertThat(entry.comparedWith()).isNull();
		assertThat(entry.checks()).extracting(HabitEntry.Check::doneBefore).containsOnlyNulls();
	}

	@Test
	void countsHabitsThatBecameDoneAndNotDone() {
		HabitEntry entry = HabitEntry.compare(
				entry(1, answer(1, false), answer(2, true), answer(3, true), answer(4, false)),
				entry(5, answer(1, true), answer(2, false), answer(3, true), answer(4, false)));
		assertCounts(entry, 2, 1, 1);
		assertThat(entry.comparedWith()).isEqualTo("2026-03-01");
		assertThat(entry.checks()).extracting(HabitEntry.Check::doneBefore).containsExactly(false, true, true, false);
	}

	@Test
	void comparesOnlyHabitsAnsweredInBoth() {
		HabitEntry entry = HabitEntry.compare(entry(1, answer(1, true)), entry(2, answer(2, true), answer(3, false)));
		assertCounts(entry, 1, 0, 0);
	}

	private static void assertCounts(HabitEntry entry, int done, int plus, int minus) {
		assertThat(List.of(entry.done(), entry.plus(), entry.minus())).containsExactly(done, plus, minus);
	}

	private static Stored entry(int day, Answer... answers) {
		return new Stored(day, LocalDate.of(2026, 3, day), null, List.of(answers));
	}

	private static Answer answer(long habit, boolean done) {
		return new Answer(habit, "Habit " + habit, done, null);
	}

}
