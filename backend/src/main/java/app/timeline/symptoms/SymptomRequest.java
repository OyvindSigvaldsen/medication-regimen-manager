package app.timeline.symptoms;

import java.time.LocalDate;
import java.util.List;

public record SymptomRequest(LocalDate date, String note, List<ChangeRequest> changes) {

	public SymptomRequest {
		changes = changes == null ? List.of() : changes;
	}

	/** The start severity is needed only when tracking starts. */
	public record ChangeRequest(Long symptomId, Change change, Severity startSeverity, String note) {
	}

}
