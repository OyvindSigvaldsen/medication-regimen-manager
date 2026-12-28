<script lang="ts">
	import { enhance } from '$app/forms';
	import { SvelteMap } from 'svelte/reactivity';
	import {
		describeChange,
		keyOfChange,
		keyOfNote,
		type Change,
		type ChangeNote,
		type Intake,
		type Med
	} from '#lib/regimen.ts';

	type Props = {
		/** The entry being edited. Left out for a new one. */
		entryId?: number;
		at: string;
		note?: string | null;
		intakes: Intake[];
		notes?: ChangeNote[];
		meds: Med[];
		action?: string;
		error?: string;
		cancelHref: string;
	};

	type Row = {
		key: number;
		/** An id from the store, "new" for a medication typed in here, or "" when not chosen. */
		med: string;
		name: string;
		unit: string;
		clock: string;
		dose: number | null | undefined;
	};

	let props: Props = $props();
	// The form works on its own copy. The page creates a new form for each entry.
	// svelte-ignore state_referenced_locally
	const { entryId, intakes, notes = [], meds, action, cancelHref } = props;

	let nextKey = 0;
	const toRow = ({ med, clock, dose }: Intake): Row => ({
		key: nextKey++,
		med: String(med.id),
		name: '',
		unit: '',
		clock,
		dose
	});

	// svelte-ignore state_referenced_locally
	let at = $state(props.at);
	// svelte-ignore state_referenced_locally
	let entryNote = $state(props.note ?? '');
	let rows = $state(intakes.map(toRow));
	let touched = $state(false);
	let saving = $state(false);
	const changeNotes = new SvelteMap(notes.map((note) => [keyOfNote(note), note]));

	// Medications in the current regimen come first, then the rest. Both are alphabetical.
	const current = new Set(intakes.map((intake) => intake.med.id));
	const choices = [
		...meds.filter((med) => current.has(med.id)),
		...meds.filter((med) => !current.has(med.id))
	];
	const unitOf = (row: Row) => meds.find((med) => String(med.id) === row.med)?.unit;

	const isComplete = (row: Row) =>
		row.med !== '' &&
		(row.med !== 'new' || (row.name.trim() !== '' && row.unit.trim() !== '')) &&
		row.clock !== '' &&
		typeof row.dose === 'number';

	const regimen = $derived({
		occurredAt: at,
		intakes: rows.map((row) => ({
			...(row.med === 'new' ? { name: row.name, unit: row.unit } : { medId: Number(row.med) }),
			clock: row.clock,
			dose: row.dose
		}))
	});
	const complete = $derived(at !== '' && rows.every(isComplete));
	const previewRequest = $derived(complete ? JSON.stringify(regimen) : null);
	const payload = $derived(
		JSON.stringify({ ...regimen, note: entryNote, notes: [...changeNotes.values()] })
	);

	let changes = $state.raw<Change[]>();
	let problem = $state<string>();

	$effect(() => {
		const body = previewRequest;
		if (body === null) return;
		const controller = new AbortController();
		const timer = setTimeout(async () => {
			try {
				const query = entryId === undefined ? '' : `?entryId=${entryId}`;
				const response = await fetch(`/regimen/preview${query}`, {
					method: 'POST',
					body,
					signal: controller.signal
				});
				const result = await response.json();
				if (controller.signal.aborted) return;
				if (response.ok) changes = result.changes;
				problem = response.ok ? undefined : result.message;
			} catch {
				if (!controller.signal.aborted) problem = 'The changes could not be calculated.';
			}
		}, 200);
		return () => {
			clearTimeout(timer);
			controller.abort();
		};
	});

	const keys = $derived(new Set(changes?.map(keyOfChange)));
	const lostNotes = $derived(
		changes ? [...changeNotes].filter(([key, { note }]) => !keys.has(key) && note.trim()) : []
	);

	function openNote(change: Change) {
		changeNotes.set(keyOfChange(change), {
			medName: change.med.name,
			clockBefore: change.clockBefore,
			clockAfter: change.clockAfter,
			note: ''
		});
	}

	function addRow() {
		touched = true;
		rows.push({ key: nextKey++, med: '', name: '', unit: '', clock: '', dose: null });
	}

	function removeRow(index: number) {
		touched = true;
		rows.splice(index, 1);
	}

	/** A new change starts from the regimen that applied on its date. */
	async function startFromDate() {
		if (entryId !== undefined || at === '') return;
		const requested = at;
		const response = await fetch(`/regimen/base?at=${encodeURIComponent(requested)}`);
		if (!response.ok || at !== requested) return;
		rows = ((await response.json()) as Intake[]).map(toRow);
		touched = false;
	}
</script>

<form
	method="POST"
	{action}
	{@attach enhance(() => {
		saving = true;
		return async ({ update }) => {
			await update({ reset: false });
			saving = false;
		};
	})}
>
	<input type="hidden" name="regimen" value={payload} />

	<div class="when">
		<label>
			Date and time
			<input
				type="datetime-local"
				required
				bind:value={at}
				onchange={() => {
					if (!touched) startFromDate();
				}}
			/>
		</label>
		{#if entryId === undefined && touched}
			<button type="button" onclick={startFromDate}>Start again from the regimen on this date</button>
		{/if}
	</div>

	<fieldset oninput={() => (touched = true)}>
		<legend>Full regimen from this time on</legend>
		{#each rows as row, index (row.key)}
			<div class="row" role="group" aria-label="Intake {index + 1}">
				<label>
					Time
					<input type="time" required bind:value={row.clock} />
				</label>
				<label>
					Medication
					<select required bind:value={row.med}>
						<option value="" disabled>Choose…</option>
						{#each choices as med (med.id)}
							<option value={String(med.id)}>{med.name}</option>
						{/each}
						<option value="new">New medication…</option>
					</select>
				</label>
				{#if row.med === 'new'}
					<label>
						Name
						<input type="text" required maxlength="100" bind:value={row.name} />
					</label>
				{/if}
				<label>
					Dose
					<span class="dose">
						<input type="number" required min="0" step="any" bind:value={row.dose} />
						{unitOf(row) ?? ''}
					</span>
				</label>
				{#if row.med === 'new'}
					<label>
						Unit
						<input
							class="unit"
							type="text"
							required
							maxlength="20"
							placeholder="mg"
							bind:value={row.unit}
						/>
					</label>
				{/if}
				<button type="button" onclick={() => removeRow(index)}>Remove</button>
			</div>
		{:else}
			<p>
				No medication.
				{#if changes?.length}Saving this means that everything was stopped.{/if}
			</p>
		{/each}
		<button type="button" onclick={addRow}>Add intake</button>
	</fieldset>

	<section aria-live="polite">
		<h2>Changes</h2>
		{#if !complete}
			<p class="quiet">Fill in every field to see the changes.</p>
		{:else if problem}
			<p class="error">{problem}</p>
		{:else if changes?.length === 0}
			<p class="quiet">Nothing has changed from the regimen before this one.</p>
		{/if}
		{#if changes}
			<ul class={{ stale: !complete || problem }}>
				{#each changes as change (keyOfChange(change))}
					{const key = $derived(keyOfChange(change))}
					{const note = $derived(changeNotes.get(key))}
					<li>
						<strong>{change.med.name}</strong>
						{describeChange(change)}
						{#if note}
							<textarea
								rows="2"
								aria-label="Note on {change.med.name}, {describeChange(change)}"
								bind:value={
									() => note.note, (text) => changeNotes.set(key, { ...note, note: text })
								}
							></textarea>
						{:else}
							<button type="button" onclick={() => openNote(change)}>Add note</button>
						{/if}
					</li>
				{/each}
			</ul>
			{#each lostNotes as [key, note] (key)}
				<p class="lost">
					Note on a change that no longer exists ({note.medName}): “{note.note}”
					<button type="button" onclick={() => changeNotes.delete(key)}>Delete note</button>
				</p>
			{/each}
		{/if}
	</section>

	<label>
		Note for the whole entry
		<textarea rows="2" bind:value={entryNote}></textarea>
	</label>

	{#if props.error}
		<p class="error" role="alert">{props.error}</p>
	{/if}

	<div class="actions">
		<button class="primary" disabled={saving}>Save</button>
		<a href={cancelHref} data-sveltekit-noscroll>Cancel</a>
	</div>
</form>

<style>
	form {
		display: grid;
		gap: 1.25rem;
	}

	label {
		display: grid;
		gap: 0.2rem;
		font-size: 0.875rem;
	}

	fieldset {
		display: grid;
		gap: 0.75rem;
		justify-items: start;
		min-width: 0;
		margin: 0;
		border: 1px solid var(--border);
		border-radius: 0.5rem;
	}

	.when,
	.row {
		display: flex;
		flex-wrap: wrap;
		align-items: end;
		gap: 0.75rem;
	}

	.dose {
		display: flex;
		align-items: center;
		gap: 0.4rem;
	}

	.dose input {
		width: 6rem;
	}

	.unit {
		width: 5rem;
	}

	section h2 {
		margin: 0;
		font-size: 1rem;
	}

	ul {
		display: grid;
		gap: 0.5rem;
		margin: 0.5rem 0;
		padding: 0;
		list-style: none;
	}

	.stale {
		opacity: 0.5;
	}

	textarea {
		display: block;
		box-sizing: border-box;
		width: 100%;
		max-width: 40rem;
		margin-top: 0.25rem;
	}

	.lost {
		color: var(--quiet);
	}

	.actions {
		display: flex;
		align-items: center;
		gap: 1rem;
	}
</style>
