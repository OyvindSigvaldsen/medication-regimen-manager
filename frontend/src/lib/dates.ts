// Dates and times are the user's own local ones, written as "2026-03-04" and "2026-03-04T09:00".
// They are only ever formatted, so they are treated as UTC to keep time zones out of it.

const format = (options: Intl.DateTimeFormatOptions) =>
	new Intl.DateTimeFormat('en-GB', { ...options, timeZone: 'UTC' });

const short = format({ day: '2-digit', month: 'short' });
const long = format({ day: '2-digit', month: 'short', year: 'numeric' });

export const shortDate = (date: string) => short.format(new Date(`${date}T00:00Z`));
export const longDate = (date: string) => long.format(new Date(`${date}T00:00Z`));

export const dateOf = (dateTime: string) => dateTime.slice(0, 10);
export const timeOf = (dateTime: string) => dateTime.slice(11, 16);

/** Whether the text is a real date written as "2026-03-04". */
export function isDate(text: string): boolean {
	const date = new Date(`${text}T00:00Z`);
	return !Number.isNaN(date.getTime()) && date.toISOString().slice(0, 10) === text;
}

/** Every date from the first to the last, both included. */
export function daysBetween(first: string, last: string): string[] {
	const days: string[] = [];
	const day = new Date(`${first}T00:00Z`);
	const end = new Date(`${last}T00:00Z`);
	while (day <= end) {
		days.push(day.toISOString().slice(0, 10));
		day.setUTCDate(day.getUTCDate() + 1);
	}
	return days;
}
