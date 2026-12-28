import { defineEnvVars } from '@sveltejs/kit/env';

export const variables = defineEnvVars({
	BACKEND_URL: {
		description: 'Address of the Spring Boot backend, reachable from the SvelteKit server',
		schema: (value) => value ?? 'http://localhost:8080'
	}
});
