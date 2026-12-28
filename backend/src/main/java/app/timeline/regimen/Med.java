package app.timeline.regimen;

import java.util.Locale;

/** A medication. The id is null until it has been saved in the store. */
public record Med(Long id, String name, String unit) {

	/** Names are unique when case is ignored, so this identifies a medication before it has an id. */
	String key() {
		return name.toLowerCase(Locale.ROOT);
	}

}
