<script lang="ts">
	import { dateOf, longDate } from '#lib/dates.ts';
	import {
		byGroup,
		describeStep,
		severityNames,
		type SymptomEntry,
		type SymptomFormData,
		type SymptomGroup
	} from '#lib/symptoms.ts';
	import EntryPanel from './EntryPanel.svelte';
	import SymptomForm from './SymptomForm.svelte';

	type Props = {
		entry: SymptomEntry;
		/** Loaded only while editing. */
		edit: { data: SymptomFormData; groups: SymptomGroup[] } | null;
		error?: string;
		earlierId?: number;
		laterId?: number;
	};
	let { entry, edit, error, earlierId, laterId }: Props = $props();

	const date = $derived(dateOf(entry.occurredAt));
</script>

<EntryPanel
	entryId={entry.id}
	when={longDate(date)}
	kind="Symptoms"
	note={entry.note}
	deleteAction="deleteSymptoms"
	editing={edit !== null}
	{error}
	{earlierId}
	{laterId}
>
	{#snippet form()}
		{#if edit}
			<SymptomForm
				{date}
				data={edit.data}
				groups={edit.groups}
				{error}
				action="/?/updateSymptoms&entry={entry.id}&edit"
				cancelHref="/?entry={entry.id}"
			/>
		{/if}
	{/snippet}

	{#each byGroup(entry.changes) as [group, lines] (group)}
		<h3>{group}</h3>
		<ul>
			{#each lines as { symptom, change, returned, after, note } (symptom.id)}
				{const step = $derived(describeStep(change, returned))}
				<li>
					<span class="icon" aria-hidden="true">{step.icon}</span>
					<div>
						<strong>{symptom.name}</strong>
						<span>{step.label}</span>
						{#if after && after !== 'REMISSION'}
							<span class="quiet">now {severityNames[after]}</span>
						{/if}
						{#if note}<p>{note}</p>{/if}
					</div>
				</li>
			{/each}
		</ul>
	{/each}
</EntryPanel>

<style>
	h3 {
		margin: 0.75rem 0 0.25rem;
		font-size: 0.9375rem;
	}

	ul {
		display: grid;
		gap: 0.375rem;
		margin: 0;
		padding: 0;
		list-style: none;
	}

	li {
		display: flex;
		gap: 0.75rem;
	}

	li span + span,
	strong + span {
		margin-left: 0.5rem;
	}

	.icon {
		flex: none;
		width: 1rem;
		text-align: center;
	}

	li p {
		margin: 0.125rem 0 0;
		color: var(--quiet);
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}
</style>
