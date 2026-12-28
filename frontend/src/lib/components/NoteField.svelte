<script lang="ts">
	type Props = { note: string | undefined; about: string };
	let { note = $bindable(), about }: Props = $props();
</script>

{#if note === undefined}
	<button type="button" aria-label="Add note on {about}" onclick={() => (note = '')}>
		Add note
	</button>
{:else}
	<textarea rows="2" aria-label="Note on {about}" bind:value={note}></textarea>
{/if}

<style>
	textarea {
		display: block;
		box-sizing: border-box;
		width: 100%;
		max-width: 40rem;
	}
</style>
