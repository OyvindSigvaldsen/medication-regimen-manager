package app.timeline.habits;

/** @param recorded whether any entry uses it. If so, it cannot be deleted. */
public record Habit(long id, String name, boolean predefined, boolean tracked, boolean recorded) {
}
