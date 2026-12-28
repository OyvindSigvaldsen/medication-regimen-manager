package app.timeline.regimen;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RegimenRepository {

	/** A saved regimen, before it is compared with the one before it. */
	record Stored(long id, LocalDateTime occurredAt, String note, List<Intake> intakes, List<ChangeNote> notes) {
	}

	private final JdbcClient jdbc;

	RegimenRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	List<Med> findMeds() {
		return jdbc.sql("select id, name, unit from meds order by lower(name)").query(Med.class).list();
	}

	/** Every regimen entry, oldest first. */
	List<Stored> findAll() {
		record IntakeRow(long entryId, Intake intake) {
		}
		record NoteRow(long entryId, ChangeNote note) {
		}
		Map<Long, List<Intake>> intakes = jdbc
			.sql("""
					select i.entry_id, i.clock, i.dose, m.id, m.name, m.unit
					from intakes i join meds m on m.id = i.med_id
					order by i.clock, lower(m.name)
					""")
			.query((rs, n) -> new IntakeRow(rs.getLong("entry_id"),
					new Intake(new Med(rs.getLong("id"), rs.getString("name"), rs.getString("unit")),
							rs.getObject("clock", LocalTime.class), rs.getBigDecimal("dose"))))
			.list()
			.stream()
			.collect(Collectors.groupingBy(IntakeRow::entryId,
					Collectors.mapping(IntakeRow::intake, Collectors.toList())));

		Map<Long, List<ChangeNote>> notes = jdbc
			.sql("""
					select n.entry_id, m.name, n.clock_before, n.clock_after, n.note
					from regimen_notes n join meds m on m.id = n.med_id
					order by n.id
					""")
			.query((rs, n) -> new NoteRow(rs.getLong("entry_id"),
					new ChangeNote(rs.getString("name"), rs.getObject("clock_before", LocalTime.class),
							rs.getObject("clock_after", LocalTime.class), rs.getString("note"))))
			.list()
			.stream()
			.collect(Collectors.groupingBy(NoteRow::entryId, Collectors.mapping(NoteRow::note, Collectors.toList())));

		return jdbc.sql("select id, occurred_at, note from entries where type = 'REGIMEN' order by occurred_at, id")
			.query((rs, n) -> new Stored(rs.getLong("id"), rs.getObject("occurred_at", LocalDateTime.class),
					rs.getString("note"), intakes.getOrDefault(rs.getLong("id"), List.of()),
					notes.getOrDefault(rs.getLong("id"), List.of())))
			.list();
	}

	long insertMed(String name, String unit) {
		return jdbc.sql("insert into meds (name, unit) values (:name, :unit) returning id")
			.param("name", name)
			.param("unit", unit)
			.query(Long.class)
			.single();
	}

	long insertEntry(LocalDateTime occurredAt, String note) {
		return jdbc.sql("insert into entries (type, occurred_at, note) values ('REGIMEN', :at, :note) returning id")
			.param("at", occurredAt)
			.param("note", note, Types.VARCHAR)
			.query(Long.class)
			.single();
	}

	/** Updates the entry itself and clears its intakes and notes, ready to be written again. */
	void resetEntry(long id, LocalDateTime occurredAt, String note) {
		jdbc.sql("update entries set occurred_at = :at, note = :note where id = :id")
			.param("at", occurredAt)
			.param("note", note, Types.VARCHAR)
			.param("id", id)
			.update();
		jdbc.sql("delete from intakes where entry_id = :id").param("id", id).update();
		jdbc.sql("delete from regimen_notes where entry_id = :id").param("id", id).update();
	}

	void insertIntake(long entryId, long medId, LocalTime clock, BigDecimal dose) {
		jdbc.sql("insert into intakes (entry_id, med_id, clock, dose) values (:entry, :med, :clock, :dose)")
			.param("entry", entryId)
			.param("med", medId)
			.param("clock", clock)
			.param("dose", dose)
			.update();
	}

	void insertNote(long entryId, long medId, ChangeNote note) {
		jdbc.sql("""
				insert into regimen_notes (entry_id, med_id, clock_before, clock_after, note)
				values (:entry, :med, :before, :after, :note)
				""")
			.param("entry", entryId)
			.param("med", medId)
			.param("before", note.clockBefore(), Types.TIME)
			.param("after", note.clockAfter(), Types.TIME)
			.param("note", note.note())
			.update();
	}

	boolean delete(long id) {
		return jdbc.sql("delete from entries where id = :id and type = 'REGIMEN'").param("id", id).update() > 0;
	}

}
