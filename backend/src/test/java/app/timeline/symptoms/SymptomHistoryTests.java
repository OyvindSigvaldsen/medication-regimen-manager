package app.timeline.symptoms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.LocalDate;
import java.util.List;

import app.timeline.symptoms.SymptomEntry.GroupCount;
import app.timeline.symptoms.SymptomHistory.OrderException;
import app.timeline.symptoms.SymptomHistory.Recorded;
import app.timeline.symptoms.SymptomHistory.Stored;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SymptomHistoryTests {

	private static final SymptomRef MOOD = new SymptomRef(1, "Low mood", "Depression", "DEP");

	private static final SymptomRef PANIC = new SymptomRef(2, "Panic", "Anxiety", "ANX");

	@ParameterizedTest
	@CsvSource({ "0,REMISSION", "1,MILD", "3,MILD", "4,MODERATE", "6,MODERATE", "7,SEVERE", "20,SEVERE" })
	void showsANumberAsAWord(int number, Severity word) {
		assertThat(Severity.of(number)).isEqualTo(word);
	}

	@ParameterizedTest
	@CsvSource({ "MILD,2", "MODERATE,5", "SEVERE,8" })
	void startsAtTheNumberForItsSeverity(Severity severity, int number) {
		assertThat(numberAfter(start(MOOD, Change.STARTED_NEW, severity))).isEqualTo(number);
	}

	@ParameterizedTest
	@CsvSource({ "SEVERELY_WORSE,8", "NOTICEABLY_WORSE,7", "SLIGHTLY_WORSE,6", "NO_CHANGE,5", "SLIGHTLY_BETTER,4",
			"NOTICEABLY_BETTER,3", "REMISSION,0", "STOPPED,0" })
	void eachChangeMovesAModerateSymptom(Change change, int number) {
		assertThat(numberAfter(start(MOOD, Change.STARTED_EXISTING, Severity.MODERATE), change(MOOD, change)))
			.isEqualTo(number);
	}

	@Test
	void improvementNeverEndsInRemissionByItself() {
		assertThat(numberAfter(start(MOOD, Change.STARTED_NEW, Severity.MILD), change(MOOD, Change.NOTICEABLY_BETTER),
				change(MOOD, Change.NOTICEABLY_BETTER)))
			.isEqualTo(1);
	}

	@Test
	void linesShowSeverityBeforeAndAfter() {
		var history = replay(start(MOOD, Change.STARTED_NEW, Severity.MODERATE), change(MOOD, Change.NOTICEABLY_WORSE),
				change(MOOD, Change.STOPPED));
		assertThat(line(history, 0)).isEqualTo(
				new SymptomChange(MOOD, Change.STARTED_NEW, false, null, Severity.MODERATE, null));
		assertThat(line(history, 1)).isEqualTo(new SymptomChange(MOOD, Change.NOTICEABLY_WORSE, false,
				Severity.MODERATE, Severity.SEVERE, null));
		assertThat(line(history, 2)).isEqualTo(
				new SymptomChange(MOOD, Change.STOPPED, false, Severity.SEVERE, null, null));
	}

	@Test
	void aSymptomThatStartsAfterRemissionHasReturned() {
		var history = replay(start(MOOD, Change.STARTED_NEW, Severity.MILD), change(MOOD, Change.REMISSION),
				start(MOOD, Change.STARTED_EXISTING, Severity.SEVERE));
		assertThat(line(history, 2).returned()).isTrue();
		assertThat(line(history, 2).change()).isEqualTo(Change.STARTED_NEW);
	}

	@Test
	void aSymptomThatStartsAfterItWasStoppedHasNotReturned() {
		var history = replay(start(MOOD, Change.STARTED_NEW, Severity.MILD), change(MOOD, Change.STOPPED),
				start(MOOD, Change.STARTED_EXISTING, Severity.SEVERE));
		assertThat(line(history, 2).returned()).isFalse();
		assertThat(line(history, 2).change()).isEqualTo(Change.STARTED_EXISTING);
	}

	@Test
	void refusesToStartTwice() {
		assertThatExceptionOfType(OrderException.class)
			.isThrownBy(() -> replay(start(MOOD, Change.STARTED_NEW, Severity.MILD),
					start(MOOD, Change.STARTED_NEW, Severity.MILD)))
			.satisfies(e -> assertThat(e.alreadyTracked).isTrue());
	}

	@ParameterizedTest
	@CsvSource({ "REMISSION", "STOPPED" })
	void refusesChangesWhenNotTracked(Change end) {
		assertThatExceptionOfType(OrderException.class)
			.isThrownBy(() -> replay(start(MOOD, Change.STARTED_NEW, Severity.MILD), change(MOOD, end),
					change(MOOD, Change.SLIGHTLY_BETTER)))
			.satisfies(e -> {
				assertThat(e.alreadyTracked).isFalse();
				assertThat(e.date).isEqualTo("2026-03-03");
			});
	}

	@Test
	void graphPointsAreHowFarTheSeverityNumberMoved() {
		assertThat(replay(start(MOOD, Change.STARTED_NEW, Severity.MODERATE), change(MOOD, Change.SEVERELY_WORSE),
				change(MOOD, Change.NOTICEABLY_WORSE), change(MOOD, Change.SLIGHTLY_WORSE),
				change(MOOD, Change.NO_CHANGE), change(MOOD, Change.SLIGHTLY_BETTER),
				change(MOOD, Change.NOTICEABLY_BETTER), change(MOOD, Change.REMISSION))
			.points()).containsExactly(-5, -3, -2, -1, 0, 1, 2, 8);
	}

	@Test
	void improvementGivesNoGraphPointsAtTheLowestSeverity() {
		assertThat(replay(start(MOOD, Change.STARTED_NEW, Severity.MILD), change(MOOD, Change.NOTICEABLY_BETTER),
				change(MOOD, Change.SLIGHTLY_BETTER))
			.points()).containsExactly(-2, 1, 0);
	}

	@Test
	void changingWhatIsTrackedGivesNoGraphPoints() {
		assertThat(replay(start(MOOD, Change.STARTED_EXISTING, Severity.SEVERE), change(MOOD, Change.STOPPED),
				start(MOOD, Change.STARTED_EXISTING, Severity.MILD))
			.points()).containsExactly(0, 0, 0);
	}

	@Test
	void aReturnedSymptomCountsAsWorseOnTheGraph() {
		assertThat(replay(start(MOOD, Change.STARTED_EXISTING, Severity.MILD), change(MOOD, Change.REMISSION),
				start(MOOD, Change.STARTED_EXISTING, Severity.SEVERE))
			.points()).containsExactly(0, 2, -8);
	}

	@Test
	void countsSymptomsPerGroupRegardlessOfStrength() {
		var other = new SymptomRef(3, "Low energy", "Depression", "DEP");
		var third = new SymptomRef(4, "Sleep problems", "Depression", "DEP");
		assertThat(SymptomEntry.count(List.of(counted(MOOD, Change.SEVERELY_WORSE), counted(other, Change.STARTED_NEW),
				counted(third, Change.SLIGHTLY_BETTER), counted(PANIC, Change.REMISSION))))
			.containsExactly(new GroupCount("DEP", 2, 1, 0, 0), new GroupCount("ANX", 0, 1, 0, 0));
	}

	@Test
	void alreadyHadStoppedAndNoChangeAreNeitherBetterNorWorse() {
		assertThat(SymptomEntry.count(List.of(counted(MOOD, Change.STARTED_EXISTING), counted(PANIC, Change.STOPPED))))
			.containsExactly(new GroupCount("DEP", 0, 0, 1, 0), new GroupCount("ANX", 0, 0, 0, 1));
		assertThat(SymptomEntry.count(List.of(counted(MOOD, Change.NO_CHANGE)))).isEmpty();
	}

	private static SymptomChange counted(SymptomRef symptom, Change change) {
		return new SymptomChange(symptom, change, false, null, null, null);
	}

	private static Recorded start(SymptomRef symptom, Change change, Severity severity) {
		return new Recorded(symptom, change, severity, null);
	}

	private static Recorded change(SymptomRef symptom, Change change) {
		return new Recorded(symptom, change, null, null);
	}

	/** One entry per day from 1 March, with one change each. */
	private static SymptomHistory replay(Recorded... changes) {
		var entries = new java.util.ArrayList<Stored>();
		for (Recorded change : changes) {
			entries.add(new Stored(null, LocalDate.of(2026, 3, 1 + entries.size()), null, List.of(change)));
		}
		return SymptomHistory.replay(entries);
	}

	private static SymptomChange line(SymptomHistory history, int entry) {
		return history.changes().get(entry).getFirst();
	}

	private static int numberAfter(Recorded... changes) {
		return replay(changes).states().get(MOOD.id()).number();
	}

}
