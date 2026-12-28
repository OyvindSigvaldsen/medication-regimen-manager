package app.timeline.regimen;

import static app.timeline.Text.blankToNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import app.timeline.InvalidEntryException;
import app.timeline.regimen.RegimenRepository.Stored;
import app.timeline.regimen.RegimenRequest.IntakeRequest;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class RegimenService {

	private static final BigDecimal MAX_DOSE = new BigDecimal("1000000");

	private final RegimenRepository regimens;

	RegimenService(RegimenRepository regimens) {
		this.regimens = regimens;
	}

	@Transactional(readOnly = true)
	public List<RegimenEntry> entries() {
		var entries = new ArrayList<RegimenEntry>();
		List<Intake> previous = List.of();
		for (Stored entry : regimens.findAll()) {
			RegimenDiff diff = RegimenDiff.between(previous, entry.intakes());
			entries.add(new RegimenEntry("REGIMEN", entry.id(), entry.occurredAt(), entry.note(), entries.isEmpty(),
					entry.intakes(), diff.changes(), diff.counts(), entry.notes()));
			previous = entry.intakes();
		}
		return entries;
	}

	@Transactional(readOnly = true)
	public List<Med> meds() {
		return regimens.findMeds();
	}

	/** The regimen that applied at the given time. Empty if there was none. */
	@Transactional(readOnly = true)
	public List<Intake> regimenAt(LocalDateTime at) {
		return regimenBefore(at, null);
	}

	/** @param entryId the entry being edited, or null for a new one */
	@Transactional(readOnly = true)
	public RegimenDiff preview(RegimenRequest request, Long entryId) {
		return diff(request, entryId, resolve(request.intakes()));
	}

	public long create(RegimenRequest request) {
		List<Intake> intakes = validate(request, null);
		long id = regimens.insertEntry(minutes(request.occurredAt()), blankToNull(request.note()));
		saveContents(id, intakes, request.notes());
		return id;
	}

	public void update(long id, RegimenRequest request) {
		if (regimens.findAll().stream().noneMatch(e -> e.id() == id)) {
			throw notFound();
		}
		List<Intake> intakes = validate(request, id);
		regimens.resetEntry(id, minutes(request.occurredAt()), blankToNull(request.note()));
		saveContents(id, intakes, request.notes());
	}

	public void delete(long id) {
		if (!regimens.delete(id)) {
			throw notFound();
		}
	}

	private List<Intake> validate(RegimenRequest request, Long entryId) {
		List<Intake> intakes = resolve(request.intakes());
		RegimenDiff diff = diff(request, entryId, intakes);
		if (request.occurredAt().isAfter(LocalDateTime.now().plusMinutes(1))) {
			throw new InvalidEntryException("The date and time cannot be in the future.");
		}
		if (diff.changes().isEmpty()) {
			throw new InvalidEntryException("Nothing has changed from the regimen before this one.");
		}
		return intakes;
	}

	private RegimenDiff diff(RegimenRequest request, Long entryId, List<Intake> intakes) {
		if (request.occurredAt() == null) {
			throw new InvalidEntryException("Enter a date and time.");
		}
		return RegimenDiff.between(regimenBefore(minutes(request.occurredAt()), entryId), intakes);
	}

	/**
	 * Entries at the same moment are ordered by id. A new entry gets the highest id, so
	 * everything at that moment comes before it.
	 */
	private List<Intake> regimenBefore(LocalDateTime at, Long entryId) {
		List<Intake> before = List.of();
		for (Stored entry : regimens.findAll()) {
			boolean earlier = entry.occurredAt().isBefore(at)
					|| entry.occurredAt().isEqual(at) && (entryId == null || entry.id() < entryId);
			if (earlier && !Objects.equals(entry.id(), entryId)) {
				before = entry.intakes();
			}
		}
		return before;
	}

	/** Finds the medications in the store and checks each row. New medications have no id yet. */
	private List<Intake> resolve(List<IntakeRequest> rows) {
		Map<Long, Med> byId = new HashMap<>();
		Map<String, Med> byName = new HashMap<>();
		for (Med med : regimens.findMeds()) {
			byId.put(med.id(), med);
			byName.put(med.key(), med);
		}

		var intakes = new ArrayList<Intake>();
		var seen = new HashSet<String>();
		for (IntakeRequest row : rows) {
			Med med = row.medId() != null ? byId.get(row.medId()) : findOrDefine(row, byName);
			if (med == null) {
				throw new InvalidEntryException("Choose a medication for every row.");
			}
			if (row.clock() == null) {
				throw new InvalidEntryException("Enter a time for " + med.name() + ".");
			}
			if (row.dose() == null || row.dose().signum() <= 0) {
				throw new InvalidEntryException("The dose of " + med.name() + " must be greater than 0.");
			}
			if (row.dose().compareTo(MAX_DOSE) > 0 || row.dose().stripTrailingZeros().scale() > 6) {
				throw new InvalidEntryException("The dose of " + med.name() + " is not a usable number.");
			}
			var clock = row.clock().truncatedTo(ChronoUnit.MINUTES);
			if (!seen.add(med.key() + "|" + clock)) {
				throw new InvalidEntryException(med.name() + " is listed twice at " + clock + ".");
			}
			intakes.add(new Intake(med, clock, row.dose()));
		}
		intakes.sort(Intake.BY_TIME);
		return intakes;
	}

	private static Med findOrDefine(IntakeRequest row, Map<String, Med> byName) {
		String name = blankToNull(row.name());
		String unit = blankToNull(row.unit());
		if (name == null) {
			return null;
		}
		if (unit == null) {
			throw new InvalidEntryException("Enter a unit for " + name + ", such as mg.");
		}
		var typed = new Med(null, name, unit);
		Med known = byName.putIfAbsent(typed.key(), typed);
		if (known != null && !known.unit().equalsIgnoreCase(unit)) {
			throw new InvalidEntryException(known.name() + " is measured in " + known.unit() + ", not " + unit + ".");
		}
		return known != null ? known : typed;
	}

	private void saveContents(long entryId, List<Intake> intakes, List<ChangeNote> notes) {
		Map<String, Long> medIds = new HashMap<>();
		regimens.findMeds().forEach(med -> medIds.put(med.key(), med.id()));
		for (Intake intake : intakes) {
			long medId = medIds.computeIfAbsent(intake.med().key(),
					key -> regimens.insertMed(intake.med().name(), intake.med().unit()));
			regimens.insertIntake(entryId, medId, intake.clock(), intake.dose());
		}
		for (ChangeNote note : notes) {
			String text = blankToNull(note.note());
			String medName = blankToNull(note.medName());
			Long medId = medName == null ? null : medIds.get(new Med(null, medName, "").key());
			// A note on a medication that was typed in and removed again has nothing to belong to.
			if (text != null && medId != null) {
				regimens.insertNote(entryId, medId,
						new ChangeNote(medName, note.clockBefore(), note.clockAfter(), text));
			}
		}
	}

	private static LocalDateTime minutes(LocalDateTime at) {
		return at.truncatedTo(ChronoUnit.MINUTES);
	}

	private static ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "This entry no longer exists.");
	}

}
