<script lang="ts">
	import { untrack } from 'svelte';
	import { enhance } from '$app/forms';
	import type { Habit, HabitEntry } from '#lib/habits.ts';
	import { request } from '#lib/request.ts';
	import NoteField from './NoteField.svelte';
	import TwoSectionDropdown from './TwoSectionDropdown.svelte';

	type Props = {
		date: string;
		entry: HabitEntry | null;
		habits: Habit[];
		action?: string;
		error?: string;
		cancelHref: string;
		touched?: boolean;
	};
	type Answer = { done: boolean | null; note: string | undefined };

	let { touched = $bindable(false), ...props }: Props = $props();
	// The form works on its own copy. The page creates a new form for each entry.
	const { date, entry, action, cancelHref } = untrack(() => props);
	const saved = new Map(entry?.checks.map((check) => [check.habitId, check]));

	let habits = $state(untrack(() => structuredClone(props.habits)));
	const answerFor = (id: number): Answer => ({
		done: saved.get(id)?.done ?? null,
		note: saved.get(id)?.note ?? undefined
	});
	let answers = $state<Record<number, Answer>>(
		Object.fromEntries(untrack(() => habits).map(({ id }) => [id, answerFor(id)]))
	);
	let entryNote = $state(entry?.note ?? '');
	let saving = $state(false);
	let problem = $state<string>();

	// An old entry keeps the habits answered that day, also when they are no longer tracked.
	const rows = $derived(habits.filter((habit) => habit.tracked || saved.has(habit.id)));
	const unanswered = $derived(rows.filter(({ id }) => answers[id].done === null).length);
	const payload = $derived(
		JSON.stringify({
			date,
			note: entryNote,
			checks: rows
				.filter(({ id }) => answers[id].done !== null)
				.map(({ id }) => ({ habitId: id, ...answers[id] }))
		})
	);

	// What is tracked is saved straight away, one change at a time so that the last one wins.
	let queue: Promise<void> = Promise.resolve();

	function toggle(id: number) {
		const habit = habits.find((h) => h.id === id)!;
		habit.tracked = !habit.tracked;
		queue = queue.then(async () => {
			const ids = habits.filter((h) => h.tracked).map((h) => h.id);
			const result = await request('/habits/tracked', {
				method: 'PUT',
				body: JSON.stringify(ids)
			});
			problem = typeof result === 'string' ? `Your ticks were not saved. ${result}` : undefined;
		});
	}

	async function addOwn(name: string) {
		await queue;
		const result = await request('/habits/own', { method: 'POST', body: JSON.stringify({ name }) });
		if (typeof result === 'string') return result;
		const habit: Habit = await result.json();
		answers[habit.id] = answerFor(habit.id);
		habits.push(habit);
	}

	async function deleteOwn(id: number) {
		const result = await request(`/habits/own?id=${id}`, { method: 'DELETE' });
		if (typeof result === 'string') return result;
		habits = habits.filter((habit) => habit.id !== id);
	}

	const touch = () => (touched = true);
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
	<input type="hidden" name="habits" value={payload} />

	{#if rows.length > 0}
		<section aria-labelledby="done-title" oninput={touch}>
			<h2 id="done-title">Which of these did you do?</h2>
			{#each rows as { id, name, tracked } (id)}
				{const answer = $derived(answers[id])}
				<fieldset>
					<legend>
						{name}
						{#if !tracked}<span>No longer tracked</span>{/if}
					</legend>
					<div class="choices">
						{#each [{ value: true, icon: '✓', label: 'Done' }, { value: false, icon: '✗', label: 'Not done' }] as option (option.label)}
							<label class="choice">
								<input
									type="radio"
									name="done-{id}"
									value={option.value}
									bind:group={answer.done}
								/>
								<span aria-hidden="true">{option.icon}</span>
								{option.label}
							</label>
						{/each}
						{#if answer.done !== null}
							<button
								type="button"
								onclick={() => {
									answer.done = null;
									touch();
								}}
							>
								Clear answer
							</button>
							<NoteField bind:note={answer.note} about={name} />
						{/if}
					</div>
				</fieldset>
			{/each}
		</section>
	{/if}

	<section aria-labelledby="track-title">
		<h2 id="track-title">Habits to track</h2>
		<p class="quiet">
			Ticks are saved straight away and used from now on. Entries you already have stay as they are.
		</p>
		<TwoSectionDropdown
			label="Habits"
			items={habits}
			isTicked={(id) => habits.some((habit) => habit.id === id && habit.tracked)}
			onToggle={toggle}
			onAdd={addOwn}
			onDelete={deleteOwn}
			hint="Name something that is meant to help when you do it: “No alcohol”, not “Drank alcohol”."
		/>
		{#if problem}<p class="error" role="alert">{problem}</p>{/if}
	</section>

	<label class="entry-note">
		Note for the whole entry
		<textarea rows="2" bind:value={entryNote} oninput={touch}></textarea>
	</label>

	{#if props.error}
		<p class="error" role="alert">{props.error}</p>
	{/if}

	<div class="actions">
		<button class="primary" disabled={saving}>Save</button>
		<a href={cancelHref} data-sveltekit-noscroll>Cancel</a>
		{#if unanswered > 0}
			<span class="quiet">
				{unanswered} not answered. {unanswered === 1 ? 'It is' : 'They are'} skipped.
			</span>
		{/if}
	</div>
</form>

<style>
	form {
		display: grid;
		gap: 1.5rem;
	}

	section {
		display: grid;
		gap: 0.5rem;
		min-width: 0;
	}

	h2,
	p {
		margin: 0;
	}

	h2 {
		font-size: 1rem;
	}

	fieldset {
		min-width: 0;
		margin: 0;
		border: 1px solid var(--border);
		border-radius: 0.5rem;
	}

	legend {
		font-weight: 600;
	}

	legend span {
		color: var(--quiet);
		font-weight: normal;
	}

	p.quiet {
		font-size: 0.875rem;
	}

	.choices,
	.actions {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 0.5rem;
	}

	.actions {
		gap: 1rem;
	}

	.entry-note {
		display: grid;
		gap: 0.2rem;
		font-size: 0.875rem;
	}

	textarea {
		box-sizing: border-box;
		width: 100%;
		max-width: 40rem;
	}
</style>
