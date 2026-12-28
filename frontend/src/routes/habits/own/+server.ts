import { json } from '@sveltejs/kit';
import { addOwnHabit, deleteOwnHabit } from '#lib/server/api.ts';
import { refusal } from '#lib/server/refusal.ts';
import type { RequestHandler } from './$types';

/** Adds a habit of the user's own from the form. */
export const POST: RequestHandler = async ({ fetch, request }) => {
	try {
		return json(await addOwnHabit(fetch, await request.text()), { status: 201 });
	} catch (e) {
		return refusal(e);
	}
};

export const DELETE: RequestHandler = async ({ fetch, url }) => {
	try {
		await deleteOwnHabit(fetch, Number(url.searchParams.get('id')));
		return new Response(null, { status: 204 });
	} catch (e) {
		return refusal(e);
	}
};
