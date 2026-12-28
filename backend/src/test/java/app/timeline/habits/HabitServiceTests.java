package app.timeline.habits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import app.timeline.InvalidEntryException;
import app.timeline.TestcontainersConfiguration;
import app.timeline.habits.HabitRequest.CheckRequest;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class HabitServiceTests {

	@Autowired
	HabitService habits;

	@Test
	void savesAnswersWithNotes() {
		long id = habits.create(new HabitRequest(day(1), " Good day ",
				List.of(new CheckRequest(id("Regular meals"), false, " No time "), check("Enough sleep", true))));

		HabitEntry entry = find(id);
		assertThat(entry.note()).isEqualTo("Good day");
		assertThat(entry.checks()).extracting(HabitEntry.Check::name).containsExactly("Enough sleep", "Regular meals");
		assertThat(entry.checks().get(1).note()).isEqualTo("No time");
		assertThat(habits.entryOn(day(1)).id()).isEqualTo(id);
		assertThat(habits.entryOn(day(2))).isNull();
	}

	@Test
	void backdatingEditingAndDeletingRecalculateTheNextEntry() {
		save(1, check("Enough sleep", false));
		long last = save(5, check("Enough sleep", true));
		assertThat(find(last).plus()).isEqualTo(1);

		long between = save(3, check("Enough sleep", true));
		assertThat(find(last).plus()).isZero();
		assertThat(find(last).comparedWith()).isEqualTo(day(3));

		habits.update(between, new HabitRequest(day(9), null, List.of(check("Enough sleep", false))));
		assertThat(find(last).plus()).isEqualTo(1);
		assertThat(find(between).occurredAt()).isEqualTo(day(3).atStartOfDay());

		habits.delete(between);
		assertThat(find(last).comparedWith()).isEqualTo(day(1));
	}

	@Test
	void changingWhatIsTrackedLeavesEntriesUntouched() {
		habits.track(List.of(id("Enough sleep"), id("Regular meals")));
		long entry = save(1, check("Enough sleep", true));
		habits.track(List.of(id("Regular meals")));

		assertThat(tracked()).containsExactly("Regular meals");
		assertThat(find(entry).checks()).hasSize(1);
		habits.track(List.of());
		assertThat(tracked()).isEmpty();
	}

	@Test
	void rejectsInvalidEntries() {
		save(1, check("Enough sleep", true));
		assertInvalid("There is already a habit entry for 01 Mar 2026. Edit that one instead.",
				() -> save(1, check("Enough sleep", true)));
		assertInvalid("Answer at least one habit.", () -> save(2));
		assertInvalid("Choose done or not done for Enough sleep.",
				() -> save(2, new CheckRequest(id("Enough sleep"), null, null)));
		assertInvalid("Enough sleep is listed twice.",
				() -> save(2, check("Enough sleep", true), check("Enough sleep", false)));
		assertInvalid("One of the habits no longer exists. Reload the page and try again.",
				() -> save(2, new CheckRequest(999999L, true, null)));
		assertInvalid("The date cannot be in the future.", () -> habits
			.create(new HabitRequest(LocalDate.now().plusDays(1), null, List.of(check("Enough sleep", true)))));
	}

	@Test
	void ownHabitsAreTrackedAndHaveUniqueNames() {
		habits.addOwn(" Journaling ");
		assertThat(tracked()).containsExactly("Journaling");
		assertInvalid("There is already a habit called “Journaling”.", () -> habits.addOwn("journaling"));
		assertInvalid("There is already a habit called “No alcohol”.", () -> habits.addOwn("NO ALCOHOL"));
		assertInvalid("Enter a name for the habit.", () -> habits.addOwn(" "));
	}

	@Test
	void deletesOnlyOwnHabitsThatWereNeverRecorded() {
		habits.deleteOwn(habits.addOwn("Unused").id());
		habits.addOwn("Used");
		save(1, check("Used", true));

		assertThat(habits.habits()).filteredOn(h -> !h.predefined()).extracting(Habit::name).containsExactly("Used");
		assertInvalid("“Used” is used in an entry and cannot be deleted. Untick it instead.",
				() -> habits.deleteOwn(id("Used")));
		assertInvalid("“No alcohol” comes with the app and cannot be deleted.",
				() -> habits.deleteOwn(id("No alcohol")));
	}

	private List<String> tracked() {
		return habits.habits().stream().filter(Habit::tracked).map(Habit::name).toList();
	}

	private long save(int day, CheckRequest... checks) {
		return habits.create(new HabitRequest(day(day), null, List.of(checks)));
	}

	private HabitEntry find(long id) {
		return habits.entries().stream().filter(e -> e.id() == id).findFirst().orElseThrow();
	}

	private CheckRequest check(String habit, boolean done) {
		return new CheckRequest(id(habit), done, null);
	}

	private long id(String name) {
		return habits.habits().stream().filter(h -> h.name().equals(name)).findFirst().orElseThrow().id();
	}

	private static LocalDate day(int day) {
		return LocalDate.of(2026, 3, day);
	}

	private static void assertInvalid(String message, ThrowingCallable call) {
		assertThatThrownBy(call).isInstanceOfSatisfying(InvalidEntryException.class,
				e -> assertThat(e.getBody().getDetail()).isEqualTo(message));
	}

}
