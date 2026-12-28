import { shortDate } from './dates.ts';

export type Severity = 'REMISSION' | 'MILD' | 'MODERATE' | 'SEVERE';
export type StartSeverity = Exclude<Severity, 'REMISSION'>;

export type Step =
	| 'SEVERELY_WORSE'
	| 'NOTICEABLY_WORSE'
	| 'SLIGHTLY_WORSE'
	| 'NO_CHANGE'
	| 'SLIGHTLY_BETTER'
	| 'NOTICEABLY_BETTER'
	| 'REMISSION';
export type Change = Step | 'STARTED_NEW' | 'STARTED_EXISTING' | 'STOPPED';

export type SymptomRef = { id: number; name: string; group: string; groupShortName: string };

export type SymptomChange = {
	symptom: SymptomRef;
	change: Change;
	returned: boolean;
	before: Severity | null;
	after: Severity | null;
	note: string | null;
};

export type GroupCount = {
	group: string;
	plus: number;
	minus: number;
	started: number;
	stopped: number;
};

export type SymptomEntry = {
	type: 'SYMPTOM';
	id: number;
	occurredAt: string;
	note: string | null;
	changes: SymptomChange[];
	counts: GroupCount[];
};

/** Where a symptom stands after its latest change. */
export type SymptomState = {
	symptom: SymptomRef;
	active: boolean;
	severity: Severity;
	lastChange: Change;
	lastDate: string;
};

export type Symptom = { id: number; name: string; predefined: boolean; recorded: boolean };
export type SymptomGroup = { id: number; name: string; shortName: string; symptoms: Symptom[] };

/** What the form for a date starts from. */
export type SymptomFormData = {
	entry: SymptomEntry | null;
	/** Whether no earlier date has a symptom entry. */
	first: boolean;
	before: SymptomState[];
};

/** The change scale. Up means worse. */
export const steps: { value: Step; icon: string; label: string }[] = [
	{ value: 'SEVERELY_WORSE', icon: '⇈', label: 'Severe worsening' },
	{ value: 'NOTICEABLY_WORSE', icon: '↑', label: 'Noticeable worsening' },
	{ value: 'SLIGHTLY_WORSE', icon: '↗', label: 'Slight worsening' },
	{ value: 'NO_CHANGE', icon: '–', label: 'No change' },
	{ value: 'SLIGHTLY_BETTER', icon: '↘', label: 'Slight improvement' },
	{ value: 'NOTICEABLY_BETTER', icon: '↓', label: 'Noticeable improvement' },
	{ value: 'REMISSION', icon: '✓', label: 'Complete remission' }
];

export const severityNames: Record<Severity, string> = {
	REMISSION: 'In remission',
	MILD: 'Mild',
	MODERATE: 'Moderate',
	SEVERE: 'Severe'
};

export const startSeverities: StartSeverity[] = ['MILD', 'MODERATE', 'SEVERE'];

export function describeStep(
	change: Change,
	returned = false
): { icon: string; label: string } {
	switch (change) {
		case 'STARTED_NEW':
			return { icon: '+', label: returned ? 'Returned' : 'New symptom' };
		case 'STARTED_EXISTING':
			return { icon: '•', label: 'Started tracking, already had it' };
		case 'STOPPED':
			return { icon: '×', label: 'Stopped tracking' };
		default:
			return steps.find((step) => step.value === change)!;
	}
}

export const latestChange = ({ lastChange, lastDate }: SymptomState) =>
	`${lastChange === 'STARTED_EXISTING' ? 'Started tracking' : describeStep(lastChange).label}, ${shortDate(lastDate)}`;

/** Splits a list that is already in group order into its groups. */
export const byGroup = <T extends { symptom: SymptomRef }>(items: T[]): [string, T[]][] => [
	...Map.groupBy(items, (item) => item.symptom.group)
];

export type SymptomLabelLine =
	| { group: string; plus: number; minus: number }
	| { group: string; text: string };

/** The lines of an entry's label on the timeline, one for each group with something to count. */
export function symptomLabel(entry: SymptomEntry): SymptomLabelLine[] {
	return entry.counts.map(({ group, plus, minus, started, stopped }) => {
		if (plus > 0 || minus > 0) return { group, plus, minus };
		return { group, text: started > 0 ? `${started} started` : `${stopped} stopped` };
	});
}

export const symptomLabelText = (entry: SymptomEntry) =>
	symptomLabel(entry)
		.map((line) =>
			'text' in line ? `${line.group} ${line.text}` : `${line.group} +${line.plus} −${line.minus}`
		)
		.join(', ') || 'No change';
