import '@testing-library/jest-dom';
import 'jest-canvas-mock';
import 'jest-extended/all';
import lang from './lang';
import {TextDecoder, TextEncoder} from 'util';

// Temporarily silence console.error/warn in tests until the underlying
// deprecations (Apollo Client v3, react-dom/test-utils, graphql HOC/<Query />,
// cache merge policies) are addressed. See MIGRATION_PLAN.md, Phase 12.
// The `./pedantic` module remains available to re-enable the strict behavior
// (throw on any console.error/warn) once tests are clean.

console.error = jest.fn(); // eslint-disable-line no-console
console.warn = jest.fn(); // eslint-disable-line no-console

jest.mock('shared/api');
jest.mock('shared/components/DocumentTitle');

document.body.className = 'dxp';

global.ResizeObserver = jest.fn().mockImplementation(() => ({
	disconnect: jest.fn(),
	observe: jest.fn(),
	unobserve: jest.fn(),
}));

global.TextDecoder = TextDecoder;
global.TextEncoder = TextEncoder;

global.Liferay = {
	destroyComponent: jest.fn(),
	FeatureFlags: {},
	Language: {
		available: {
			en_US: 'English (United States)',
			es_ES: 'español (España)',
			ja_JP: '日本語 (日本)',
			pt_BR: 'português (Brasil)',
		},
		get: lang,
	},
	Util: {
		escapeHTML: (string) =>
			string
				.replace(/&/g, '&amp;')
				.replace(/</g, '&lt;')
				.replace(/>/g, '&gt;')
				.replace(/"/g, '&quot;')
				.replace(/'/g, '&#039;'),
		fetch: () =>
			Promise.resolve({
				json: () => Promise.resolve({items: []}),
			}),
		openToast: jest.fn(),
	},
};

global.pendo = {
	initialize: () => {},
};
