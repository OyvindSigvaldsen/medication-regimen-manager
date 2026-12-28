import { fail, redirect } from '@sveltejs/kit';
import { dateOf } from '#lib/dates.ts';
import {
	ApiError,
	deleteHabits,
	deleteRegimen,
	deleteSymptoms,
	getActiveSymptoms,
	getDevelopment,
	getHabits,
	getMeds,
	getRegimenAt,
	getSymptomForm,
	getSymptomGroups,
	getTimeline,
	updateHabits,
	updateRegimen,
	updateSymptoms
} from '#lib/server/api.ts';
import { localNow } from '#lib/server/now.ts';
import type { Actions, PageServerLoad } from './$types';

export const load: PageServerLoad = async ({ fetch, url }) => {
	const now = localNow();
	const today = dateOf(now);
	const [entries, development, meds, regimen, active] = await Promise.all([
		getTimeline(fetch),
		getDevelopment(fetch),
		getMeds(fetch),
		getRegimenAt(fetch, now),
		getActiveSymptoms(fetch, today)
	]);

	const id = url.searchParams.has('edit') ? url.searchParams.get('entry') : null;
	const editing = entries.find((entry) => String(entry.id) === id);
	const habits = editing?.type === 'HABIT' ? await getHabits(fetch) : null;
	let symptoms = null;
	if (editing?.type === 'SYMPTOM') {
		const [data, groups] = await Promise.all([
			getSymptomForm(fetch, dateOf(editing.occurredAt)),
			getSymptomGroups(fetch)
		]);
		symptoms = { data, groups };
	}
	// What the form in the panel needs, when a symptom or habit entry is being edited.
	return { today, entries, development, meds, regimen, active, edit: { symptoms, habits } };
};

/** Runs the change and goes to the given address, or shows in the panel why it was refused. */
async function change(url: URL, run: (id: number) => Promise<void>, next: (id: number) => string) {
	const id = Number(url.searchParams.get('entry'));
	try {
		await run(id);
	} catch (e) {
		if (e instanceof ApiError) return fail(e.status, { entryId: id, message: e.message });
		throw e;
	}
	redirect(303, next(id));
}

const toEntry = (id: number) => `/?entry=${id}`;
const toTimeline = () => '/';

export const actions: Actions = {
	update: async ({ fetch, request, url }) => {
		const regimen = String((await request.formData()).get('regimen'));
		return change(url, (id) => updateRegimen(fetch, id, regimen), toEntry);
	},

	delete: ({ fetch, url }) => change(url, (id) => deleteRegimen(fetch, id), toTimeline),

	updateSymptoms: async ({ fetch, request, url }) => {
		const symptoms = String((await request.formData()).get('symptoms'));
		return change(url, (id) => updateSymptoms(fetch, id, symptoms), toEntry);
	},

	deleteSymptoms: ({ fetch, url }) => change(url, (id) => deleteSymptoms(fetch, id), toTimeline),

	updateHabits: async ({ fetch, request, url }) => {
		const habits = String((await request.formData()).get('habits'));
		return change(url, (id) => updateHabits(fetch, id, habits), toEntry);
	},

	deleteHabits: ({ fetch, url }) => change(url, (id) => deleteHabits(fetch, id), toTimeline)
};
