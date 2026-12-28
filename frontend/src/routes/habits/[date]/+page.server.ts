import { error, fail, redirect } from '@sveltejs/kit';
import { isDate } from '#lib/dates.ts';
import {
	ApiError,
	createHabits,
	getHabitEntry,
	getHabits,
	updateHabits
} from '#lib/server/api.ts';
import { localNow } from '#lib/server/now.ts';
import type { Actions, PageServerLoad } from './$types';

export const load: PageServerLoad = async ({ fetch, params }) => {
	const today = localNow().slice(0, 10);
	if (!isDate(params.date)) error(404, 'This is not a date.');
	if (params.date > today) error(404, 'Habits cannot be recorded for a future date.');
	const [entry, habits] = await Promise.all([getHabitEntry(fetch, params.date), getHabits(fetch)]);
	return { date: params.date, today, entry, habits };
};

export const actions: Actions = {
	default: async ({ fetch, params, request }) => {
		const habits = String((await request.formData()).get('habits'));
		let id: number;
		try {
			const entry = await getHabitEntry(fetch, params.date);
			if (entry) {
				await updateHabits(fetch, entry.id, habits);
				id = entry.id;
			} else {
				id = await createHabits(fetch, habits);
			}
		} catch (e) {
			if (e instanceof ApiError) return fail(e.status, { message: e.message });
			throw e;
		}
		redirect(303, `/?entry=${id}`);
	}
};
