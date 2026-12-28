package app.timeline.habits;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HabitController {

	record Created(long id) {
	}

	record NewHabit(String name) {
	}

	/** The entry is null when the date has none. */
	record EntryOnDate(HabitEntry entry) {
	}

	private final HabitService habits;

	HabitController(HabitService habits) {
		this.habits = habits;
	}

	@GetMapping("/api/habits")
	List<Habit> all() {
		return habits.habits();
	}

	@PostMapping("/api/habits")
	@ResponseStatus(HttpStatus.CREATED)
	Habit addOwn(@RequestBody NewHabit habit) {
		return habits.addOwn(habit.name());
	}

	@DeleteMapping("/api/habits/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void deleteOwn(@PathVariable long id) {
		habits.deleteOwn(id);
	}

	@PutMapping("/api/tracked-habits")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void track(@RequestBody List<Long> ids) {
		habits.track(ids);
	}

	@GetMapping("/api/habit-entries")
	EntryOnDate entryOn(@RequestParam LocalDate date) {
		return new EntryOnDate(habits.entryOn(date));
	}

	@PostMapping("/api/habit-entries")
	@ResponseStatus(HttpStatus.CREATED)
	Created create(@RequestBody HabitRequest request) {
		return new Created(habits.create(request));
	}

	@PutMapping("/api/habit-entries/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void update(@PathVariable long id, @RequestBody HabitRequest request) {
		habits.update(id, request);
	}

	@DeleteMapping("/api/habit-entries/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable long id) {
		habits.delete(id);
	}

}
