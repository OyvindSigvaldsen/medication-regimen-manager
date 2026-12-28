<script lang="ts">
	import DatePicker from '#lib/components/DatePicker.svelte';
	import HabitForm from '#lib/components/HabitForm.svelte';
	import { longDate } from '#lib/dates.ts';
	import type { PageProps } from './$types';

	let { data, form }: PageProps = $props();
	let touched = $state(false);
</script>

<svelte:head>
	<title>Habits {longDate(data.date)}</title>
</svelte:head>

<main>
	<h1>Habits</h1>
	<DatePicker date={data.date} today={data.today} path="/habits" bind:touched />
	{#if data.entry}
		<p class="quiet">This date already has an entry. Saving changes that one.</p>
	{/if}
	{#key data.date}
		<HabitForm
			date={data.date}
			entry={data.entry}
			habits={data.habits}
			error={form?.message}
			cancelHref="/"
			bind:touched
		/>
	{/key}
</main>
