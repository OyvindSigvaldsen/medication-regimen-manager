import { json } from '@sveltejs/kit';
import { addOwnSymptom, deleteOwnSymptom } from '#lib/server/api.ts';
import { refusal } from '#lib/server/refusal.ts';
import type { RequestHandler } from './$types';

/** Adds a symptom of the user's own from the form. */
export const POST: RequestHandler = async ({ fetch, request }) => {
	try {
		return json(await addOwnSymptom(fetch, await request.text()), { status: 201 });
	} catch (e) {
		return refusal(e);
	}
};

export const DELETE: RequestHandler = async ({ fetch, url }) => {
	try {
		await deleteOwnSymptom(fetch, Number(url.searchParams.get('id')));
		return new Response(null, { status: 204 });
	} catch (e) {
		return refusal(e);
	}
};
