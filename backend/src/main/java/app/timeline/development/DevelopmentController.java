package app.timeline.development;

import java.time.LocalDate;
import java.util.List;

import app.timeline.habits.HabitService;
import app.timeline.symptoms.SymptomService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The development graph. Regimen changes are deliberately not part of it. */
@RestController
class DevelopmentController {

	private final SymptomService symptoms;

	private final HabitService habits;

	DevelopmentController(SymptomService symptoms, HabitService habits) {
		this.symptoms = symptoms;
		this.habits = habits;
	}

	@GetMapping("/api/development")
	List<DevelopmentPoint> development() {
		return DevelopmentPoint.line(symptoms.points(), habits.points(), LocalDate.now());
	}

}
