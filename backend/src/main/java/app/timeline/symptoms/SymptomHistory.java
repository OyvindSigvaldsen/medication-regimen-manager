package app.timeline.symptoms;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Replays symptom entries in date order. Severity, active symptoms and the order rules from
 * SPEC.md all come from here, and none of it is saved.
 *
 * @param changes the lines of each entry, in the same order as the entries
 * @param points how much each entry moves the development graph, in the same order. Up is better.
 * @param states every symptom recorded so far, by id
 */
record SymptomHistory(List<List<SymptomChange>> changes, List<Integer> points, Map<Long, SymptomState> states) {

	/** An entry as it is saved. The id is null until then. */
	record Stored(Long id, LocalDate date, String note, List<Recorded> changes) {
	}

	record Recorded(SymptomRef symptom, Change change, Severity startSeverity, String note) {
	}

	/** An entry starts a symptom that is already tracked, or changes one that is not. */
	static class OrderException extends RuntimeException {

		final LocalDate date;

		final SymptomRef symptom;

		final boolean alreadyTracked;

		OrderException(LocalDate date, SymptomRef symptom, boolean alreadyTracked) {
			super(symptom.name() + " on " + date);
			this.date = date;
			this.symptom = symptom;
			this.alreadyTracked = alreadyTracked;
		}

	}

	/** @param entries oldest first */
	static SymptomHistory replay(List<Stored> entries) {
		var states = new LinkedHashMap<Long, SymptomState>();
		var changes = new ArrayList<List<SymptomChange>>();
		var points = new ArrayList<Integer>();
		for (Stored entry : entries) {
			var lines = new ArrayList<SymptomChange>();
			int moved = 0;
			for (Recorded recorded : entry.changes()) {
				SymptomRef symptom = recorded.symptom();
				SymptomState before = states.get(symptom.id());
				boolean active = before != null && before.active();
				if (recorded.change().starts() == active) {
					throw new OrderException(entry.date(), symptom, active);
				}
				boolean returned = recorded.change().starts() && before != null
						&& before.lastChange() == Change.REMISSION;
				// A symptom that returns is always worse, also if it was saved as one the user already had.
				Change change = returned ? Change.STARTED_NEW : recorded.change();
				int numberBefore = active ? before.number() : 0;
				int number = change.apply(numberBefore, recorded.startSeverity());
				if (change.movesGraph()) {
					moved += numberBefore - number;
				}
				lines.add(new SymptomChange(symptom, change, returned, active ? before.severity() : null,
						change == Change.STOPPED ? null : Severity.of(number), recorded.note()));
				states.put(symptom.id(), new SymptomState(symptom, number, change, entry.date()));
			}
			changes.add(List.copyOf(lines));
			points.add(moved);
		}
		return new SymptomHistory(changes, points, states);
	}

}
