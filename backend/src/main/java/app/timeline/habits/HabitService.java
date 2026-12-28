package app.timeline.habits;

import static app.timeline.Text.blankToNull;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import app.timeline.InvalidEntryException;
import app.timeline.habits.HabitEntry.Answer;
import app.timeline.habits.HabitEntry.Stored;
import app.timeline.habits.HabitRequest.CheckRequest;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class HabitService {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

	private static final int MAX_NAME = 100;

	private final HabitRepository habits;

	HabitService(HabitRepository habits) {
		this.habits = habits;
	}

	@Transactional(readOnly = true)
	public List<Habit> habits() {
		return habits.findHabits();
	}

	@Transactional(readOnly = true)
	public List<HabitEntry> entries() {
		var entries = new ArrayList<HabitEntry>();
		Stored previous = null;
		for (Stored entry : habits.findAll()) {
			entries.add(HabitEntry.compare(previous, entry));
			previous = entry;
		}
		return entries;
	}

	/** How much each habit entry moves the development graph, by date. */
	@Transactional(readOnly = true)
	public Map<LocalDate, Integer> points() {
		return HabitPoints.byDate(habits.findAll());
	}

	/** The entry for the given date, or null if there is none. */
	@Transactional(readOnly = true)
	public HabitEntry entryOn(LocalDate date) {
		return entries().stream().filter(e -> e.occurredAt().toLocalDate().equals(date)).findFirst().orElse(null);
	}

	public long create(HabitRequest request) {
		if (request.date() == null) {
			throw new InvalidEntryException("Enter a date.");
		}
		if (request.date().isAfter(LocalDate.now())) {
			throw new InvalidEntryException("The date cannot be in the future.");
		}
		if (entryOn(request.date()) != null) {
			throw new InvalidEntryException(
					"There is already a habit entry for " + DATE.format(request.date()) + ". Edit that one instead.");
		}
		List<Answer> answers = resolve(request.checks());
		long id = habits.insertEntry(request.date(), blankToNull(request.note()));
		answers.forEach(answer -> habits.insertAnswer(id, answer));
		return id;
	}

	/** An entry keeps its date, so the date in the request is not used. */
	public void update(long id, HabitRequest request) {
		List<Answer> answers = resolve(request.checks());
		if (!habits.resetEntry(id, blankToNull(request.note()))) {
			throw notFound("This entry no longer exists.");
		}
		answers.forEach(answer -> habits.insertAnswer(id, answer));
	}

	public void delete(long id) {
		if (!habits.deleteEntry(id)) {
			throw notFound("This entry no longer exists.");
		}
	}

	/** Tracks exactly the given habits. Entries already saved are not affected. */
	public void track(List<Long> ids) {
		habits.setTracked(ids);
	}

	public Habit addOwn(String typedName) {
		String name = blankToNull(typedName);
		if (name == null) {
			throw new InvalidEntryException("Enter a name for the habit.");
		}
		if (name.length() > MAX_NAME) {
			throw new InvalidEntryException("The name can have at most " + MAX_NAME + " characters.");
		}
		habits.findHabits().stream().filter(h -> h.name().equalsIgnoreCase(name)).findFirst().ifPresent(same -> {
			throw new InvalidEntryException("There is already a habit called “" + same.name() + "”.");
		});
		return new Habit(habits.insertHabit(name), name, false, true, false);
	}

	public void deleteOwn(long id) {
		Habit habit = habits.findHabits()
			.stream()
			.filter(h -> h.id() == id)
			.findFirst()
			.orElseThrow(() -> notFound("This habit no longer exists."));
		if (habit.predefined()) {
			throw new InvalidEntryException("“" + habit.name() + "” comes with the app and cannot be deleted.");
		}
		if (habit.recorded()) {
			throw new InvalidEntryException(
					"“" + habit.name() + "” is used in an entry and cannot be deleted. Untick it instead.");
		}
		habits.deleteHabit(id);
	}

	private List<Answer> resolve(List<CheckRequest> rows) {
		if (rows.isEmpty()) {
			throw new InvalidEntryException("Answer at least one habit.");
		}
		List<Habit> known = habits.findHabits();
		var seen = new HashSet<Long>();
		var answers = new ArrayList<Answer>();
		for (CheckRequest row : rows) {
			Habit habit = known.stream()
				.filter(h -> row.habitId() != null && h.id() == row.habitId())
				.findFirst()
				.orElseThrow(() -> new InvalidEntryException(
						"One of the habits no longer exists. Reload the page and try again."));
			if (row.done() == null) {
				throw new InvalidEntryException("Choose done or not done for " + habit.name() + ".");
			}
			if (!seen.add(habit.id())) {
				throw new InvalidEntryException(habit.name() + " is listed twice.");
			}
			answers.add(new Answer(habit.id(), habit.name(), row.done(), blankToNull(row.note())));
		}
		return answers;
	}

	private static ResponseStatusException notFound(String message) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
	}

}
