import {
	isHttpURL,
	removeUriQueryParam,
	setUriFilterValues,
	setUriQueryValue,
	setUriQueryValues,
} from '../url';
import {Map, Set} from 'immutable';

describe('setUriFilterValues', () => {
	it('should add filter queries to url and return as a string', () => {
		const mockFilterBy = new Map({
			biz: new Set(['buz']),
			foo: new Set(['bar', 'baz']),
		});

		const url = 'http://www.liferay.com';

		expect(setUriFilterValues(mockFilterBy, url)).toBe(
			'/?biz=buz&foo=bar%2Cbaz'
		);
	});
});

describe('setUriFilterValues', () => {
	it('should set the uri filter params from the filterBy Map', () => {
		const url = 'http://www.liferay.com';

		const mockFilterBy = new Map({
			devices: new Set(['desktop', 'mobile']),
			foo: new Set(['bar']),
		});

		expect(setUriFilterValues(mockFilterBy, url)).toBe(
			'/?devices=desktop%2Cmobile&foo=bar'
		);
	});
});

describe('setUriQueryValue', () => {
	it('should add query to url and return as a string', () => {
		const url = 'http://www.liferay.com';

		expect(setUriQueryValue(url, 'foo', 'bar')).toBe('/?foo=bar');

		expect(setUriQueryValue(url, 'foo')).toBe('/');
	});
});

describe('setUriQueryValues', () => {
	it('should add multiple queries to url and return as a string', () => {
		const url = 'http://www.liferay.com';

		expect(setUriQueryValues({baz: 'qux', foo: 'bar'}, url)).toBe(
			'/?baz=qux&foo=bar'
		);
	});
});

describe('removeUriQueryParam', () => {
	it('should remove uri query param', () => {
		const href =
			'http://localhost:3000/project/33551/touchpoints/?sortField=views';
		const name = 'sortField';
		const removeURI = removeUriQueryParam(href, name);

		expect(removeURI).toEqual('/project/33551/touchpoints/');
	});
});

describe('isHttpURL', () => {
	it.each([
		'http://www.liferay.com',
		'https://www.liferay.com/page?a=b#c',
		'HTTPS://www.liferay.com',
	])('returns true for %s', (value) => {
		expect(isHttpURL(value)).toBe(true);
	});

	it.each([
		'javascript:alert(1)',
		'JavaScript:alert(1)',
		' javascript:alert(1)',
		'java\tscript:alert(1)',
		'data:text/html,<script>alert(1)</script>',
		'ftp://www.liferay.com',
	])('returns false for %s', (value) => {
		expect(isHttpURL(value)).toBe(false);
	});

	it.each(['/relative/path', ''])(
		'returns false for the relative value "%s"',
		(value) => {
			expect(isHttpURL(value)).toBe(false);
		}
	);

	it.each([undefined, null, 1])(
		'returns false for the non-string value %p',
		(value) => {
			expect(isHttpURL(value)).toBe(false);
		}
	);
});
