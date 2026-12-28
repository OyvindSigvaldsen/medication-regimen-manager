package app.timeline.regimen;

import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

/** A note on one change, which it points to by medication and clock times. */
public record ChangeNote(String medName, @JsonFormat(pattern = "HH:mm") LocalTime clockBefore,
		@JsonFormat(pattern = "HH:mm") LocalTime clockAfter, String note) {
}
