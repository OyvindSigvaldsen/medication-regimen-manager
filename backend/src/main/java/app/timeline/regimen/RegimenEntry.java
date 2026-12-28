package app.timeline.regimen;

import java.time.LocalDateTime;
import java.util.List;

import app.timeline.TimelineEntry;

import com.fasterxml.jackson.annotation.JsonFormat;

/** A regimen entry with its diff from the regimen before it. */
public record RegimenEntry(String type, long id, @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime occurredAt,
		String note, boolean first, List<Intake> intakes, List<RegimenChange> changes, RegimenDiff.Counts counts,
		List<ChangeNote> notes) implements TimelineEntry {
}
