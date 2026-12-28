<script lang="ts">
	import RegimenForm from '#lib/components/RegimenForm.svelte';
	import type { PageProps } from './$types';

	let { data, form }: PageProps = $props();
</script>

<svelte:head>
	<title>New regimen change</title>
</svelte:head>

<main>
	<h1>New regimen change</h1>
	<RegimenForm
		at={data.now}
		intakes={data.intakes}
		meds={data.meds}
		error={form?.message}
		cancelHref="/"
	/>
</main>
