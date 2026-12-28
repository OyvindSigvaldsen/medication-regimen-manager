package app.timeline;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import app.timeline.habits.HabitService;
import app.timeline.regimen.RegimenService;
import app.timeline.symptoms.SymptomService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Every entry on the timeline, oldest first. */
@RestController
class TimelineController {

	private static final Comparator<TimelineEntry> BY_TIME = Comparator.comparing(TimelineEntry::occurredAt)
		.thenComparing(TimelineEntry::id);

	private final RegimenService regimens;

	private final SymptomService symptoms;

	private final HabitService habits;

	TimelineController(RegimenService regimens, SymptomService symptoms, HabitService habits) {
		this.regimens = regimens;
		this.symptoms = symptoms;
		this.habits = habits;
	}

	@GetMapping("/api/timeline")
	List<TimelineEntry> timeline() {
		return Stream.of(regimens.entries(), symptoms.entries(), habits.entries())
			.<TimelineEntry>flatMap(List::stream)
			.sorted(BY_TIME)
			.toList();
	}

}
