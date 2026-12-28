package app.timeline;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class SchemaTests {

	@Autowired
	JdbcClient jdbc;

	@Test
	void allowsOneSymptomEntryPerDate() {
		addEntry("SYMPTOM", "2026-03-04 00:00");
		assertThatThrownBy(() -> addEntry("SYMPTOM", "2026-03-04 00:00"))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void allowsSeveralRegimenEntriesAndOtherTypesOnTheSameDate() {
		assertThatCode(() -> {
			addEntry("REGIMEN", "2026-03-04 09:00");
			addEntry("REGIMEN", "2026-03-04 09:00");
			addEntry("SYMPTOM", "2026-03-04 00:00");
			addEntry("HABIT", "2026-03-04 00:00");
		}).doesNotThrowAnyException();
	}

	@Test
	void requiresSeverityWhenTrackingStarts() {
		long entry = addEntry("SYMPTOM", "2026-03-04 00:00");
		assertThatThrownBy(() -> addChange(entry, "STARTED_NEW", null))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void rejectsSeverityOnLaterChanges() {
		long entry = addEntry("SYMPTOM", "2026-03-04 00:00");
		assertThatThrownBy(() -> addChange(entry, "SLIGHTLY_WORSE", "MILD"))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void treatsMedicationNamesAsTheSameRegardlessOfCase() {
		jdbc.sql("insert into meds (name, unit) values ('Med A', 'mg')").update();
		assertThatThrownBy(() -> jdbc.sql("insert into meds (name, unit) values ('med a', 'mg')").update())
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	private long addEntry(String type, String occurredAt) {
		return jdbc.sql("insert into entries (type, occurred_at) values (?, ?::timestamp) returning id")
			.param(type)
			.param(occurredAt)
			.query(Long.class)
			.single();
	}

	private void addChange(long entryId, String change, String startSeverity) {
		jdbc.sql("""
				insert into symptom_changes (entry_id, symptom_id, change, start_severity)
				values (:entry, (select min(id) from symptoms), :change, :severity)
				""")
			.param("entry", entryId)
			.param("change", change)
			.param("severity", startSeverity, java.sql.Types.VARCHAR)
			.update();
	}

}
