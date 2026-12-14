import {afterEach, beforeEach, mock, test} from 'node:test';
import assert from 'node:assert/strict';

globalThis.window = {matchMedia: () => ({matches: false})};
const {Ingredients} = await import('../../main/webapp/js/ingredients.js');
delete globalThis.window;

let panel;
let alerts;
beforeEach(() => {
	panel = {style: {}};
	alerts = [];
	globalThis.document = {baseURI: 'https://example.test/', getElementById: () => panel};
	globalThis.alert = message => alerts.push(message);
});

afterEach(() => {
	Ingredients.Close();
	mock.restoreAll();
	delete globalThis.document;
	delete globalThis.alert;
});

test('opening another ingredient aborts the previous fetch', async () => {
	const signals = [];
	mock.method(globalThis, 'fetch', (url, {signal}) => {
		signals.push(signal);
		return new Promise((resolve, reject) => signal.addEventListener('abort', () => reject(signal.reason), {once: true}));
	});
	const first = Ingredients.Open('metal');
	const second = Ingredients.Open('wood');
	assert.equal(signals[0].aborted, true);
	assert.equal(signals[1].aborted, false);
	Ingredients.Close();
	await Promise.all([first, second]);
	assert.equal(signals[1].aborted, true);
	assert.deepEqual(alerts, []);
});

test('closing aborts a request while its response body is loading', async () => {
	const body = Promise.withResolvers();
	const reading = Promise.withResolvers();
	let signal;
	mock.method(globalThis, 'fetch', async (url, options) => {
		signal = options.signal;
		return {ok: true, json() { reading.resolve(); return body.promise; }};
	});
	const pending = Ingredients.Open('metal');
	await reading.promise;
	Ingredients.Close();
	body.resolve({id: 'metal', name: 'Metal', dependencies: []});
	await pending;
	assert.equal(signal.aborted, true);
	assert.equal(panel.style.display, 'none');
	assert.deepEqual(alerts, []);
});

test('genuine request failures still alert', async () => {
	mock.method(console, 'error', () => {});
	mock.method(globalThis, 'fetch', async () => { throw new Error('Network failed'); });
	await Ingredients.Open('metal');
	assert.deepEqual(alerts, ['Unable to retrieve ingredient']);
});
