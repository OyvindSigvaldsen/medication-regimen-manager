<script lang="ts">
	import { dateOf, longDate, shortDate } from '#lib/dates.ts';
	import { describeComparison, type Habit, type HabitEntry } from '#lib/habits.ts';
	import EntryPanel from './EntryPanel.svelte';
	import HabitForm from './HabitForm.svelte';

	type Props = {
		entry: HabitEntry;
		/** Loaded only while editing. */
		habits: Habit[] | null;
		error?: string;
		earlierId?: number;
		laterId?: number;
	};
	let { entry, habits, error, earlierId, laterId }: Props = $props();

	const date = $derived(dateOf(entry.occurredAt));
</script>

<EntryPanel
	entryId={entry.id}
	when={longDate(date)}
	kind={entry.comparedWith
		? `Habits, compared with ${shortDate(entry.comparedWith)}`
		: 'Habits, first entry'}
	note={entry.note}
	deleteAction="deleteHabits"
	editing={habits !== null}
	{error}
	{earlierId}
	{laterId}
>
	{#snippet form()}
		{#if habits}
			<HabitForm
				{date}
				{entry}
				{habits}
				{error}
				action="/?/updateHabits&entry={entry.id}&edit"
				cancelHref="/?entry={entry.id}"
			/>
		{/if}
	{/snippet}

	<p>{entry.done} of {entry.checks.length} done</p>
	<ul>
		{#each entry.checks as check (check.habitId)}
			<li>
				<span class="icon" aria-hidden="true">{check.done ? '✓' : '✗'}</span>
				<div>
					<strong>{check.name}</strong>
					<span>{check.done ? 'done' : 'not done'}</span>
					{#if entry.comparedWith}
						<span class="quiet">{describeComparison(check)}</span>
					{/if}
					{#if check.note}<p class="note">{check.note}</p>{/if}
				</div>
			</li>
		{/each}
	</ul>
</EntryPanel>

<style>
	p {
		margin: 0 0 0.5rem;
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

	.note {
		margin: 0.125rem 0 0;
		color: var(--quiet);
		white-space: pre-wrap;
		overflow-wrap: anywhere;
	}
</style>
