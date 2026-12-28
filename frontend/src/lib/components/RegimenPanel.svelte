<script lang="ts">
	import { dateOf, longDate, timeOf } from '#lib/dates.ts';
	import {
		describeChange,
		keyOfChange,
		keyOfNote,
		type Med,
		type RegimenEntry
	} from '#lib/regimen.ts';
	import EntryPanel from './EntryPanel.svelte';
	import RegimenForm from './RegimenForm.svelte';

	type Props = {
		entry: RegimenEntry;
		meds: Med[];
		editing: boolean;
		error?: string;
		earlierId?: number;
		laterId?: number;
	};
	let { entry, meds, editing, error, earlierId, laterId }: Props = $props();

	const notes = $derived(new Map(entry.notes.map((note) => [keyOfNote(note), note.note])));
	const keys = $derived(new Set(entry.changes.map(keyOfChange)));
	const lostNotes = $derived(entry.notes.filter((note) => !keys.has(keyOfNote(note))));
</script>

<EntryPanel
	entryId={entry.id}
	when="{longDate(dateOf(entry.occurredAt))}, {timeOf(entry.occurredAt)}"
	kind={entry.first ? 'First regimen' : 'Regimen change'}
	note={entry.note}
	deleteAction="delete"
	{editing}
	{error}
	{earlierId}
	{laterId}
>
	{#snippet form()}
		<RegimenForm
			entryId={entry.id}
			at={entry.occurredAt}
			note={entry.note}
			intakes={entry.intakes}
			notes={entry.notes}
			{meds}
			{error}
			action="/?/update&entry={entry.id}&edit"
			cancelHref="/?entry={entry.id}"
		/>
	{/snippet}

	{#if entry.changes.length > 0}
		<ul>
			{#each entry.changes as change (keyOfChange(change))}
				{const note = $derived(notes.get(keyOfChange(change)))}
				<li>
					<strong>{change.med.name}</strong>
					{describeChange(change)}
					{#if note}<p class="note">{note}</p>{/if}
				</li>
			{/each}
		</ul>
	{:else}
		<p>No change from the regimen before this one.</p>
	{/if}

	{#each lostNotes as note (keyOfNote(note))}
		<p class="quiet">
			Note on a change that no longer exists ({note.medName}): “{note.note}”
		</p>
	{/each}
</EntryPanel>

<style>
	ul {
		display: grid;
		gap: 0.5rem;
		margin: 0;
		padding: 0;
		list-style: none;
	}

	.note {
		margin: 0.125rem 0 0 1rem;
		color: var(--quiet);
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}
</style>
