package app.timeline.regimen;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record RegimenRequest(LocalDateTime occurredAt, String note, List<IntakeRequest> intakes,
		List<ChangeNote> notes) {

	public RegimenRequest {
		intakes = intakes == null ? List.of() : intakes;
		notes = notes == null ? List.of() : notes;
	}

	/** Either the id of a medication in the store, or the name and unit of a new one. */
	public record IntakeRequest(Long medId, String name, String unit, LocalTime clock, BigDecimal dose) {
	}

}
