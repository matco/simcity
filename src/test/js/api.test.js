import {afterEach, beforeEach, mock, test} from 'node:test';
import assert from 'node:assert/strict';
import {fetchJson} from '../../main/webapp/js/tools/api.js';

beforeEach(() => {
	globalThis.document = {baseURI: 'https://example.test/'};
});

afterEach(() => {
	mock.restoreAll();
	delete globalThis.document;
});

test('API URLs stay inside root and non-root application contexts', async () => {
	const urls = [];
	mock.method(globalThis, 'fetch', async url => {
		urls.push(url.href);
		return {ok: true, json: async () => []};
	});
	for(const baseURI of ['https://example.test/', 'https://example.test/simcity/']) {
		document.baseURI = baseURI;
		await fetchJson('ingredient');
		assert.equal(urls.at(-1), baseURI + 'api/ingredient');
		await fetchJson('ingredient/metal/dependencies');
		assert.equal(urls.at(-1), baseURI + 'api/ingredient/metal/dependencies');
	}
});

test('HTTP failures are rejected before parsing the error body', async () => {
	mock.method(globalThis, 'fetch', async () => ({ok: false, status: 500}));
	await assert.rejects(fetchJson('ingredient'), /HTTP 500/);
});

test('JSON requests forward the cancellation signal and return the body', async () => {
	const controller = new AbortController();
	const payload = [{id: 'metal', name: 'Metal'}];
	mock.method(globalThis, 'fetch', async (url, {signal}) => {
		assert.equal(signal, controller.signal);
		return {ok: true, json: async () => payload};
	});
	assert.equal(await fetchJson('ingredient', controller.signal), payload);
});
