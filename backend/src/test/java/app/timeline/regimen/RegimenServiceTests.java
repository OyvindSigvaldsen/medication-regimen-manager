package app.timeline.regimen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import app.timeline.InvalidEntryException;
import app.timeline.TestcontainersConfiguration;
import app.timeline.regimen.RegimenChange.Type;
import app.timeline.regimen.RegimenRequest.IntakeRequest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class RegimenServiceTests {

	@Autowired
	RegimenService regimens;

	@Test
	void storesNewMedicationsAndReusesThemRegardlessOfCase() {
		save("2026-01-01T09:00", row("Med A", "08:00", "50"));
		save("2026-01-02T09:00", row("med a", "08:00", "100"));

		assertThat(regimens.meds()).extracting(Med::name).containsExactly("Med A");
		assertThat(regimens.entries().get(1).changes()).extracting(RegimenChange::type)
			.containsExactly(Type.DOSE_CHANGED);
	}

	@Test
	void keepsStoppedMedicationsInTheStore() {
		save("2026-01-01T09:00", row("Med A", "08:00", "50"));
		save("2026-01-02T09:00");

		assertThat(regimens.regimenAt(LocalDateTime.parse("2026-01-03T00:00"))).isEmpty();
		assertThat(regimens.meds()).hasSize(1);
	}

	@Test
	void rejectsAKnownMedicationWithAnotherUnit() {
		save("2026-01-01T09:00", row("Med A", "08:00", "50"));
		var other = new IntakeRequest(null, "Med A", "ml", LocalTime.of(8, 0), BigDecimal.ONE);
		assertInvalid("2026-01-02T09:00", "Med A is measured in mg, not ml.", other);
	}

	@Test
	void rejectsInvalidRegimens() {
		assertInvalid("2026-01-01T09:00", "Nothing has changed from the regimen before this one.");
		assertInvalid("2026-01-01T09:00", "The dose of Med A must be greater than 0.", row("Med A", "08:00", "0"));
		assertInvalid("2026-01-01T09:00", "Med A is listed twice at 08:00.", row("Med A", "08:00", "1"),
				row("med a", "08:00", "2"));
		assertInvalid("2999-01-01T09:00", "The date and time cannot be in the future.", row("Med A", "08:00", "1"));
	}

	@Test
	void backdatingRecalculatesLaterDiffs() {
		save("2026-01-01T09:00", row("Med A", "08:00", "50"));
		long last = save("2026-01-10T09:00", row("Med A", "08:00", "100"));
		save("2026-01-05T09:00", row("Med A", "08:00", "100"));

		RegimenEntry entry = find(last);
		assertThat(entry.changes()).isEmpty();
		assertThat(regimens.regimenAt(LocalDateTime.parse("2026-01-03T00:00")).getFirst().dose())
			.isEqualByComparingTo("50");
	}

	@Test
	void ordersEntriesAtTheSameMomentById() {
		save("2026-01-01T09:00", row("Med A", "08:00", "50"));
		save("2026-01-01T09:00", row("Med A", "08:00", "100"));

		RegimenEntry second = regimens.entries().get(1);
		assertThat(second.changes().getFirst().before().getFirst().dose()).isEqualByComparingTo("50");
	}

	@Test
	void editingComparesWithTheEntryBeforeNotWithItself() {
		save("2026-01-01T09:00", row("Med A", "08:00", "50"));
		long id = save("2026-01-02T09:00", row("Med A", "08:00", "100"));

		regimens.update(id, request("2026-01-02T09:00", List.of(), row("Med A", "08:00", "75")));

		RegimenChange change = find(id).changes().getFirst();
		assertThat(change.before().getFirst().dose()).isEqualByComparingTo("50");
		assertThat(change.after().getFirst().dose()).isEqualByComparingTo("75");
	}

	@Test
	void keepsANoteWhoseChangeDisappears() {
		save("2026-01-01T09:00", row("Med A", "08:00", "50"));
		var eight = LocalTime.of(8, 0);
		long id = regimens.create(request("2026-01-10T09:00", List.of(new ChangeNote("Med A", eight, eight, "Why")),
				row("Med A", "08:00", "100")));
		long between = save("2026-01-05T09:00", row("Med A", "08:00", "100"));

		assertThat(find(id).changes()).isEmpty();
		assertThat(find(id).notes()).extracting(ChangeNote::note).containsExactly("Why");

		regimens.delete(between);
		assertThat(find(id).changes()).hasSize(1);
	}

	@Test
	void savesNotesOnStartedMedicationsWithoutClockTimes() {
		long id = regimens.create(request("2026-01-01T09:00", List.of(new ChangeNote("Med A", null, null, " Why ")),
				row("Med A", "08:00", "50")));
		assertThat(find(id).notes()).containsExactly(new ChangeNote("Med A", null, null, "Why"));
	}

	private RegimenEntry find(long id) {
		return regimens.entries().stream().filter(e -> e.id() == id).findFirst().orElseThrow();
	}

	private long save(String at, IntakeRequest... rows) {
		return regimens.create(request(at, List.of(), rows));
	}

	private void assertInvalid(String at, String message, IntakeRequest... rows) {
		assertThatThrownBy(() -> save(at, rows)).isInstanceOfSatisfying(InvalidEntryException.class,
				e -> assertThat(e.getBody().getDetail()).isEqualTo(message));
	}

	private static RegimenRequest request(String at, List<ChangeNote> notes, IntakeRequest... rows) {
		return new RegimenRequest(LocalDateTime.parse(at), null, List.of(rows), notes);
	}

	private static IntakeRequest row(String med, String clock, String dose) {
		return new IntakeRequest(null, med, "mg", LocalTime.parse(clock), new BigDecimal(dose));
	}

}
