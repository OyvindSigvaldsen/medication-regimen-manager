package app.timeline.symptoms;

import java.util.List;

/**
 * What the form for a date starts from.
 *
 * @param entry the entry for that date, or null if there is none
 * @param first whether no earlier date has a symptom entry
 * @param before where every symptom recorded earlier stood before that date
 */
public record SymptomForm(SymptomEntry entry, boolean first, List<SymptomState> before) {
}
