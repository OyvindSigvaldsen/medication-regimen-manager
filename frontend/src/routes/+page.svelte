<script lang="ts">
	import { page } from '$app/state';
	import DayPanel from '#lib/components/DayPanel.svelte';
	import HabitPanel from '#lib/components/HabitPanel.svelte';
	import RegimenPanel from '#lib/components/RegimenPanel.svelte';
	import SymptomPanel from '#lib/components/SymptomPanel.svelte';
	import Timeline from '#lib/components/Timeline.svelte';
	import { dateOf } from '#lib/dates.ts';
	import { byGroup, latestChange, severityNames } from '#lib/symptoms.ts';
	import type { PageProps } from './$types';

	let { data, form }: PageProps = $props();

	const index = $derived(
		data.entries.findIndex((entry) => String(entry.id) === page.url.searchParams.get('entry'))
	);
	const selected = $derived(data.entries[index]);
	const dayIndex = $derived(
		selected
			? -1
			: data.development.findIndex((point) => point.date === page.url.searchParams.get('day'))
	);
	const day = $derived(data.development[dayIndex]);
	const entryOnDay = (type: 'SYMPTOM' | 'HABIT') =>
		data.entries.find((entry) => entry.type === type && dateOf(entry.occurredAt) === day?.date)?.id;
	const editing = $derived(page.url.searchParams.has('edit'));
</script>

<svelte:head>
	<title>Medication timeline</title>
</svelte:head>

<main>
	<header>
		<h1>Medication timeline</h1>
		<div class="new">
			<a class="button primary" href="/symptoms/{data.today}">Today’s symptoms</a>
			<a class="button" href="/habits/{data.today}">Today’s habits</a>
			<a class="button" href="/regimen/new">New regimen change</a>
		</div>
	</header>

	{#if data.entries.length === 0}
		<p>Nothing here yet. Start with the medication you take now, or with today’s symptoms or habits.</p>
	{:else}
		<section class="current" aria-labelledby="current-title">
			<h2 id="current-title">Current regimen</h2>
			{#if data.regimen.length > 0}
				<ul>
					{#each data.regimen as intake (`${intake.clock}|${intake.med.id}`)}
						<li>
							<time>{intake.clock}</time>
							{intake.med.name}
							{intake.dose}
							{intake.med.unit}
						</li>
					{/each}
				</ul>
			{:else}
				<p>No medication.</p>
			{/if}
		</section>

		<section class="current" aria-labelledby="active-title">
			<h2 id="active-title">Active symptoms</h2>
			{#if data.active.length > 0}
				<dl>
					{#each byGroup(data.active) as [group, states] (group)}
						<div>
							<dt>{group}</dt>
							{#each states as state (state.symptom.id)}
								<dd title="Latest: {latestChange(state)}">
									{state.symptom.name}
									<span class="quiet">{severityNames[state.severity]}</span>
								</dd>
							{/each}
						</div>
					{/each}
				</dl>
			{:else}
				<p>None tracked.</p>
			{/if}
		</section>

		{#if data.development.length > 0}
			<h2>Development</h2>
			<p class="key">
				Symptoms and habits taken together, day by day. A hollow point is a day without an entry,
				and a vertical line is a regimen change.
			</p>
		{/if}
		<Timeline
			entries={data.entries}
			development={data.development}
			today={data.today}
			selectedId={selected?.id ?? null}
			selectedDay={day?.date ?? null}
		/>

		{#if selected}
			{#key `${selected.id}|${editing}`}
				{const shared = $derived({
					error: form?.entryId === selected.id ? form.message : undefined,
					earlierId: data.entries[index - 1]?.id,
					laterId: data.entries[index + 1]?.id
				})}
				{#if selected.type === 'REGIMEN'}
					<RegimenPanel entry={selected} meds={data.meds} {editing} {...shared} />
				{:else if selected.type === 'SYMPTOM'}
					<SymptomPanel entry={selected} edit={data.edit.symptoms} {...shared} />
				{:else}
					<HabitPanel entry={selected} habits={data.edit.habits} {...shared} />
				{/if}
			{/key}
		{:else if day}
			<DayPanel
				point={day}
				symptomEntryId={entryOnDay('SYMPTOM')}
				habitEntryId={entryOnDay('HABIT')}
				earlierDay={data.development[dayIndex - 1]?.date}
				laterDay={data.development[dayIndex + 1]?.date}
			/>
		{:else}
			<p class="hint">Click a marker or a point to see what changed.</p>
		{/if}
	{/if}
</main>

<style>
	header {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		justify-content: space-between;
		gap: 0.5rem 1rem;
		margin-bottom: 1rem;
	}

	.current {
		margin-bottom: 1.5rem;
	}

	h2 {
		margin: 0 0 0.25rem;
		font-size: 1rem;
	}

	.new {
		display: flex;
		flex-wrap: wrap;
		gap: 0.5rem;
	}

	p {
		margin: 0;
	}

	dl {
		display: grid;
		gap: 0.25rem;
		margin: 0;
	}

	dl div {
		display: flex;
		flex-wrap: wrap;
		gap: 0 1rem;
	}

	dt {
		color: var(--quiet);
	}

	dd {
		margin: 0;
	}

	ul {
		display: flex;
		flex-wrap: wrap;
		gap: 0.25rem 1.5rem;
		margin: 0;
		padding: 0;
		list-style: none;
	}

	.key {
		margin-bottom: 0.5rem;
		font-size: 0.875rem;
	}

	.key,
	.current time,
	.hint {
		color: var(--quiet);
	}

	.hint {
		margin-top: 1rem;
	}
</style>
