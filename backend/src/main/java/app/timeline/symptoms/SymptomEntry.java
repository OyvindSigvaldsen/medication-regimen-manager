package app.timeline.symptoms;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import app.timeline.TimelineEntry;

import com.fasterxml.jackson.annotation.JsonFormat;

/** A symptom entry with the severity each change led to, and the counts for its label. */
public record SymptomEntry(String type, long id, @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime occurredAt,
		String note, List<SymptomChange> changes, List<GroupCount> counts) implements TimelineEntry {

	/** Started counts only symptoms the user already had. Neither it nor stopped is better or worse. */
	public record GroupCount(String group, int plus, int minus, int started, int stopped) {
	}

	/** One count for each group with something to count, in the order the changes have. */
	static List<GroupCount> count(List<SymptomChange> changes) {
		var byGroup = new LinkedHashMap<String, List<Change>>();
		for (SymptomChange change : changes) {
			if (change.change() != Change.NO_CHANGE) {
				byGroup.computeIfAbsent(change.symptom().groupShortName(), g -> new ArrayList<>()).add(change.change());
			}
		}
		return byGroup.entrySet()
			.stream()
			.map(g -> new GroupCount(g.getKey(), (int) g.getValue().stream().filter(Change::countsAsWorse).count(),
					(int) g.getValue().stream().filter(Change::countsAsBetter).count(),
					(int) g.getValue().stream().filter(Change.STARTED_EXISTING::equals).count(),
					(int) g.getValue().stream().filter(Change.STOPPED::equals).count()))
			.toList();
	}

}
