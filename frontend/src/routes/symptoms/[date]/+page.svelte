<script lang="ts">
	import DatePicker from '#lib/components/DatePicker.svelte';
	import SymptomForm from '#lib/components/SymptomForm.svelte';
	import { longDate } from '#lib/dates.ts';
	import type { PageProps } from './$types';

	let { data, form }: PageProps = $props();
	let touched = $state(false);
</script>

<svelte:head>
	<title>Symptoms {longDate(data.date)}</title>
</svelte:head>

<main>
	<h1>Symptoms</h1>
	<DatePicker date={data.date} today={data.today} path="/symptoms" bind:touched />
	{#if data.symptoms.entry}
		<p class="quiet">This date already has an entry. Saving changes that one.</p>
	{/if}
	{#key data.date}
		<SymptomForm
			date={data.date}
			data={data.symptoms}
			groups={data.groups}
			error={form?.message}
			cancelHref="/"
			bind:touched
		/>
	{/key}
</main>
