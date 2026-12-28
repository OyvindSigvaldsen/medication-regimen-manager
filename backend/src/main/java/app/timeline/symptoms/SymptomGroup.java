package app.timeline.symptoms;

import java.util.List;

public record SymptomGroup(long id, String name, String shortName, List<Symptom> symptoms) {

	/** @param recorded whether any entry uses it. If so, it cannot be deleted. */
	public record Symptom(long id, String name, boolean predefined, boolean recorded) {
	}

}
