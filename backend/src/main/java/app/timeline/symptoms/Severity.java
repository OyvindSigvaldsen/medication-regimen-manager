package app.timeline.symptoms;

/** The word shown for a severity number. The number itself stays in the backend. */
public enum Severity {

	REMISSION(0), MILD(2), MODERATE(5), SEVERE(8);

	/** The number a symptom gets when tracking starts at this severity. */
	final int start;

	Severity(int start) {
		this.start = start;
	}

	static Severity of(int number) {
		if (number <= 0) {
			return REMISSION;
		}
		return number <= 3 ? MILD : number <= 6 ? MODERATE : SEVERE;
	}

}
