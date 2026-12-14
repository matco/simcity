import {afterEach, mock, test} from 'node:test';
import assert from 'node:assert/strict';

const events = {};
globalThis.window = {
	matchMedia: () => ({matches: false}),
	addEventListener: (name, listener) => events[name] = listener
};
const {Router} = await import('../../main/webapp/js/router.js');
const {Ingredients} = await import('../../main/webapp/js/ingredients.js');
delete globalThis.window;

afterEach(() => {
	mock.restoreAll();
	delete globalThis.location;
	delete globalThis.history;
});

test('routes handle unknown IDs, empty state and Back/Forward without adding history', () => {
	const metal = {id: 'metal', name: 'Metal'};
	const pushes = [];
	globalThis.location = {hash: ''};
	globalThis.history = {pushState(state, title, hash) { pushes.push(hash); location.hash = hash; }};
	mock.method(Ingredients, 'GetIngredients', () => [metal]);
	const open = mock.method(Ingredients, 'Open', () => {});
	const close = mock.method(Ingredients, 'Close', () => {});
	for(const hash of ['', '#ingredient=missing', '#hasOwnProperty=oops', '#ingredient=']) {
		location.hash = hash;
		events.hashchange();
	}
	assert.equal(close.mock.callCount(), 4);
	assert.equal(open.mock.callCount(), 0);
	Router.SelectIngredient(metal);
	assert.equal(location.hash, '#ingredient=metal');
	assert.deepEqual(open.mock.calls[0].arguments, ['metal']);
	location.hash = '';
	events.popstate();
	assert.equal(close.mock.callCount(), 5);
	location.hash = '#ingredient=metal';
	events.popstate();
	assert.deepEqual(open.mock.calls[1].arguments, ['metal']);
	assert.deepEqual(pushes, ['#ingredient=metal']);
});
