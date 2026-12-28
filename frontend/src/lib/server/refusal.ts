import { json } from '@sveltejs/kit';
import { ApiError } from './api.ts';

/** Passes on why the backend refused a request from a form. Anything else is a real error. */
export function refusal(e: unknown): Response {
	if (e instanceof ApiError) return json({ message: e.message }, { status: e.status });
	throw e;
}
