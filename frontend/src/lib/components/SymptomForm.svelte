<script lang="ts">
	import { enhance } from '$app/forms';
	import { request } from '#lib/request.ts';
	import {
		byGroup,
		latestChange,
		severityNames,
		startSeverities,
		steps,
		type Change,
		type StartSeverity,
		type Step,
		type Symptom,
		type SymptomFormData,
		type SymptomGroup,
		type SymptomState
	} from '#lib/symptoms.ts';
	import NoteField from './NoteField.svelte';
	import TwoSectionDropdown from './TwoSectionDropdown.svelte';

	type Props = {
		date: string;
		data: SymptomFormData;
		groups: SymptomGroup[];
		action?: string;
		error?: string;
		cancelHref: string;
		touched?: boolean;
	};

	type Answer = { state: SymptomState; change: Step | 'STOPPED' | null; note: string | undefined };
	type Start = {
		id: number;
		name: string;
		group: string;
		severity: StartSeverity | null;
		existing: boolean;
		returned: boolean;
		note: string | undefined;
	};

	let { touched = $bindable(false), ...props }: Props = $props();
	// The form works on its own copy. The page creates a new form for each entry.
	// svelte-ignore state_referenced_locally
	const { date, data, action, cancelHref } = props;
	const saved = new Map(data.entry?.changes.map((line) => [line.symptom.id, line]));

	// svelte-ignore state_referenced_locally
	let groups = $state(structuredClone(props.groups));
	let answers = $state<Answer[]>(
		data.before
			.filter((state) => state.active)
			.map((state) => {
				const line = saved.get(state.symptom.id);
				return {
					state,
					change: (line?.change as Step | 'STOPPED' | undefined) ?? null,
					note: line?.note ?? undefined
				};
			})
	);
	const latest = new Map(data.before.map((state) => [state.symptom.id, state.lastChange]));
	let starts = $state<Start[]>(
		(data.entry?.changes ?? [])
			.filter((line) => line.change === 'STARTED_NEW' || line.change === 'STARTED_EXISTING')
			.map((line) => ({
				id: line.symptom.id,
				name: line.symptom.name,
				group: line.symptom.group,
				severity: line.after as StartSeverity,
				existing: line.change === 'STARTED_EXISTING',
				returned: line.returned,
				note: line.note ?? undefined
			}))
	);
	let entryNote = $state(data.entry?.note ?? '');
	// svelte-ignore state_referenced_locally
	let groupId = $state(props.groups[0].id);
	let saving = $state(false);

	const group = $derived(groups.find((g) => g.id === groupId)!);
	const answerById = $derived(new Map(answers.map((answer) => [answer.state.symptom.id, answer])));
	const answerGroups = $derived(
		byGroup(answers.map((answer) => ({ answer, symptom: answer.state.symptom })))
	);
	const unanswered = $derived(answers.filter((answer) => answer.change === null).length);

	const payload = $derived.by(() => {
		const changes: {
			symptomId: number;
			change: Change;
			startSeverity?: StartSeverity | null;
			note?: string;
		}[] = [];
		for (const { state, change, note } of answers) {
			if (change) changes.push({ symptomId: state.symptom.id, change, note });
		}
		for (const { id, severity, existing, note } of starts) {
			const change = existing ? 'STARTED_EXISTING' : 'STARTED_NEW';
			changes.push({ symptomId: id, change, startSeverity: severity, note });
		}
		return JSON.stringify({ date, note: entryNote, changes });
	});

	const isTracked = (id: number) => {
		const answer = answerById.get(id);
		return answer ? answer.change !== 'STOPPED' : starts.some((start) => start.id === id);
	};

	function toggle(id: number) {
		touched = true;
		const answer = answerById.get(id);
		if (answer) {
			answer.change = answer.change === 'STOPPED' ? null : 'STOPPED';
		} else if (isTracked(id)) {
			starts = starts.filter((start) => start.id !== id);
		} else {
			const { name } = group.symptoms.find((symptom) => symptom.id === id)!;
			const returned = latest.get(id) === 'REMISSION';
			starts.push({
				id,
				name,
				group: group.name,
				severity: null,
				// Starting again after stopping usually means correcting the severity.
				existing: !returned && (data.first || latest.get(id) === 'STOPPED'),
				returned,
				note: undefined
			});
		}
	}

	function noChangeForTheRest() {
		touched = true;
		for (const answer of answers) answer.change ??= 'NO_CHANGE';
	}

	async function addOwn(name: string) {
		const target = group;
		const result = await request('/symptoms/own', {
			method: 'POST',
			body: JSON.stringify({ groupId: target.id, name })
		});
		if (typeof result === 'string') return result;
		const symptom: Symptom = await result.json();
		target.symptoms.push(symptom);
		if (group.id === target.id) toggle(symptom.id);
	}

	async function deleteOwn(id: number) {
		const target = group;
		const result = await request(`/symptoms/own?id=${id}`, { method: 'DELETE' });
		if (typeof result === 'string') return result;
		target.symptoms = target.symptoms.filter((symptom) => symptom.id !== id);
		starts = starts.filter((start) => start.id !== id);
	}
</script>

<form
	method="POST"
	{action}
	oninput={() => (touched = true)}
	{@attach enhance(() => {
		saving = true;
		return async ({ update }) => {
			await update({ reset: false });
			saving = false;
		};
	})}
>
	<input type="hidden" name="symptoms" value={payload} />

	{#if answers.length > 0}
		<section aria-labelledby="changes-title">
			<div class="title">
				<h2 id="changes-title">How has it changed since the last answer?</h2>
				<button type="button" disabled={unanswered === 0} onclick={noChangeForTheRest}>
					No change for the rest
				</button>
			</div>
			{#each answerGroups as [name, rows] (name)}
				<h3>{name}</h3>
				{#each rows as { answer, symptom } (symptom.id)}
					<fieldset>
						<legend>{symptom.name}</legend>
						<p class="quiet">
							{severityNames[answer.state.severity]} before this. Latest: {latestChange(
								answer.state
							)}
						</p>
						{#if answer.change === 'STOPPED'}
							<p>
								Will no longer be tracked.
								<button type="button" onclick={() => toggle(symptom.id)}>Keep tracking</button>
							</p>
						{:else}
							<div class="choices">
								{#each steps as step (step.value)}
									<label class="choice">
										<input
											type="radio"
											name="change-{symptom.id}"
											value={step.value}
											bind:group={answer.change}
										/>
										<span aria-hidden="true">{step.icon}</span>
										{step.label}
									</label>
								{/each}
							</div>
						{/if}
						{#if answer.change}
							<div class="extra">
								<NoteField bind:note={answer.note} about={symptom.name} />
								{#if answer.change !== 'STOPPED'}
									<button type="button" onclick={() => (answer.change = null)}>Clear answer</button>
								{/if}
							</div>
						{/if}
					</fieldset>
				{/each}
			{/each}
		</section>
	{/if}

	<section aria-labelledby="track-title">
		<h2 id="track-title">Symptoms to track</h2>
		<p class="quiet">Tick to start tracking, untick to stop.</p>
		<div class="picker">
			<label>
				Group
				<select bind:value={groupId}>
					{#each groups as { id, name } (id)}<option value={id}>{name}</option>{/each}
				</select>
			</label>
			{#key groupId}
				<TwoSectionDropdown
					label="Symptoms"
					items={group.symptoms}
					isTicked={isTracked}
					onToggle={toggle}
					onAdd={addOwn}
					onDelete={deleteOwn}
					hint="Name something unwanted, because worse always means more of it: “Poor sleep”, not “Good sleep”."
				/>
			{/key}
		</div>

		{#each starts as start (start.id)}
			<fieldset>
				<legend>{start.name} <span>{start.group}</span></legend>
				<div class="choices" role="radiogroup" aria-label="Severity of {start.name} now">
					{#each startSeverities as severity (severity)}
						<label class="choice">
							<input
								type="radio"
								required
								name="severity-{start.id}"
								value={severity}
								bind:group={start.severity}
							/>
							{severityNames[severity]}
						</label>
					{/each}
				</div>
				{#if start.returned}
					<p class="quiet">Was in remission, so this counts as returned.</p>
				{:else}
					<label class="check">
						<input type="checkbox" bind:checked={start.existing} />
						I already had this symptom
					</label>
				{/if}
				<div class="extra">
					<NoteField bind:note={start.note} about={start.name} />
					<button type="button" onclick={() => toggle(start.id)}>Remove</button>
				</div>
			</fieldset>
		{/each}
	</section>

	<label class="entry-note">
		Note for the whole entry
		<textarea rows="2" bind:value={entryNote}></textarea>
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
		min-width: 0;
	}

	h2,
	h3,
	p {
		margin: 0;
	}

	h2 {
		font-size: 1rem;
	}

	h3 {
		margin-top: 1rem;
		font-size: 0.9375rem;
	}

	fieldset {
		display: grid;
		gap: 0.5rem;
		min-width: 0;
		margin: 0.5rem 0 0;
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

	.title,
	.choices,
	.extra,
	.picker,
	.actions {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: 0.5rem;
	}

	.title {
		justify-content: space-between;
	}

	.picker {
		align-items: start;
		margin: 0.5rem 0 1rem;
	}

	.picker :global(details) {
		margin-top: 1.5rem;
	}

	.picker label,
	.entry-note {
		display: grid;
		gap: 0.2rem;
		font-size: 0.875rem;
	}

	.check input {
		width: 1rem;
		height: 1rem;
		margin: 0;
	}

	.check {
		display: flex;
		align-items: center;
		gap: 0.5rem;
	}

	textarea {
		box-sizing: border-box;
		width: 100%;
		max-width: 40rem;
	}

	.actions {
		gap: 1rem;
	}
</style>
