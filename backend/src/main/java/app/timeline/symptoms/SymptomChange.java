package app.timeline.symptoms;

/**
 * One line of a symptom entry. {@code before} is empty when tracking starts and {@code after}
 * when it stops. {@code returned} is set when a symptom starts again after remission.
 */
public record SymptomChange(SymptomRef symptom, Change change, boolean returned, Severity before, Severity after,
		String note) {
}
