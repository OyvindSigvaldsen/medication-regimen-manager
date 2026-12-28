package app.timeline.symptoms;

import static app.timeline.Text.blankToNull;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import app.timeline.InvalidEntryException;
import app.timeline.symptoms.SymptomGroup.Symptom;
import app.timeline.symptoms.SymptomHistory.OrderException;
import app.timeline.symptoms.SymptomHistory.Recorded;
import app.timeline.symptoms.SymptomHistory.Stored;
import app.timeline.symptoms.SymptomRequest.ChangeRequest;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class SymptomService {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

	private static final int MAX_NAME = 100;

	private final SymptomRepository symptoms;

	SymptomService(SymptomRepository symptoms) {
		this.symptoms = symptoms;
	}

	@Transactional(readOnly = true)
	public List<SymptomGroup> groups() {
		return symptoms.findGroups();
	}

	@Transactional(readOnly = true)
	public List<SymptomEntry> entries() {
		return entries(symptoms.findAll());
	}

	/** How much each symptom entry moves the development graph, by date. */
	@Transactional(readOnly = true)
	public Map<LocalDate, Integer> points() {
		List<Stored> stored = symptoms.findAll();
		List<Integer> points = SymptomHistory.replay(stored).points();
		var byDate = new HashMap<LocalDate, Integer>();
		for (int i = 0; i < stored.size(); i++) {
			byDate.put(stored.get(i).date(), points.get(i));
		}
		return byDate;
	}

	/** The symptoms still active after the entry for the given date, if it has one. */
	@Transactional(readOnly = true)
	public List<SymptomState> activeOn(LocalDate date) {
		return statesBefore(date.plusDays(1)).stream().filter(SymptomState::active).toList();
	}

	@Transactional(readOnly = true)
	public SymptomForm form(LocalDate date) {
		SymptomEntry entry = entries().stream()
			.filter(e -> e.occurredAt().toLocalDate().equals(date))
			.findFirst()
			.orElse(null);
		boolean first = symptoms.findAll().stream().noneMatch(e -> e.date().isBefore(date));
		return new SymptomForm(entry, first, statesBefore(date));
	}

	public long create(SymptomRequest request) {
		List<Stored> entries = symptoms.findAll();
		if (request.date() == null) {
			throw new InvalidEntryException("Enter a date.");
		}
		if (request.date().isAfter(LocalDate.now())) {
			throw new InvalidEntryException("The date cannot be in the future.");
		}
		if (entries.stream().anyMatch(e -> e.date().equals(request.date()))) {
			throw new InvalidEntryException(
					"There is already a symptom entry for " + DATE.format(request.date()) + ". Edit that one instead.");
		}
		List<Recorded> changes = resolve(request.changes());
		checkOrder(entries, new Stored(null, request.date(), null, changes), request.date());
		long id = symptoms.insertEntry(request.date(), blankToNull(request.note()));
		changes.forEach(change -> symptoms.insertChange(id, change));
		return id;
	}

	/** An entry keeps its date, so the date in the request is not used. */
	public void update(long id, SymptomRequest request) {
		var others = new ArrayList<>(symptoms.findAll());
		Stored old = remove(others, id);
		List<Recorded> changes = resolve(request.changes());
		checkOrder(others, new Stored(id, old.date(), null, changes), old.date());
		symptoms.resetEntry(id, blankToNull(request.note()));
		changes.forEach(change -> symptoms.insertChange(id, change));
	}

	public void delete(long id) {
		var others = new ArrayList<>(symptoms.findAll());
		Stored old = remove(others, id);
		checkOrder(others, null, old.date());
		symptoms.deleteEntry(id);
	}

	public Symptom addOwn(long groupId, String typedName) {
		String name = blankToNull(typedName);
		if (name == null) {
			throw new InvalidEntryException("Enter a name for the symptom.");
		}
		if (name.length() > MAX_NAME) {
			throw new InvalidEntryException("The name can have at most " + MAX_NAME + " characters.");
		}
		SymptomGroup group = symptoms.findGroups()
			.stream()
			.filter(g -> g.id() == groupId)
			.findFirst()
			.orElseThrow(() -> new InvalidEntryException("Choose a group for the symptom."));
		group.symptoms().stream().filter(s -> s.name().equalsIgnoreCase(name)).findFirst().ifPresent(same -> {
			throw new InvalidEntryException(group.name() + " already has “" + same.name() + "”.");
		});
		return new Symptom(symptoms.insertSymptom(groupId, name), name, false, false);
	}

	public void deleteOwn(long id) {
		Symptom symptom = symptoms.findGroups()
			.stream()
			.flatMap(g -> g.symptoms().stream())
			.filter(s -> s.id() == id)
			.findFirst()
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This symptom no longer exists."));
		if (symptom.predefined()) {
			throw new InvalidEntryException("“" + symptom.name() + "” comes from the config file and cannot be deleted here.");
		}
		if (symptom.recorded()) {
			throw new InvalidEntryException(
					"“" + symptom.name() + "” is used in an entry and cannot be deleted. Stop tracking it instead.");
		}
		symptoms.deleteSymptom(id);
	}

	private static List<SymptomEntry> entries(List<Stored> stored) {
		List<List<SymptomChange>> changes = SymptomHistory.replay(stored).changes();
		var entries = new ArrayList<SymptomEntry>();
		for (int i = 0; i < stored.size(); i++) {
			Stored entry = stored.get(i);
			entries.add(new SymptomEntry("SYMPTOM", entry.id(), entry.date().atStartOfDay(), entry.note(),
					changes.get(i), SymptomEntry.count(changes.get(i))));
		}
		return entries;
	}

	/** Every symptom recorded before the date, in the order of the groups and their symptoms. */
	private List<SymptomState> statesBefore(LocalDate date) {
		var states = SymptomHistory
			.replay(symptoms.findAll().stream().filter(e -> e.date().isBefore(date)).toList())
			.states();
		return symptoms.findGroups()
			.stream()
			.flatMap(g -> g.symptoms().stream())
			.filter(s -> states.containsKey(s.id()))
			.map(s -> states.get(s.id()))
			.toList();
	}

	private List<Recorded> resolve(List<ChangeRequest> rows) {
		if (rows.isEmpty()) {
			throw new InvalidEntryException("Answer or start tracking at least one symptom.");
		}
		List<SymptomGroup> groups = symptoms.findGroups();
		var seen = new HashSet<Long>();
		var changes = new ArrayList<Recorded>();
		for (ChangeRequest row : rows) {
			SymptomRef symptom = find(groups, row.symptomId());
			if (row.change() == null) {
				throw new InvalidEntryException("Choose what changed for " + symptom.name() + ".");
			}
			if (!seen.add(symptom.id())) {
				throw new InvalidEntryException(symptom.name() + " is listed twice.");
			}
			boolean starts = row.change().starts();
			if (starts && (row.startSeverity() == null || row.startSeverity() == Severity.REMISSION)) {
				throw new InvalidEntryException("Choose how severe " + symptom.name() + " is now.");
			}
			changes.add(new Recorded(symptom, row.change(), starts ? row.startSeverity() : null,
					blankToNull(row.note())));
		}
		return changes;
	}

	private static SymptomRef find(List<SymptomGroup> groups, Long symptomId) {
		for (SymptomGroup group : groups) {
			for (Symptom symptom : group.symptoms()) {
				if (symptomId != null && symptom.id() == symptomId) {
					return new SymptomRef(symptom.id(), symptom.name(), group.name(), group.shortName());
				}
			}
		}
		throw new InvalidEntryException("One of the symptoms no longer exists. Reload the page and try again.");
	}

	/**
	 * Replays everything as it would be after saving, and refuses if that breaks an entry.
	 *
	 * @param saved the new or edited entry, or null when one is deleted
	 */
	private static void checkOrder(List<Stored> others, Stored saved, LocalDate savedDate) {
		var entries = new ArrayList<>(others);
		if (saved != null) {
			entries.add(saved);
		}
		entries.sort(Comparator.comparing(Stored::date));
		try {
			SymptomHistory.replay(entries);
		}
		catch (OrderException e) {
			String name = e.symptom.name();
			if (e.date.equals(savedDate)) {
				throw new InvalidEntryException(e.alreadyTracked ? name + " is already being tracked on this date."
						: name + " is not being tracked on this date.");
			}
			throw new InvalidEntryException("This does not fit with the symptom entry for " + DATE.format(e.date)
					+ (e.alreadyTracked ? ", which starts tracking " + name + ". It would already be tracked by then."
							: ", which has a change for " + name + ". It would no longer be tracked by then."));
		}
	}

	private static Stored remove(List<Stored> entries, long id) {
		Stored entry = entries.stream()
			.filter(e -> e.id() == id)
			.findFirst()
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This entry no longer exists."));
		entries.remove(entry);
		return entry;
	}

}
