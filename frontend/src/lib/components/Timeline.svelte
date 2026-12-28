<script lang="ts">
	import { dateOf, daysBetween, shortDate, timeOf } from '#lib/dates.ts';
	import type { DevelopmentPoint } from '#lib/development.ts';
	import type { TimelineEntry } from '#lib/entries.ts';
	import { habitLabel } from '#lib/habits.ts';
	import { labelLines } from '#lib/regimen.ts';
	import { symptomLabel, symptomLabelText } from '#lib/symptoms.ts';
	import DevelopmentGraph from './DevelopmentGraph.svelte';

	type Props = {
		entries: TimelineEntry[];
		development: DevelopmentPoint[];
		today: string;
		selectedId: number | null;
		selectedDay: string | null;
	};
	let { entries, development, today, selectedId, selectedDay }: Props = $props();

	const days = $derived.by(() => {
		const byDate = Map.groupBy(entries, (entry) => dateOf(entry.occurredAt));
		return daysBetween(dateOf(entries[0].occurredAt), today).map((date) => ({
			date,
			regimens: byDate.get(date)?.filter((entry) => entry.type === 'REGIMEN') ?? [],
			symptoms: byDate.get(date)?.find((entry) => entry.type === 'SYMPTOM'),
			habits: byDate.get(date)?.find((entry) => entry.type === 'HABIT')
		}));
	});

	const regimenDays = $derived(
		new Set(days.filter((day) => day.regimens.length > 0).map((day) => day.date))
	);

	let scroller: HTMLElement;

	// Show the selected entry or day, or today when nothing is selected.
	$effect(() => {
		const selector = selectedId
			? `[data-entry="${selectedId}"]`
			: selectedDay && `[data-day="${selectedDay}"]`;
		const marker = selector && scroller.querySelector<HTMLElement>(selector);
		if (marker) {
			const { left, width } = marker.getBoundingClientRect();
			const view = scroller.getBoundingClientRect();
			if (left < view.left || left + width > view.right) {
				scroller.scrollLeft += left - view.left - (view.width - width) / 2;
			}
		} else if (!selector) {
			scroller.scrollLeft = scroller.scrollWidth;
		}
	});
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex (a scrolling area must be reachable by keyboard) -->
<div class="timeline" role="region" aria-label="Timeline" tabindex="0" bind:this={scroller}>
	{#if development.length > 0}
		<DevelopmentGraph
			points={development}
			days={days.map((day) => day.date)}
			{regimenDays}
			{selectedDay}
		/>
	{/if}
	<ol>
		{#each days as day, index (day.date)}
			<li>
				<div class="labels">
					{#each day.regimens as entry (entry.id)}
						<a
							href="/?entry={entry.id}"
							data-entry={entry.id}
							data-sveltekit-noscroll
							aria-current={entry.id === selectedId ? 'true' : undefined}
							aria-label="Regimen change {shortDate(day.date)} {timeOf(entry.occurredAt)}: {labelLines(
								entry
							).join(', ')}"
						>
							{#if day.regimens.length > 1}<small>{timeOf(entry.occurredAt)}</small>{/if}
							{#each labelLines(entry) as line (line)}<span>{line}</span>{/each}
						</a>
					{/each}
				</div>
				<div class="line">
					{#if day.symptoms}
						<a
							class={['tick', { selected: day.symptoms.id === selectedId }]}
							href="/?entry={day.symptoms.id}"
							data-sveltekit-noscroll
							tabindex="-1"
							aria-hidden="true"><i></i></a
						>
					{/if}
					<!-- The label is the link for keyboards and screen readers. -->
					{#each day.regimens as entry (entry.id)}
						<a
							class={['box', { selected: entry.id === selectedId }]}
							href="/?entry={entry.id}"
							data-sveltekit-noscroll
							tabindex="-1"
							aria-hidden="true"><i></i></a
						>
					{/each}
				</div>
				<time datetime={day.date} class={{ quiet: day.regimens.length === 0 && !day.symptoms && !day.habits }}>
					{shortDate(day.date)}
					{#if index === 0 || day.date.endsWith('-01-01')}{day.date.slice(0, 4)}{/if}
				</time>
				<div class="labels below">
					{#if day.symptoms}
						{const entry = $derived(day.symptoms)}
						<a
							href="/?entry={entry.id}"
							data-entry={entry.id}
							data-sveltekit-noscroll
							aria-current={entry.id === selectedId ? 'true' : undefined}
							aria-label="Symptoms {shortDate(day.date)}: {symptomLabelText(entry)}"
						>
							{#each symptomLabel(entry) as line (line.group)}
								<span>
									{line.group}
									{#if 'text' in line}
										{line.text}
									{:else}
										<b class={{ worse: line.plus > 0 }}>+{line.plus}</b>
										<b class={{ better: line.minus > 0 }}>−{line.minus}</b>
									{/if}
								</span>
							{:else}
								<span>No change</span>
							{/each}
						</a>
					{/if}
				</div>
				{#if day.habits}
					{const entry = $derived(day.habits)}
					<div class="labels below">
						<a
							href="/?entry={entry.id}"
							data-entry={entry.id}
							data-sveltekit-noscroll
							aria-current={entry.id === selectedId ? 'true' : undefined}
							aria-label="Habits {shortDate(day.date)}: {habitLabel(entry).join(', ')}"
						>
							<i class="square"></i>
							{#each habitLabel(entry) as line (line)}<span>{line}</span>{/each}
						</a>
					</div>
				{/if}
			</li>
		{/each}
	</ol>
</div>

<style>
	.timeline {
		overflow-x: auto;
		padding-block: 0.5rem;
		border-block: 1px solid var(--border);
	}

	/* Every day shares the same rows, so the line stays level whatever the labels take up. */
	ol {
		display: grid;
		grid-template-rows: 1fr repeat(4, auto);
		grid-auto-columns: 7.5rem;
		grid-auto-flow: column;
		width: max-content;
		margin: 0;
		padding: 0;
		list-style: none;
	}

	li {
		display: grid;
		grid-row: span 5;
		grid-template-rows: subgrid;
		min-width: 0;
	}

	.labels {
		display: flex;
		flex-direction: column;
		justify-content: end;
		gap: 0.25rem;
		padding: 0.25rem;
	}

	.below {
		justify-content: start;
	}

	.square {
		width: 0.75rem;
		height: 0.75rem;
		margin-bottom: 0.25rem;
		background: currentColor;
	}

	[aria-current] .square {
		background: var(--accent);
	}

	b {
		font-weight: inherit;
	}

	.worse,
	.better {
		font-weight: 600;
	}

	.worse {
		color: var(--worse);
	}

	.better {
		color: var(--better);
	}

	.labels a {
		display: grid;
		justify-items: center;
		padding: 0.25rem;
		border-radius: 0.375rem;
		color: inherit;
		font-size: 0.8125rem;
		font-variant-numeric: tabular-nums;
		line-height: 1.35;
		text-decoration: none;
	}

	.labels a:hover {
		background: var(--hover);
	}

	.labels a[aria-current] {
		background: var(--selected);
	}

	.line {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 0.375rem;
		height: 1.75rem;
		background: linear-gradient(currentColor, currentColor) center / 100% 1px no-repeat;
	}

	.box {
		display: grid;
		place-items: center;
		width: 1.125rem;
		height: 1.125rem;
		border: 2px solid currentColor;
		background: Canvas;
		color: inherit;
	}

	.box i {
		width: 0.375rem;
		height: 0.375rem;
		border-radius: 50%;
		background: currentColor;
	}

	/* The link is wider than the tick, to be easier to hit. */
	.tick {
		display: grid;
		place-items: center;
		width: 1.125rem;
		height: 100%;
		color: inherit;
	}

	.tick i {
		width: 2px;
		height: 1.125rem;
		background: currentColor;
	}

	.tick.selected i {
		width: 4px;
	}

	.tick.selected,
	.box.selected {
		color: var(--accent);
	}

	time {
		font-size: 0.75rem;
		text-align: center;
	}

	.quiet {
		color: var(--quiet);
	}
</style>
