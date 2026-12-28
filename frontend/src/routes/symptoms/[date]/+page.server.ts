import { error, fail, redirect } from '@sveltejs/kit';
import { isDate } from '#lib/dates.ts';
import {
	ApiError,
	createSymptoms,
	getSymptomForm,
	getSymptomGroups,
	updateSymptoms
} from '#lib/server/api.ts';
import { localNow } from '#lib/server/now.ts';
import type { Actions, PageServerLoad } from './$types';

export const load: PageServerLoad = async ({ fetch, params }) => {
	const today = localNow().slice(0, 10);
	if (!isDate(params.date)) error(404, 'This is not a date.');
	if (params.date > today) error(404, 'Symptoms cannot be recorded for a future date.');
	const [symptoms, groups] = await Promise.all([
		getSymptomForm(fetch, params.date),
		getSymptomGroups(fetch)
	]);
	return { date: params.date, today, symptoms, groups };
};

export const actions: Actions = {
	default: async ({ fetch, params, request }) => {
		const symptoms = String((await request.formData()).get('symptoms'));
		let id: number;
		try {
			const { entry } = await getSymptomForm(fetch, params.date);
			if (entry) {
				await updateSymptoms(fetch, entry.id, symptoms);
				id = entry.id;
			} else {
				id = await createSymptoms(fetch, symptoms);
			}
		} catch (e) {
			if (e instanceof ApiError) return fail(e.status, { message: e.message });
			throw e;
		}
		redirect(303, `/?entry=${id}`);
	}
};
