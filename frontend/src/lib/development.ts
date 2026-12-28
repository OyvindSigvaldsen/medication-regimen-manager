/** One day on the development graph. Up is better. */
export type DevelopmentPoint = {
	date: string;
	/** The running total after this day. */
	total: number;
	/** The points from the symptom entry, or null on a day without one. */
	symptoms: number | null;
	/** The points from the habit entry, or null on a day without one. */
	habits: number | null;
};

export const isRecorded = (point: DevelopmentPoint) =>
	point.symptoms !== null || point.habits !== null;

export const signed = (points: number) =>
	points > 0 ? `+${points}` : points < 0 ? `−${-points}` : '0';

export function describeMove({ symptoms, habits }: DevelopmentPoint): string {
	const moved = (symptoms ?? 0) + (habits ?? 0);
	if (moved === 0) return 'The line stays where it was';
	return moved > 0 ? `The line moves up by ${moved}` : `The line moves down by ${-moved}`;
}

/** What a day added, one line for each kind of entry. */
export function dayLines(point: DevelopmentPoint): { value: string; label: string }[] {
	const lines = [];
	if (point.symptoms !== null) lines.push({ value: signed(point.symptoms), label: 'symptoms' });
	if (point.habits !== null) lines.push({ value: signed(point.habits), label: 'habits' });
	return lines;
}
