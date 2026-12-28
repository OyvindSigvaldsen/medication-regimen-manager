export type Habit = {
	id: number;
	name: string;
	predefined: boolean;
	tracked: boolean;
	recorded: boolean;
};

export type HabitCheck = {
	habitId: number;
	name: string;
	done: boolean;
	/** The answer in the entry before, or null if it was not answered there. */
	doneBefore: boolean | null;
	note: string | null;
};

export type HabitEntry = {
	type: 'HABIT';
	id: number;
	occurredAt: string;
	note: string | null;
	/** The date of the entry before, or null for the first. */
	comparedWith: string | null;
	checks: HabitCheck[];
	done: number;
	plus: number;
	minus: number;
};

export function describeComparison({ done, doneBefore }: HabitCheck): string {
	if (doneBefore === null) return 'not answered last time';
	if (doneBefore === done) return 'no change';
	return doneBefore ? 'was done' : 'was not done';
}

/** The lines of an entry's label on the timeline. The first entry has nothing to compare with. */
export function habitLabel(entry: HabitEntry): string[] {
	const total = `HAB ${entry.done}/${entry.checks.length}`;
	if (entry.comparedWith === null) return [total];
	if (entry.plus === 0 && entry.minus === 0) return [total, 'No change'];
	return [`${total} +${entry.plus} −${entry.minus}`];
}
