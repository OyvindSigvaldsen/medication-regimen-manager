/** Sends a change from a form. Gives the response, or what to tell the user if it was refused. */
export async function request(url: string, init: RequestInit): Promise<Response | string> {
	try {
		const response = await fetch(url, init);
		return response.ok ? response : (await response.json()).message;
	} catch {
		return 'This could not be saved. Try again.';
	}
}
