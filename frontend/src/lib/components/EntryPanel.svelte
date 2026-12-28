<script lang="ts">
	import type { Snippet } from 'svelte';
	import { enhance } from '$app/forms';

	type Props = {
		entryId: number;
		when: string;
		kind: string;
		note: string | null;
		editing: boolean;
		deleteAction: string;
		error?: string;
		earlierId?: number;
		laterId?: number;
		/** The form, shown instead of the diff while editing. */
		form: Snippet;
		children: Snippet;
	};
	let props: Props = $props();

	let confirming = $state(false);
</script>

<section class="panel" aria-labelledby="panel-title">
	<header>
		<h2 id="panel-title">{props.when} <span>{props.kind}</span></h2>
		{#if !props.editing}
			<nav aria-label="Entries">
				{#if props.earlierId}
					<a href="/?entry={props.earlierId}" data-sveltekit-noscroll>← Earlier</a>
				{/if}
				{#if props.laterId}
					<a href="/?entry={props.laterId}" data-sveltekit-noscroll>Later →</a>
				{/if}
			</nav>
		{/if}
	</header>

	{#if props.editing}
		{@render props.form()}
	{:else}
		{@render props.children()}

		{#if props.note}
			<p class="entry-note"><strong>Entry note:</strong> {props.note}</p>
		{/if}

		{#if props.error}<p class="error" role="alert">{props.error}</p>{/if}

		<div class="actions">
			<a class="button" href="/?entry={props.entryId}&edit" data-sveltekit-noscroll>Edit</a>
			{#if confirming}
				<form
					method="POST"
					action="/?/{props.deleteAction}&entry={props.entryId}"
					{@attach enhance()}
				>
					<span>Delete this entry and its notes? This cannot be undone.</span>
					<button class="danger">Delete</button>
					<button type="button" onclick={() => (confirming = false)}>Keep it</button>
				</form>
			{:else}
				<button type="button" onclick={() => (confirming = true)}>Delete</button>
			{/if}
		</div>
	{/if}
</section>

<style>
	.panel {
		margin-top: 1rem;
		padding: 1rem;
		border: 1px solid var(--border);
		border-radius: 0.5rem;
	}

	header,
	nav,
	.actions,
	form {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 0.75rem;
	}

	header {
		justify-content: space-between;
		margin-bottom: 0.75rem;
	}

	h2 {
		margin: 0;
		font-size: 1.125rem;
	}

	h2 span {
		margin-left: 0.5rem;
		font-weight: normal;
	}

	.entry-note {
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}

	.actions {
		margin-top: 1rem;
	}
</style>
