package app.timeline.symptoms;

/** A symptom with the group it belongs to. */
public record SymptomRef(long id, String name, String group, String groupShortName) {
}
