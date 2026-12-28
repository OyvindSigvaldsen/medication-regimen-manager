package app.timeline.symptoms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import app.timeline.InvalidEntryException;
import app.timeline.TestcontainersConfiguration;
import app.timeline.symptoms.SymptomRequest.ChangeRequest;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class SymptomServiceTests {

	@Autowired
	SymptomService symptoms;

	@Test
	void savesAnEntryWithNotesInGroupOrder() {
		long id = symptoms.create(new SymptomRequest(day(1), " Bad week ",
				List.of(new ChangeRequest(id("Panic"), Change.STARTED_NEW, Severity.MILD, " At work "),
						start("Low mood", Severity.MODERATE))));

		SymptomEntry entry = find(id);
		assertThat(entry.note()).isEqualTo("Bad week");
		assertThat(entry.changes()).extracting(c -> c.symptom().name()).containsExactly("Low mood", "Panic");
		assertThat(entry.changes().get(1).note()).isEqualTo("At work");
	}

	@Test
	void listsActiveSymptomsForADate() {
		save(1, start("Low mood", Severity.MODERATE), start("Panic", Severity.MILD));
		save(3, step("Low mood", Change.REMISSION), step("Panic", Change.SEVERELY_WORSE));

		assertThat(symptoms.activeOn(day(2))).extracting(s -> s.symptom().name()).containsExactly("Low mood", "Panic");
		assertThat(symptoms.activeOn(day(3))).singleElement().satisfies(panic -> {
			assertThat(panic.severity()).isEqualTo(Severity.MODERATE);
			assertThat(panic.lastChange()).isEqualTo(Change.SEVERELY_WORSE);
			assertThat(panic.lastDate()).isEqualTo(day(3));
		});
	}

	@Test
	void theFormStartsFromTheStateBeforeItsDate() {
		save(1, start("Low mood", Severity.MODERATE));
		long id = save(3, step("Low mood", Change.REMISSION));

		SymptomForm form = symptoms.form(day(3));
		assertThat(form.entry().id()).isEqualTo(id);
		assertThat(form.first()).isFalse();
		assertThat(form.before()).singleElement().satisfies(s -> assertThat(s.active()).isTrue());

		assertThat(symptoms.form(day(1)).first()).isTrue();
		assertThat(symptoms.form(day(2)).entry()).isNull();
		assertThat(symptoms.form(day(4)).before()).singleElement().satisfies(s -> assertThat(s.active()).isFalse());
	}

	@Test
	void backdatingRecalculatesLaterSeverity() {
		save(1, start("Low mood", Severity.MODERATE));
		long last = save(5, step("Low mood", Change.SLIGHTLY_WORSE));
		assertThat(find(last).changes().getFirst().after()).isEqualTo(Severity.MODERATE);

		save(3, step("Low mood", Change.SLIGHTLY_WORSE));
		assertThat(find(last).changes().getFirst().after()).isEqualTo(Severity.SEVERE);
	}

	@Test
	void editingReplacesTheChangesAndKeepsTheDate() {
		save(1, start("Low mood", Severity.MODERATE));
		long id = save(2, step("Low mood", Change.SLIGHTLY_WORSE));
		symptoms.update(id, new SymptomRequest(day(9), null, List.of(step("Low mood", Change.NOTICEABLY_BETTER))));

		assertThat(find(id).occurredAt()).isEqualTo(day(2).atStartOfDay());
		assertThat(find(id).changes()).extracting(SymptomChange::change).containsExactly(Change.NOTICEABLY_BETTER);
	}

	@Test
	void refusesWhatWouldBreakALaterEntryAndNamesIt() {
		long first = save(1, start("Low mood", Severity.MODERATE));
		long second = save(2, step("Low mood", Change.NO_CHANGE));
		save(5, step("Low mood", Change.SLIGHTLY_BETTER));

		String lost = "This does not fit with the symptom entry for 05 Mar 2026, which has a change for Low mood."
				+ " It would no longer be tracked by then.";
		assertInvalid(lost, () -> symptoms.update(second,
				new SymptomRequest(day(2), null, List.of(step("Low mood", Change.REMISSION)))));
		assertInvalid(lost, () -> save(3, step("Low mood", Change.STOPPED)));
		assertInvalid(lost.replace("05 Mar", "02 Mar"), () -> symptoms.delete(first));

		save(1 + 9, start("Panic", Severity.MILD));
		assertInvalid("This does not fit with the symptom entry for 10 Mar 2026, which starts tracking Panic."
				+ " It would already be tracked by then.", () -> save(4, start("Panic", Severity.MILD)));
		assertThat(symptoms.entries()).hasSize(4);
	}

	@Test
	void deletesAnEntryNothingDependsOn() {
		save(1, start("Low mood", Severity.MODERATE));
		symptoms.delete(save(2, step("Low mood", Change.REMISSION)));
		assertThat(symptoms.activeOn(day(2))).hasSize(1);
	}

	@Test
	void rejectsInvalidEntries() {
		save(1, start("Low mood", Severity.MODERATE));
		assertInvalid("There is already a symptom entry for 01 Mar 2026. Edit that one instead.",
				() -> save(1, step("Low mood", Change.NO_CHANGE)));
		assertInvalid("Answer or start tracking at least one symptom.", () -> save(2));
		assertInvalid("Choose how severe Panic is now.", () -> save(2, step("Panic", Change.STARTED_NEW)));
		assertInvalid("Choose how severe Panic is now.", () -> save(2, start("Panic", Severity.REMISSION)));
		assertInvalid("Panic is not being tracked on this date.", () -> save(2, step("Panic", Change.NO_CHANGE)));
		assertInvalid("Low mood is already being tracked on this date.", () -> save(2, start("Low mood", Severity.MILD)));
		assertInvalid("Low mood is listed twice.",
				() -> save(2, step("Low mood", Change.NO_CHANGE), step("Low mood", Change.REMISSION)));
		assertInvalid("The date cannot be in the future.", () -> symptoms
			.create(new SymptomRequest(LocalDate.now().plusDays(1), null, List.of(step("Low mood", Change.NO_CHANGE)))));
	}

	@Test
	void addsOwnSymptomsWithNamesUniqueWithinTheGroup() {
		long depression = symptoms.groups().get(0).id();
		long other = symptoms.groups().get(2).id();
		symptoms.addOwn(depression, " Crying ");

		assertThat(symptoms.groups().get(0).symptoms()).filteredOn(s -> !s.predefined())
			.extracting(SymptomGroup.Symptom::name)
			.containsExactly("Crying");
		assertInvalid("Depression already has “Crying”.", () -> symptoms.addOwn(depression, "crying"));
		assertInvalid("Depression already has “Low mood”.", () -> symptoms.addOwn(depression, "LOW MOOD"));
		assertInvalid("Enter a name for the symptom.", () -> symptoms.addOwn(depression, " "));
		assertThat(symptoms.addOwn(other, "Crying").predefined()).isFalse();
	}

	@Test
	void deletesOnlyOwnSymptomsThatWereNeverRecorded() {
		long group = symptoms.groups().get(2).id();
		long unused = symptoms.addOwn(group, "Unused").id();
		symptoms.addOwn(group, "Used");
		save(1, start("Used", Severity.MILD));

		symptoms.deleteOwn(unused);
		assertThat(symptoms.groups().get(2).symptoms()).extracting(SymptomGroup.Symptom::name).containsExactly("Used");
		assertInvalid("“Used” is used in an entry and cannot be deleted. Stop tracking it instead.",
				() -> symptoms.deleteOwn(id("Used")));
		assertInvalid("“Low mood” comes from the config file and cannot be deleted here.",
				() -> symptoms.deleteOwn(id("Low mood")));
	}

	private long save(int day, ChangeRequest... changes) {
		return symptoms.create(new SymptomRequest(day(day), null, List.of(changes)));
	}

	private SymptomEntry find(long id) {
		return symptoms.entries().stream().filter(e -> e.id() == id).findFirst().orElseThrow();
	}

	private long id(String name) {
		return symptoms.groups()
			.stream()
			.flatMap(g -> g.symptoms().stream())
			.filter(s -> s.name().equals(name))
			.findFirst()
			.orElseThrow()
			.id();
	}

	private ChangeRequest start(String symptom, Severity severity) {
		return new ChangeRequest(id(symptom), Change.STARTED_NEW, severity, null);
	}

	private ChangeRequest step(String symptom, Change change) {
		return new ChangeRequest(id(symptom), change, null, null);
	}

	private static LocalDate day(int day) {
		return LocalDate.of(2026, 3, day);
	}

	private static void assertInvalid(String message, ThrowingCallable call) {
		assertThatThrownBy(call).isInstanceOfSatisfying(InvalidEntryException.class,
				e -> assertThat(e.getBody().getDetail()).isEqualTo(message));
	}

}
