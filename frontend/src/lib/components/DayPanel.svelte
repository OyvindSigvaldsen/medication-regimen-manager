<script lang="ts">
	import { longDate } from '#lib/dates.ts';
	import { describeMove, signed, type DevelopmentPoint } from '#lib/development.ts';

	type Props = {
		point: DevelopmentPoint;
		symptomEntryId?: number;
		habitEntryId?: number;
		earlierDay?: string;
		laterDay?: string;
	};
	let { point, symptomEntryId, habitEntryId, earlierDay, laterDay }: Props = $props();

	const rows = $derived([
		{ name: 'Symptoms', points: point.symptoms, entryId: symptomEntryId },
		{ name: 'Habits', points: point.habits, entryId: habitEntryId }
	]);
</script>

<section class="panel" aria-labelledby="panel-title">
	<header>
		<h2 id="panel-title">{longDate(point.date)} <span>Development</span></h2>
		<nav aria-label="Days">
			{#if earlierDay}
				<a href="/?day={earlierDay}" data-sveltekit-noscroll>← Day before</a>
			{/if}
			{#if laterDay}
				<a href="/?day={laterDay}" data-sveltekit-noscroll>Day after →</a>
			{/if}
		</nav>
	</header>

	<table>
		<thead>
			<tr><th scope="col">From</th><th scope="col">Points</th><th scope="col">Entry</th></tr>
		</thead>
		<tbody>
			{#each rows as { name, points, entryId } (name)}
				<tr>
					<th scope="row">{name}</th>
					<td>{points === null ? '–' : signed(points)}</td>
					<td>
						{#if entryId}
							<a href="/?entry={entryId}" data-sveltekit-noscroll>
								See the {name.toLowerCase()} entry
							</a>
						{:else}
							<span class="quiet">None on this day</span>
						{/if}
					</td>
				</tr>
			{/each}
		</tbody>
	</table>

	<p><strong>{describeMove(point)}.</strong></p>
	<p class="quiet">
		The points only show the direction and depend on how much you track. They have no medical
		meaning.
	</p>
</section>

<style>
	.panel {
		margin-top: 1rem;
		padding: 1rem;
		border: 1px solid var(--border);
		border-radius: 0.5rem;
	}

	header,
	nav {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 0.75rem;
	}

	header {
		justify-content: space-between;
		margin-bottom: 0.75rem;
	}

	h2 {
		margin: 0;
		font-size: 1.125rem;
	}

	h2 span {
		margin-left: 0.5rem;
		font-weight: normal;
	}

	table {
		border-collapse: collapse;
	}

	th,
	td {
		padding: 0.25rem 1.5rem 0.25rem 0;
		text-align: left;
	}

	thead th {
		color: var(--quiet);
		font-size: 0.875rem;
		font-weight: normal;
	}

	td:nth-child(2),
	th:nth-child(2) {
		font-variant-numeric: tabular-nums;
		text-align: right;
	}

	p {
		margin: 0.5rem 0 0;
	}

	p.quiet {
		font-size: 0.875rem;
	}
</style>
