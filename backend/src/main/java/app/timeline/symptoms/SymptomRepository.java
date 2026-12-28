package app.timeline.symptoms;

import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import app.timeline.symptoms.SymptomGroup.Symptom;
import app.timeline.symptoms.SymptomHistory.Recorded;
import app.timeline.symptoms.SymptomHistory.Stored;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class SymptomRepository {

	private final JdbcClient jdbc;

	SymptomRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	List<SymptomGroup> findGroups() {
		record Row(long groupId, Symptom symptom) {
		}
		Map<Long, List<Symptom>> byGroup = jdbc
			.sql("""
					select id, group_id, name, predefined,
					       exists (select from symptom_changes c where c.symptom_id = s.id) as recorded
					from symptoms s
					order by position, lower(name)
					""")
			.query((rs, n) -> new Row(rs.getLong("group_id"), new Symptom(rs.getLong("id"), rs.getString("name"),
					rs.getBoolean("predefined"), rs.getBoolean("recorded"))))
			.list()
			.stream()
			.collect(Collectors.groupingBy(Row::groupId, Collectors.mapping(Row::symptom, Collectors.toList())));

		return jdbc.sql("select id, name, short_name from symptom_groups order by position")
			.query((rs, n) -> new SymptomGroup(rs.getLong("id"), rs.getString("name"), rs.getString("short_name"),
					byGroup.getOrDefault(rs.getLong("id"), List.of())))
			.list();
	}

	long insertSymptom(long groupId, String name) {
		return jdbc.sql("insert into symptoms (group_id, name) values (:group, :name) returning id")
			.param("group", groupId)
			.param("name", name)
			.query(Long.class)
			.single();
	}

	void deleteSymptom(long id) {
		jdbc.sql("delete from symptoms where id = :id and not predefined").param("id", id).update();
	}

	long saveGroup(String name, String shortName, int position) {
		return jdbc.sql("""
				insert into symptom_groups (name, short_name, position) values (:name, :shortName, :position)
				on conflict (short_name) do update set name = excluded.name, position = excluded.position
				returning id
				""")
			.param("name", name)
			.param("shortName", shortName)
			.param("position", position)
			.query(Long.class)
			.single();
	}

	void moveGroup(long id, int position) {
		jdbc.sql("update symptom_groups set position = :position where id = :id")
			.param("position", position)
			.param("id", id)
			.update();
	}

	void deleteGroup(long id) {
		jdbc.sql("delete from symptom_groups where id = :id").param("id", id).update();
	}

	/** An own symptom with the same name becomes the predefined one, and keeps its history. */
	void savePredefined(long groupId, String name, int position) {
		jdbc.sql("""
				insert into symptoms (group_id, name, predefined, position) values (:group, :name, true, :position)
				on conflict (group_id, lower(name))
				do update set name = excluded.name, predefined = true, position = excluded.position
				""").param("group", groupId).param("name", name).param("position", position).update();
	}

	void makeOwn(long id) {
		jdbc.sql("update symptoms set predefined = false, position = 0 where id = :id").param("id", id).update();
	}

	void deletePredefined(long id) {
		jdbc.sql("delete from symptoms where id = :id and predefined").param("id", id).update();
	}

	/** Every symptom entry, oldest first. Its changes are in the order of the groups and their symptoms. */
	List<Stored> findAll() {
		record Row(long entryId, Recorded recorded) {
		}
		Map<Long, List<Recorded>> changes = jdbc
			.sql("""
					select c.entry_id, c.change, c.start_severity, c.note,
					       s.id, s.name, g.name as group_name, g.short_name
					from symptom_changes c
					join symptoms s on s.id = c.symptom_id
					join symptom_groups g on g.id = s.group_id
					order by g.position, s.position, lower(s.name)
					""")
			.query((rs, n) -> {
				String severity = rs.getString("start_severity");
				var symptom = new SymptomRef(rs.getLong("id"), rs.getString("name"), rs.getString("group_name"),
						rs.getString("short_name"));
				return new Row(rs.getLong("entry_id"), new Recorded(symptom, Change.valueOf(rs.getString("change")),
						severity == null ? null : Severity.valueOf(severity), rs.getString("note")));
			})
			.list()
			.stream()
			.collect(Collectors.groupingBy(Row::entryId, Collectors.mapping(Row::recorded, Collectors.toList())));

		return jdbc.sql("select id, occurred_at, note from entries where type = 'SYMPTOM' order by occurred_at")
			.query((rs, n) -> new Stored(rs.getLong("id"),
					rs.getObject("occurred_at", LocalDateTime.class).toLocalDate(), rs.getString("note"),
					changes.getOrDefault(rs.getLong("id"), List.of())))
			.list();
	}

	long insertEntry(LocalDate date, String note) {
		return jdbc.sql("insert into entries (type, occurred_at, note) values ('SYMPTOM', :at, :note) returning id")
			.param("at", date.atStartOfDay())
			.param("note", note, Types.VARCHAR)
			.query(Long.class)
			.single();
	}

	/** Updates the note and clears the changes, ready to be written again. */
	void resetEntry(long id, String note) {
		jdbc.sql("update entries set note = :note where id = :id")
			.param("note", note, Types.VARCHAR)
			.param("id", id)
			.update();
		jdbc.sql("delete from symptom_changes where entry_id = :id").param("id", id).update();
	}

	void insertChange(long entryId, Recorded recorded) {
		Severity severity = recorded.startSeverity();
		jdbc.sql("""
				insert into symptom_changes (entry_id, symptom_id, change, start_severity, note)
				values (:entry, :symptom, :change, :severity, :note)
				""")
			.param("entry", entryId)
			.param("symptom", recorded.symptom().id())
			.param("change", recorded.change().name())
			.param("severity", severity == null ? null : severity.name(), Types.VARCHAR)
			.param("note", recorded.note(), Types.VARCHAR)
			.update();
	}

	void deleteEntry(long id) {
		jdbc.sql("delete from entries where id = :id and type = 'SYMPTOM'").param("id", id).update();
	}

}
