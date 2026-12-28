/** The current local time as "2026-03-04T09:00", in the time zone given by TZ. */
export function localNow(): string {
	const now = new Date();
	return new Date(now.getTime() - now.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}
