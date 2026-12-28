import { json } from '@sveltejs/kit';
import { ApiError, previewRegimen } from '#lib/server/api.ts';
import type { RequestHandler } from './$types';

/** The diff for the regimen in the form, before it is saved. */
export const POST: RequestHandler = async ({ fetch, request, url }) => {
	try {
		const entryId = url.searchParams.get('entryId');
		return json(await previewRegimen(fetch, await request.text(), entryId));
	} catch (e) {
		if (e instanceof ApiError) return json({ message: e.message }, { status: e.status });
		throw e;
	}
};
