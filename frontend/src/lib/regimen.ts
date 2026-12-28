export type Med = { id: number | null; name: string; unit: string };
export type Intake = { med: Med; clock: string; dose: number };

export type Change = {
	type:
		| 'STARTED'
		| 'STOPPED'
		| 'DOSE_CHANGED'
		| 'TIME_CHANGED'
		| 'INTAKE_ADDED'
		| 'INTAKE_REMOVED';
	med: Med;
	before: Intake[];
	after: Intake[];
	clockBefore: string | null;
	clockAfter: string | null;
};

export type Count = { plus: number; minus: number };
export type Counts = { meds: Count; dose: Count; timing: Count };
export type Diff = { changes: Change[]; counts: Counts };

/** Points to a change by medication and clock times. */
export type ChangeNote = {
	medName: string;
	clockBefore: string | null;
	clockAfter: string | null;
	note: string;
};

export type RegimenEntry = Diff & {
	type: 'REGIMEN';
	id: number;
	occurredAt: string;
	note: string | null;
	first: boolean;
	intakes: Intake[];
	notes: ChangeNote[];
};

const amount = (intake: Intake) => `${intake.dose} ${intake.med.unit}`;
const intakeText = (intake: Intake) => `${amount(intake)} at ${intake.clock}`;
const list = (intakes: Intake[]) => intakes.map(intakeText).join(' and ');

export function describeChange({ type, before, after }: Change): string {
	switch (type) {
		case 'STARTED':
			return `started, ${list(after)}`;
		case 'STOPPED':
			return `stopped, was ${list(before)}`;
		case 'DOSE_CHANGED':
			return `dose at ${after[0].clock}: ${amount(before[0])} → ${amount(after[0])}`;
		case 'TIME_CHANGED': {
			const time = `time ${before[0].clock} → ${after[0].clock}`;
			return before[0].dose === after[0].dose
				? time
				: `${time}, dose ${amount(before[0])} → ${amount(after[0])}`;
		}
		case 'INTAKE_ADDED':
			return `intake added, ${list(after)}`;
		case 'INTAKE_REMOVED':
			return `intake removed, was ${list(before)}`;
	}
}

/** The same key for a change and for the note that points to it. */
export const changeKey = (medName: string, clockBefore: string | null, clockAfter: string | null) =>
	`${medName.toLowerCase()}|${clockBefore ?? ''}|${clockAfter ?? ''}`;

export const keyOfChange = (change: Change) =>
	changeKey(change.med.name, change.clockBefore, change.clockAfter);

export const keyOfNote = (note: ChangeNote) =>
	changeKey(note.medName, note.clockBefore, note.clockAfter);

/** The lines of an entry's label on the timeline. Dimensions without changes are left out. */
export function labelLines(entry: RegimenEntry): string[] {
	if (entry.first) {
		const meds = new Set(entry.intakes.map((intake) => intake.med.id)).size;
		return ['First regimen', `${meds} ${meds === 1 ? 'med' : 'meds'}`];
	}
	const lines = [
		['Meds', entry.counts.meds] as const,
		['Dose', entry.counts.dose] as const,
		['Timing', entry.counts.timing] as const
	]
		.filter(([, count]) => count.plus > 0 || count.minus > 0)
		.map(([name, count]) => `${name} +${count.plus} −${count.minus}`);
	return lines.length > 0 ? lines : ['No change'];
}
