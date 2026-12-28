package app.timeline.habits;

import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import app.timeline.habits.HabitEntry.Answer;
import app.timeline.habits.HabitEntry.Stored;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class HabitRepository {

	private final JdbcClient jdbc;

	HabitRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	List<Habit> findHabits() {
		return jdbc.sql("""
				select id, name, predefined, tracked,
				       exists (select from habit_checks c where c.habit_id = h.id) as recorded
				from habits h
				order by position, lower(name)
				""").query(Habit.class).list();
	}

	/** A new habit is tracked straight away. */
	long insertHabit(String name) {
		return jdbc.sql("insert into habits (name, tracked) values (:name, true) returning id")
			.param("name", name)
			.query(Long.class)
			.single();
	}

	void deleteHabit(long id) {
		jdbc.sql("delete from habits where id = :id and not predefined").param("id", id).update();
	}

	/** Tracks exactly the given habits. */
	void setTracked(List<Long> ids) {
		jdbc.sql("update habits set tracked = (id = any(:ids))").param("ids", ids.toArray(Long[]::new)).update();
	}

	/** Every habit entry, oldest first. */
	List<Stored> findAll() {
		record Row(long entryId, Answer answer) {
		}
		Map<Long, List<Answer>> answers = jdbc
			.sql("""
					select c.entry_id, c.done, c.note, h.id, h.name
					from habit_checks c join habits h on h.id = c.habit_id
					order by h.position, lower(h.name)
					""")
			.query((rs, n) -> new Row(rs.getLong("entry_id"), new Answer(rs.getLong("id"), rs.getString("name"),
					rs.getBoolean("done"), rs.getString("note"))))
			.list()
			.stream()
			.collect(Collectors.groupingBy(Row::entryId, Collectors.mapping(Row::answer, Collectors.toList())));

		return jdbc.sql("select id, occurred_at, note from entries where type = 'HABIT' order by occurred_at")
			.query((rs, n) -> new Stored(rs.getLong("id"),
					rs.getObject("occurred_at", LocalDateTime.class).toLocalDate(), rs.getString("note"),
					answers.getOrDefault(rs.getLong("id"), List.of())))
			.list();
	}

	long insertEntry(LocalDate date, String note) {
		return jdbc.sql("insert into entries (type, occurred_at, note) values ('HABIT', :at, :note) returning id")
			.param("at", date.atStartOfDay())
			.param("note", note, Types.VARCHAR)
			.query(Long.class)
			.single();
	}

	/** Updates the note and clears the answers, ready to be written again. False if there is no such entry. */
	boolean resetEntry(long id, String note) {
		boolean found = jdbc.sql("update entries set note = :note where id = :id and type = 'HABIT'")
			.param("note", note, Types.VARCHAR)
			.param("id", id)
			.update() > 0;
		if (found) {
			jdbc.sql("delete from habit_checks where entry_id = :id").param("id", id).update();
		}
		return found;
	}

	void insertAnswer(long entryId, Answer answer) {
		jdbc.sql("insert into habit_checks (entry_id, habit_id, done, note) values (:entry, :habit, :done, :note)")
			.param("entry", entryId)
			.param("habit", answer.habitId())
			.param("done", answer.done())
			.param("note", answer.note(), Types.VARCHAR)
			.update();
	}

	boolean deleteEntry(long id) {
		return jdbc.sql("delete from entries where id = :id and type = 'HABIT'").param("id", id).update() > 0;
	}

}
