<script lang="ts">
	type Item = { id: number; name: string; predefined: boolean; recorded: boolean };
	type Props = {
		label: string;
		items: Item[];
		isTicked: (id: number) => boolean;
		onToggle: (id: number) => void;
		/** Adds an item of the user's own. Returns what went wrong, if anything did. */
		onAdd: (name: string) => Promise<string | undefined>;
		onDelete: (id: number) => Promise<string | undefined>;
		/** Explains how to word an own item. */
		hint: string;
	};
	let { label, items, isTicked, onToggle, onAdd, onDelete, hint }: Props = $props();

	const id = $props.id();
	const sections = $derived([
		{
			title: 'Added by me',
			items: items.filter((item) => !item.predefined),
			empty: 'Nothing added yet'
		},
		{
			title: 'From the system',
			items: items.filter((item) => item.predefined),
			empty: 'None from the system'
		}
	]);
	const ticked = $derived(items.filter((item) => isTicked(item.id)));

	let name = $state('');
	let busy = $state(false);
	let problem = $state<string>();
	let details: HTMLDetailsElement;

	async function add() {
		if (busy || name.trim() === '') return;
		busy = true;
		problem = await onAdd(name);
		if (!problem) name = '';
		busy = false;
	}

	async function remove(itemId: number) {
		if (busy) return;
		busy = true;
		problem = await onDelete(itemId);
		busy = false;
	}

	function onkeydown(event: KeyboardEvent) {
		if (event.key !== 'Escape' || !details.open) return;
		details.open = false;
		details.querySelector('summary')?.focus();
	}
</script>

<!-- svelte-ignore a11y_no_noninteractive_element_interactions (Escape closes it, as in any dropdown) -->
<details bind:this={details} {onkeydown}>
	<summary aria-label="{label}: {ticked.length} chosen">
		<span>{ticked.map((item) => item.name).join(', ') || `Choose ${label.toLowerCase()}`}</span>
	</summary>
	<div class="list">
		{#each sections as section, index (section.title)}
			<section aria-labelledby="{id}-{index}">
				<h3 id="{id}-{index}">{section.title}</h3>
				{#if section.items.length > 0}
					<ul>
						{#each section.items as item (item.id)}
							<li>
								<label>
									<input
										type="checkbox"
										checked={isTicked(item.id)}
										onchange={() => onToggle(item.id)}
									/>
									{item.name}
								</label>
								{#if !item.predefined && !item.recorded}
									<button
										type="button"
										disabled={busy}
										aria-label="Delete {item.name}"
										onclick={() => remove(item.id)}>Delete</button
									>
								{/if}
							</li>
						{/each}
					</ul>
				{:else}
					<p>{section.empty}</p>
				{/if}
			</section>
		{/each}
		<div class="add">
			<label for="{id}-name">Add your own</label>
			<div>
				<input
					id="{id}-name"
					type="text"
					maxlength="100"
					aria-describedby="{id}-hint"
					bind:value={name}
					onkeydown={(event) => {
						if (event.key !== 'Enter') return;
						// Enter would otherwise save the whole form.
						event.preventDefault();
						add();
					}}
				/>
				<button type="button" disabled={busy} onclick={add}>Add</button>
			</div>
			<p id="{id}-hint">{hint}</p>
			{#if problem}<p class="error" role="alert">{problem}</p>{/if}
		</div>
	</div>
</details>

<style>
	details {
		width: 100%;
		max-width: 30rem;
		border: 1px solid var(--border);
		border-radius: 0.375rem;
	}

	summary {
		padding: 0.3rem 0.75rem;
		cursor: pointer;
	}

	.list {
		border-top: 1px solid var(--border);
	}

	section,
	.add {
		padding: 0.5rem 0.75rem;
	}

	.add {
		border-top: 1px solid var(--border);
	}

	.add div {
		display: flex;
		gap: 0.5rem;
		margin-top: 0.2rem;
	}

	.add input {
		flex: 1;
		min-width: 0;
	}

	h3 {
		margin: 0 0 0.25rem;
		font-size: 0.8125rem;
	}

	ul {
		margin: 0;
		padding: 0;
		list-style: none;
	}

	li {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: 0.5rem;
	}

	li label {
		display: flex;
		flex: 1;
		align-items: center;
		gap: 0.5rem;
		padding: 0.2rem 0;
	}

	input[type='checkbox'] {
		flex: none;
		width: 1.125rem;
		height: 1.125rem;
		margin: 0;
	}

	p {
		margin: 0.25rem 0 0;
		color: var(--quiet);
		font-size: 0.875rem;
	}

	p.error {
		color: var(--danger);
	}
</style>
