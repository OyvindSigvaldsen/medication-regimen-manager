import { fail, redirect } from '@sveltejs/kit';
import { ApiError, createRegimen, getMeds, getRegimenAt } from '#lib/server/api.ts';
import { localNow } from '#lib/server/now.ts';
import type { Actions, PageServerLoad } from './$types';

export const load: PageServerLoad = async ({ fetch }) => {
	const now = localNow();
	const [intakes, meds] = await Promise.all([getRegimenAt(fetch, now), getMeds(fetch)]);
	return { now, intakes, meds };
};

export const actions: Actions = {
	default: async ({ fetch, request }) => {
		const regimen = String((await request.formData()).get('regimen'));
		let id: number;
		try {
			id = await createRegimen(fetch, regimen);
		} catch (e) {
			if (e instanceof ApiError) return fail(e.status, { message: e.message });
			throw e;
		}
		redirect(303, `/?entry=${id}`);
	}
};
