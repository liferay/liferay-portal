import {updateSearchParams} from '../utis';

describe('updateSearchParams', () => {
	beforeEach(() => {
		window.history.replaceState(
			{path: '/web/workspace/connect', senna: true},
			'',
			'/web/workspace/connect?id=1'
		);
	});

	it('sets the param and keeps the others', () => {
		updateSearchParams('stepIndex', 2);

		expect(window.location.pathname).toBe('/web/workspace/connect');
		expect(window.location.search).toBe('?id=1&stepIndex=2');
	});

	it('keeps the history state of the entry', () => {
		updateSearchParams('dataSourceId', '123');

		expect(window.history.state).toEqual({
			path: '/web/workspace/connect',
			senna: true,
		});
	});

	it('does not add a history entry', () => {
		const length = window.history.length;

		updateSearchParams('stepIndex', 1);

		expect(window.history.length).toBe(length);
	});
});
