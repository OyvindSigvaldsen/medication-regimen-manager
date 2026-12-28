import { json } from '@sveltejs/kit';
import { ApiError, getRegimenAt } from '#lib/server/api.ts';
import type { RequestHandler } from './$types';

/** The regimen that applied at a date and time, for backdated changes to start from. */
export const GET: RequestHandler = async ({ fetch, url }) => {
	try {
		return json(await getRegimenAt(fetch, url.searchParams.get('at') ?? ''));
	} catch (e) {
		if (e instanceof ApiError) return json({ message: e.message }, { status: e.status });
		throw e;
	}
};
