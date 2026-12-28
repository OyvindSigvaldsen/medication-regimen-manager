package app.timeline.development;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * One day on the development graph. Up is better.
 *
 * @param total the running total after this day
 * @param symptoms the points from the symptom entry, or null on a day without one
 * @param habits the points from the habit entry, or null on a day without one
 */
public record DevelopmentPoint(LocalDate date, int total, Integer symptoms, Integer habits) {

	/** One point for every day from the first entry to today. Empty when there are no entries. */
	static List<DevelopmentPoint> line(Map<LocalDate, Integer> symptoms, Map<LocalDate, Integer> habits,
			LocalDate today) {
		var points = new ArrayList<DevelopmentPoint>();
		LocalDate first = Stream.concat(symptoms.keySet().stream(), habits.keySet().stream())
			.min(LocalDate::compareTo)
			.orElse(null);
		if (first == null) {
			return points;
		}
		int total = 0;
		for (LocalDate date = first; !date.isAfter(today); date = date.plusDays(1)) {
			total += symptoms.getOrDefault(date, 0) + habits.getOrDefault(date, 0);
			points.add(new DevelopmentPoint(date, total, symptoms.get(date), habits.get(date)));
		}
		return points;
	}

}
