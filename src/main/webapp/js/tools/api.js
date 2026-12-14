export async function fetchJson(path, signal) {
	const response = await fetch(new URL(`api/${path}`, document.baseURI), {signal});
	if(!response.ok) {
		throw new Error(`Request failed with HTTP ${response.status}`);
	}
	return response.json();
}
