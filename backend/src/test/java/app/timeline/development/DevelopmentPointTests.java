package app.timeline.development;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;

class DevelopmentPointTests {

	@Test
	void hasNoLineWithoutEntries() {
		assertThat(DevelopmentPoint.line(Map.of(), Map.of(), day(5))).isEmpty();
	}

	@Test
	void addsUpSymptomsAndHabitsFromTheFirstEntryToToday() {
		assertThat(DevelopmentPoint.line(Map.of(day(2), 0, day(4), -4), Map.of(day(3), 1, day(4), -2), day(5)))
			.containsExactly(new DevelopmentPoint(day(2), 0, 0, null), new DevelopmentPoint(day(3), 1, null, 1),
					new DevelopmentPoint(day(4), -5, -4, -2), new DevelopmentPoint(day(5), -5, null, null));
	}

	private static LocalDate day(int day) {
		return LocalDate.of(2026, 3, day);
	}

}
