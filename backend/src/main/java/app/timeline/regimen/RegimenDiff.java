package app.timeline.regimen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import app.timeline.regimen.RegimenChange.Type;

/** The diff rules and label counts from SPEC.md. */
public record RegimenDiff(List<RegimenChange> changes, Counts counts) {

	public record Count(int plus, int minus) {
	}

	public record Counts(Count meds, Count dose, Count timing) {
	}

	static RegimenDiff between(List<Intake> before, List<Intake> after) {
		Map<String, List<Intake>> old = byMed(before);
		Map<String, List<Intake>> current = byMed(after);
		var meds = new TreeSet<>(old.keySet());
		meds.addAll(current.keySet());

		var changes = new ArrayList<RegimenChange>();
		for (String med : meds) {
			List<Intake> was = old.getOrDefault(med, List.of());
			List<Intake> is = current.getOrDefault(med, List.of());
			if (was.isEmpty()) {
				changes.add(new RegimenChange(Type.STARTED, is.getFirst().med(), was, is, null, null));
			}
			else if (is.isEmpty()) {
				changes.add(new RegimenChange(Type.STOPPED, was.getFirst().med(), was, is, null, null));
			}
			else {
				changes.addAll(compareIntakes(was, is));
			}
		}
		return new RegimenDiff(List.copyOf(changes), count(changes));
	}

	private static List<RegimenChange> compareIntakes(List<Intake> before, List<Intake> after) {
		var changes = new ArrayList<RegimenChange>();
		var was = new ArrayList<>(before);
		var is = new ArrayList<>(after);

		for (Intake old : before) {
			after.stream().filter(i -> i.clock().equals(old.clock())).findFirst().ifPresent(same -> {
				was.remove(old);
				is.remove(same);
				if (old.dose().compareTo(same.dose()) != 0) {
					changes.add(change(Type.DOSE_CHANGED, old, same));
				}
			});
		}
		// What is left has no counterpart at the same time, so pair it in time order.
		int pairs = Math.min(was.size(), is.size());
		for (int i = 0; i < pairs; i++) {
			changes.add(change(Type.TIME_CHANGED, was.get(i), is.get(i)));
		}
		was.stream().skip(pairs).forEach(i -> changes.add(change(Type.INTAKE_REMOVED, i, null)));
		is.stream().skip(pairs).forEach(i -> changes.add(change(Type.INTAKE_ADDED, null, i)));
		return changes;
	}

	private static RegimenChange change(Type type, Intake before, Intake after) {
		return new RegimenChange(type, (after != null ? after : before).med(),
				before == null ? List.of() : List.of(before), after == null ? List.of() : List.of(after),
				before == null ? null : before.clock(), after == null ? null : after.clock());
	}

	private static Counts count(List<RegimenChange> changes) {
		int started = 0, stopped = 0, raised = 0, lowered = 0, added = 0, removed = 0;
		for (RegimenChange change : changes) {
			switch (change.type()) {
				case STARTED -> started++;
				case STOPPED -> stopped++;
				case INTAKE_ADDED -> added++;
				case INTAKE_REMOVED -> removed++;
				case DOSE_CHANGED, TIME_CHANGED -> {
					if (change.type() == Type.TIME_CHANGED) {
						added++;
						removed++;
					}
					int dose = change.after().getFirst().dose().compareTo(change.before().getFirst().dose());
					if (dose > 0) {
						raised++;
					}
					else if (dose < 0) {
						lowered++;
					}
				}
			}
		}
		return new Counts(new Count(started, stopped), new Count(raised, lowered), new Count(added, removed));
	}

	private static Map<String, List<Intake>> byMed(List<Intake> intakes) {
		return intakes.stream()
			.sorted(Intake.BY_TIME)
			.collect(Collectors.groupingBy(i -> i.med().key(), TreeMap::new, Collectors.toList()));
	}

}
