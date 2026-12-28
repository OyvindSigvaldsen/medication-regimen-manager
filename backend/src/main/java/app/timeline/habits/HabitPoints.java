package app.timeline.habits;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import app.timeline.habits.HabitEntry.Answer;
import app.timeline.habits.HabitEntry.Stored;

/**
 * What habits add to the development graph. Unlike the labels, which compare with the entry
 * before, this compares each habit with the last time it was answered. Otherwise skipping a
 * habit for a day could hide a change.
 */
final class HabitPoints {

	private HabitPoints() {
	}

	/** @param entries oldest first */
	static Map<LocalDate, Integer> byDate(List<Stored> entries) {
		Map<Long, Boolean> last = new HashMap<>();
		Map<LocalDate, Integer> points = new HashMap<>();
		for (Stored entry : entries) {
			int moved = 0;
			for (Answer answer : entry.answers()) {
				Boolean before = last.put(answer.habitId(), answer.done());
				if (before != null && before != answer.done()) {
					moved += answer.done() ? 1 : -1;
				}
			}
			points.put(entry.date(), moved);
		}
		return points;
	}

}
