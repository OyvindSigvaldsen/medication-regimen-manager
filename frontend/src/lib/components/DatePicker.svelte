<script lang="ts">
	import { goto } from '$app/navigation';

	type Props = {
		date: string;
		today: string;
		/** The page to open another date on, such as "/symptoms". */
		path: string;
		/** Whether the form has something that would be lost. */
		touched: boolean;
	};
	let { date, today, path, touched = $bindable() }: Props = $props();

	function open(event: Event & { currentTarget: HTMLInputElement }) {
		const input = event.currentTarget;
		if (input.value === '' || !input.checkValidity()) return;
		if (touched && !confirm('Open another date? What you filled in here is not saved.')) {
			input.value = date;
			return;
		}
		touched = false;
		goto(`${path}/${input.value}`);
	}
</script>

<label>
	Date
	<input type="date" required max={today} value={date} onchange={open} />
</label>

<style>
	label {
		display: grid;
		justify-items: start;
		gap: 0.2rem;
		margin-bottom: 1.5rem;
		font-size: 0.875rem;
	}
</style>
