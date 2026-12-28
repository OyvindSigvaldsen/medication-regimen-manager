package app.timeline.habits;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import app.timeline.TimelineEntry;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * A habit entry compared with the one before it.
 *
 * @param comparedWith the date of the entry before it, or null for the first
 * @param done the number of habits done, out of all the checks
 * @param plus habits done now but not in the entry before
 * @param minus habits not done now that were done in the entry before
 */
public record HabitEntry(String type, long id, @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime occurredAt,
		String note, LocalDate comparedWith, List<Check> checks, int done, int plus,
		int minus) implements TimelineEntry {

	/** @param doneBefore the answer in the entry before, or null if it was not answered there */
	public record Check(long habitId, String name, boolean done, Boolean doneBefore, String note) {
	}

	/** An entry as it is saved. */
	record Stored(long id, LocalDate date, String note, List<Answer> answers) {
	}

	record Answer(long habitId, String name, boolean done, String note) {
	}

	/** @param previous the habit entry before this one, or null for the first */
	static HabitEntry compare(Stored previous, Stored entry) {
		Map<Long, Boolean> before = new HashMap<>();
		if (previous != null) {
			previous.answers().forEach(a -> before.put(a.habitId(), a.done()));
		}
		int done = 0, plus = 0, minus = 0;
		for (Answer answer : entry.answers()) {
			Boolean was = before.get(answer.habitId());
			if (answer.done()) {
				done++;
			}
			if (was != null && was != answer.done()) {
				if (answer.done()) {
					plus++;
				}
				else {
					minus++;
				}
			}
		}
		List<Check> checks = entry.answers()
			.stream()
			.map(a -> new Check(a.habitId(), a.name(), a.done(), before.get(a.habitId()), a.note()))
			.toList();
		return new HabitEntry("HABIT", entry.id(), entry.date().atStartOfDay(), entry.note(),
				previous == null ? null : previous.date(), checks, done, plus, minus);
	}

}
