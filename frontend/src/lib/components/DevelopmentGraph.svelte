<script lang="ts">
	import { shortDate } from '#lib/dates.ts';
	import { dayLines, describeMove, isRecorded, type DevelopmentPoint } from '#lib/development.ts';

	type Props = {
		points: DevelopmentPoint[];
		/** Every day on the timeline. It can begin before the line does. */
		days: string[];
		regimenDays: Set<string>;
		selectedDay: string | null;
	};
	let { points, days, regimenDays, selectedDay }: Props = $props();

	// One unit is 1/16 rem, so that a day is exactly as wide as on the timeline below.
	const DAY = 120;
	const HEIGHT = 176;
	/** Kept free at the top and bottom, for the words Better and Worse. */
	const BAND = 28;
	/** Small changes should look small, so the scale always covers at least this many points. */
	const MIN_SPAN = 12;

	const offset = $derived(days.indexOf(points[0].date));
	const scale = $derived.by(() => {
		const totals = points.map((point) => point.total);
		const low = Math.min(0, ...totals);
		const high = Math.max(0, ...totals);
		const spare = Math.max(0, MIN_SPAN - (high - low)) / 2;
		const top = high + spare;
		const span = high - low + 2 * spare;
		return (total: number) => BAND + ((top - total) / span) * (HEIGHT - 2 * BAND);
	});
	const marks = $derived(
		points.map((point, index) => ({
			point,
			x: (offset + index + 0.5) * DAY,
			y: scale(point.total)
		}))
	);
	const width = $derived(days.length * DAY);
	// Only one day is in the tab order. The arrow keys move between the others.
	const tabDay = $derived(
		points.some((point) => point.date === selectedDay) ? selectedDay : points.at(-1)!.date
	);

	function onkeydown(event: KeyboardEvent) {
		const day = (event.target as HTMLElement).closest('a');
		const target =
			event.key === 'ArrowLeft'
				? day?.previousElementSibling
				: event.key === 'ArrowRight'
					? day?.nextElementSibling
					: null;
		if (!(target instanceof HTMLElement)) return;
		event.preventDefault();
		target.focus();
	}
</script>

<div class="graph" style:width="{width / 16}rem" style:height="{HEIGHT / 16}rem">
	<svg viewBox="0 0 {width} {HEIGHT}" aria-hidden="true">
		<line class="zero" x1="0" x2={width} y1={scale(0)} y2={scale(0)} />
		{#each days as day, index (day)}
			{#if regimenDays.has(day)}
				{const x = $derived((index + 0.5) * DAY)}
				<line class="regimen" x1={x} x2={x} y1="0" y2={HEIGHT} />
			{/if}
		{/each}
		<polyline points={marks.map(({ x, y }) => `${x},${y}`).join(' ')} />
		{#each marks as { point, x, y } (point.date)}
			<circle
				cx={x}
				cy={y}
				r={point.date === selectedDay ? 7 : 5}
				class={{ hollow: !isRecorded(point) }}
			/>
		{/each}
	</svg>

	<div class="axis" aria-hidden="true">
		<span style:top="0">↑ Better</span>
		<span style:bottom="0">↓ Worse</span>
	</div>

	<!-- Every day would otherwise be loaded as the pointer crosses the graph. -->
	<!-- svelte-ignore a11y_no_noninteractive_element_interactions (arrow keys move between the links) -->
	<nav
		aria-label="Development by day. Use the left and right arrow keys."
		data-sveltekit-preload-data="tap"
		{onkeydown}
	>
		{#each marks as { point, x, y } (point.date)}
			<a
				href="/?day={point.date}"
				data-day={point.date}
				data-sveltekit-noscroll
				tabindex={point.date === tabDay ? 0 : -1}
				aria-current={point.date === selectedDay ? 'true' : undefined}
				aria-label="{shortDate(point.date)}: {dayLines(point)
					.map(({ value, label }) => `${label} ${value}`)
					.join(', ') || 'no entry'}. {describeMove(point)}."
				style:left="{(x - DAY / 2) / 16}rem"
			>
				<span class={['tip', { low: y < HEIGHT / 2 }]}>
					{#each dayLines(point) as { value, label } (label)}
						<span><b>{value}</b> {label}</span>
					{:else}
						<span>No entry</span>
					{/each}
					<span class="quiet">{shortDate(point.date)}</span>
				</span>
			</a>
		{/each}
	</nav>
</div>

<style>
	.graph {
		position: relative;
	}

	svg {
		display: block;
		width: 100%;
		height: 100%;
	}

	.zero {
		stroke: var(--border);
	}

	.regimen {
		stroke: var(--quiet);
	}

	polyline {
		fill: none;
		stroke: var(--accent);
		stroke-width: 2;
		stroke-linejoin: round;
	}

	/* The ring in the page colour keeps a point apart from the lines behind it. */
	circle {
		fill: var(--accent);
		stroke: Canvas;
		stroke-width: 2;
	}

	.hollow {
		fill: Canvas;
		stroke: var(--accent);
	}

	/* Sits on top of the drawing and stays at the left edge while the days scroll by. */
	.axis {
		position: sticky;
		left: 0;
		width: 0;
		height: 100%;
		margin-top: -11rem;
	}

	.axis span {
		position: absolute;
		left: 0;
		padding-right: 0.25rem;
		background: Canvas;
		color: var(--quiet);
		font-size: 0.75rem;
		white-space: nowrap;
	}

	nav a {
		position: absolute;
		top: 0;
		box-sizing: border-box;
		width: 7.5rem;
		height: 100%;
		border-radius: 0.375rem;
		color: inherit;
		text-decoration: none;
	}

	nav a:focus-visible {
		outline-offset: -2px;
	}

	nav a[aria-current] {
		background: color-mix(in srgb, var(--accent) 12%, transparent);
	}

	/* The crosshair on the day under the pointer. */
	nav a:hover::before,
	nav a:focus-visible::before {
		position: absolute;
		inset: 0 auto 0 50%;
		border-left: 1px solid var(--accent);
		content: '';
	}

	/* Shown on the side of the graph where the point is not. */
	.tip {
		position: absolute;
		top: 0.125rem;
		left: 50%;
		display: none;
		padding: 0.25rem 0.5rem;
		border: 1px solid var(--border);
		border-radius: 0.375rem;
		background: Canvas;
		font-size: 0.75rem;
		font-variant-numeric: tabular-nums;
		line-height: 1.35;
		white-space: nowrap;
		transform: translateX(-50%);
	}

	.tip.low {
		top: auto;
		bottom: 0.125rem;
	}

	nav a:hover .tip,
	nav a:focus-visible .tip {
		display: grid;
	}
</style>
