package app.timeline.regimen;

import java.time.LocalTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * One line of a diff. {@code before} and {@code after} hold the intakes it concerns: all of
 * them when a medication starts or stops, otherwise at most one each. The two clock times are
 * empty when a medication starts or stops. With the medication they identify the change, so a
 * note can point to it.
 */
public record RegimenChange(Type type, Med med, List<Intake> before, List<Intake> after,
		@JsonFormat(pattern = "HH:mm") LocalTime clockBefore, @JsonFormat(pattern = "HH:mm") LocalTime clockAfter) {

	public enum Type {

		STARTED, STOPPED, DOSE_CHANGED, TIME_CHANGED, INTAKE_ADDED, INTAKE_REMOVED

	}

}
