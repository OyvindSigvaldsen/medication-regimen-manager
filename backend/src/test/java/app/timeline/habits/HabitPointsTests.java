package app.timeline.habits;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import app.timeline.habits.HabitEntry.Answer;
import app.timeline.habits.HabitEntry.Stored;

import org.junit.jupiter.api.Test;

class HabitPointsTests {

	@Test
	void theFirstAnswerIsAStartingPoint() {
		assertThat(points(entry(1, answer(1, true), answer(2, false)))).containsOnly(Map.entry(day(1), 0));
	}

	@Test
	void eachChangeIsOnePoint() {
		assertThat(points(entry(1, answer(1, true), answer(2, true), answer(3, false), answer(4, true)),
				entry(2, answer(1, false), answer(2, false), answer(3, true), answer(4, true))))
			.containsEntry(day(2), -1);
	}

	@Test
	void comparesWithTheLastTimeTheHabitWasAnswered() {
		assertThat(points(entry(1, answer(1, false)), entry(2, answer(2, true)), entry(5, answer(1, true))))
			.containsOnly(Map.entry(day(1), 0), Map.entry(day(2), 0), Map.entry(day(5), 1));
	}

	private static Map<LocalDate, Integer> points(Stored... entries) {
		return HabitPoints.byDate(List.of(entries));
	}

	private static Stored entry(int day, Answer... answers) {
		return new Stored(day, day(day), null, List.of(answers));
	}

	private static Answer answer(long habit, boolean done) {
		return new Answer(habit, "Habit " + habit, done, null);
	}

	private static LocalDate day(int day) {
		return LocalDate.of(2026, 3, day);
	}

}
