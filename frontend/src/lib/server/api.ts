import { BACKEND_URL } from '$app/env/private';
import type { DevelopmentPoint } from '#lib/development.ts';
import type { TimelineEntry } from '#lib/entries.ts';
import type { Habit, HabitEntry } from '#lib/habits.ts';
import type { Diff, Intake, Med } from '#lib/regimen.ts';
import type { Symptom, SymptomFormData, SymptomGroup, SymptomState } from '#lib/symptoms.ts';

type Fetch = typeof globalThis.fetch;

/** A request the backend refused. The message can be shown to the user. */
export class ApiError extends Error {
	constructor(
		readonly status: number,
		message: string
	) {
		super(message);
	}
}

async function send(fetch: Fetch, method: string, path: string, body?: string): Promise<Response> {
	const response = await fetch(`${BACKEND_URL}${path}`, {
		method,
		body,
		headers: body === undefined ? {} : { 'content-type': 'application/json' }
	});
	if (response.ok) return response;

	const problem = await response.json().catch(() => null);
	if (response.status === 422 || response.status === 404) {
		throw new ApiError(response.status, problem?.detail ?? 'This could not be saved.');
	}
	if (response.status === 400) {
		throw new ApiError(400, 'Something in the form could not be read. Check the values.');
	}
	throw new Error(`${method} ${path} failed with status ${response.status}`);
}

const get = async <T>(fetch: Fetch, path: string): Promise<T> =>
	(await send(fetch, 'GET', path)).json();

export const getTimeline = (fetch: Fetch) => get<TimelineEntry[]>(fetch, '/api/timeline');
export const getDevelopment = (fetch: Fetch) =>
	get<DevelopmentPoint[]>(fetch, '/api/development');
export const getMeds = (fetch: Fetch) => get<Med[]>(fetch, '/api/meds');
export const getRegimenAt = (fetch: Fetch, at: string) =>
	get<Intake[]>(fetch, `/api/regimen?at=${encodeURIComponent(at)}`);

export async function previewRegimen(
	fetch: Fetch,
	regimen: string,
	entryId: string | null
): Promise<Diff> {
	const query = entryId ? `?entryId=${encodeURIComponent(entryId)}` : '';
	return (await send(fetch, 'POST', `/api/regimen-entries/preview${query}`, regimen)).json();
}

export async function createRegimen(fetch: Fetch, regimen: string): Promise<number> {
	const created = await (await send(fetch, 'POST', '/api/regimen-entries', regimen)).json();
	return created.id;
}

export async function updateRegimen(fetch: Fetch, id: number, regimen: string): Promise<void> {
	await send(fetch, 'PUT', `/api/regimen-entries/${id}`, regimen);
}

export async function deleteRegimen(fetch: Fetch, id: number): Promise<void> {
	await send(fetch, 'DELETE', `/api/regimen-entries/${id}`);
}

export const getSymptomGroups = (fetch: Fetch) => get<SymptomGroup[]>(fetch, '/api/symptom-groups');
export const getActiveSymptoms = (fetch: Fetch, date: string) =>
	get<SymptomState[]>(fetch, `/api/active-symptoms?date=${encodeURIComponent(date)}`);
export const getSymptomForm = (fetch: Fetch, date: string) =>
	get<SymptomFormData>(fetch, `/api/symptom-entries?date=${encodeURIComponent(date)}`);

export async function createSymptoms(fetch: Fetch, symptoms: string): Promise<number> {
	const created = await (await send(fetch, 'POST', '/api/symptom-entries', symptoms)).json();
	return created.id;
}

export async function updateSymptoms(fetch: Fetch, id: number, symptoms: string): Promise<void> {
	await send(fetch, 'PUT', `/api/symptom-entries/${id}`, symptoms);
}

export async function deleteSymptoms(fetch: Fetch, id: number): Promise<void> {
	await send(fetch, 'DELETE', `/api/symptom-entries/${id}`);
}

export async function addOwnSymptom(fetch: Fetch, symptom: string): Promise<Symptom> {
	return (await send(fetch, 'POST', '/api/symptoms', symptom)).json();
}

export async function deleteOwnSymptom(fetch: Fetch, id: number): Promise<void> {
	await send(fetch, 'DELETE', `/api/symptoms/${id}`);
}

export const getHabits = (fetch: Fetch) => get<Habit[]>(fetch, '/api/habits');

export async function getHabitEntry(fetch: Fetch, date: string): Promise<HabitEntry | null> {
	const path = `/api/habit-entries?date=${encodeURIComponent(date)}`;
	return (await get<{ entry: HabitEntry | null }>(fetch, path)).entry;
}

export async function createHabits(fetch: Fetch, habits: string): Promise<number> {
	const created = await (await send(fetch, 'POST', '/api/habit-entries', habits)).json();
	return created.id;
}

export async function updateHabits(fetch: Fetch, id: number, habits: string): Promise<void> {
	await send(fetch, 'PUT', `/api/habit-entries/${id}`, habits);
}

export async function deleteHabits(fetch: Fetch, id: number): Promise<void> {
	await send(fetch, 'DELETE', `/api/habit-entries/${id}`);
}

export async function trackHabits(fetch: Fetch, ids: string): Promise<void> {
	await send(fetch, 'PUT', '/api/tracked-habits', ids);
}

export async function addOwnHabit(fetch: Fetch, habit: string): Promise<Habit> {
	return (await send(fetch, 'POST', '/api/habits', habit)).json();
}

export async function deleteOwnHabit(fetch: Fetch, id: number): Promise<void> {
	await send(fetch, 'DELETE', `/api/habits/${id}`);
}
