package app.timeline;

/** Text typed by the user. */
public final class Text {

	private Text() {
	}

	/** Without the space around it, or null when nothing is left. */
	public static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}

}
