export function updateSearchParams(
	key: string,
	value: number | string | undefined
) {
	const params = new URLSearchParams(window.location.search);

	params.set(key, String(value));

	// Keep the history state, so the single page application can still
	// navigate back to this entry without reloading the page.

	window.history.replaceState(
		window.history.state,
		'',
		`${window.location.pathname}?${params.toString()}`
	);
}
