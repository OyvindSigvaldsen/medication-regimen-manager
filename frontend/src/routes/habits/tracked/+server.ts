import { trackHabits } from '#lib/server/api.ts';
import { refusal } from '#lib/server/refusal.ts';
import type { RequestHandler } from './$types';

/** Saves which habits are ticked in the form. */
export const PUT: RequestHandler = async ({ fetch, request }) => {
	try {
		await trackHabits(fetch, await request.text());
		return new Response(null, { status: 204 });
	} catch (e) {
		return refusal(e);
	}
};
