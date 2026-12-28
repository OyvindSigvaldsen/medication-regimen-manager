package app.timeline.symptoms;

/** What one entry can record for a symptom: that tracking starts or stops, or a step on the change scale. */
public enum Change {

	STARTED_NEW(0), STARTED_EXISTING(0), STOPPED(0),

	SEVERELY_WORSE(3), NOTICEABLY_WORSE(2), SLIGHTLY_WORSE(1), NO_CHANGE(0), SLIGHTLY_BETTER(-1), NOTICEABLY_BETTER(-2),
	REMISSION(0);

	private final int step;

	Change(int step) {
		this.step = step;
	}

	boolean starts() {
		return this == STARTED_NEW || this == STARTED_EXISTING;
	}

	boolean countsAsWorse() {
		return this == STARTED_NEW || step > 0;
	}

	boolean countsAsBetter() {
		return this == REMISSION || step < 0;
	}

	/** Starting on a symptom the user already had, and stopping, change what is tracked and not how the user is. */
	boolean movesGraph() {
		return this != STARTED_EXISTING && this != STOPPED;
	}

	/** The severity number after this change. Only remission and stopping bring an active symptom below 1. */
	int apply(int number, Severity startSeverity) {
		return switch (this) {
			case STARTED_NEW, STARTED_EXISTING -> startSeverity.start;
			case STOPPED, REMISSION -> 0;
			default -> Math.max(1, number + step);
		};
	}

}
