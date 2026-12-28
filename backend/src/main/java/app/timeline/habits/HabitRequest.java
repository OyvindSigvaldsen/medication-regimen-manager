package app.timeline.habits;

import java.time.LocalDate;
import java.util.List;

/** Skipped habits are left out. */
public record HabitRequest(LocalDate date, String note, List<CheckRequest> checks) {

	public HabitRequest {
		checks = checks == null ? List.of() : checks;
	}

	public record CheckRequest(Long habitId, Boolean done, String note) {
	}

}
