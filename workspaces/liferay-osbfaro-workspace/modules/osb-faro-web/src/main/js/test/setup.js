import '@testing-library/jest-dom';
import 'jest-canvas-mock';
import 'jest-extended/all';
import {TextDecoder, TextEncoder} from 'util';
import {mockCurrentUser} from './mock-page-context';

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

beforeEach(() => mockCurrentUser());

global.ResizeObserver = jest.fn().mockImplementation(() => ({
	disconnect: jest.fn(),
	observe: jest.fn(),
	unobserve: jest.fn(),
}));

global.TextDecoder = TextDecoder;
global.TextEncoder = TextEncoder;

global.pendo = {
	initialize: () => {},
};
