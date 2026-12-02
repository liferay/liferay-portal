/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {waitFor} from '@testing-library/react';

import '../../src/main/resources/META-INF/resources/js/client/liferay';
import {
	FromParameters,
	FromUserAgentApplication,
	OAuth2Client,
} from '../../src/main/resources/META-INF/resources/js/client/OAuth2Client';

const clientId = Math.random().toString(36).substring(2);
const fetchMock = fetch as any;

function createClient(resource?: string | Array<string>) {
	return FromParameters({
		authorizeURL: '/o/oauth2/authorize',
		clientId,
		homePageURL: getRandomURL(),
		redirectURIs: [`${window.location.origin}/o/oauth2/redirect`],
		resource,
		tokenURL: '/o/oauth2/token',
	});
}

async function fetchWithNewToken(
	accessToken: string,
	oAuth2Client: OAuth2Client
) {
	fetchMock.mockResponseOnce(
		JSON.stringify({access_token: accessToken, expires_in: 60})
	);
	fetchMock.mockResponseOnce('');

	const response = oAuth2Client.fetch('/api');

	const iframe = await findIframe();

	reply(iframe, getState(iframe));

	await response;

	iframe.remove();

	return getAuthorizationHeader();
}

async function findIframe() {
	await waitFor(() =>
		expect(document.querySelector('iframe')).not.toBeNull()
	);

	return document.querySelector('iframe') as HTMLIFrameElement;
}

function getAuthorizationHeader() {
	const [, init] = fetchMock.mock.calls[fetchMock.mock.calls.length - 1];

	return init.headers.Authorization;
}

function getRandomURL() {
	return `http://${Math.random().toString(36).substring(2)}.example.com`;
}

function getState(iframe: HTMLIFrameElement) {
	return new URL(iframe.src, window.location.origin).searchParams.get(
		'state'
	);
}

function getTokenRequestBody(): URLSearchParams {
	const [, init] = fetchMock.mock.calls[fetchMock.mock.calls.length - 1];

	return init.body as URLSearchParams;
}

function mockSessionStorage() {
	const items = new Map<string, string>();

	(Liferay.Util as any).SessionStorage = {
		TYPES: {NECESSARY: 'NECESSARY'},
		getItem: (key: string) => items.get(key) ?? null,
		setItem: (key: string, value: string) => {
			items.set(key, value);
		},
	};
}

function reply(iframe: HTMLIFrameElement, state: string | null) {
	iframe.contentWindow!.dispatchEvent(
		new MessageEvent('message', {data: {code: 'code', state}})
	);
}

async function requestToken(oAuth2Client: OAuth2Client) {
	fetchMock.mockResponseOnce(JSON.stringify({access_token: 'token'}));

	await (oAuth2Client as any)._requestToken(
		'code-verifier',
		'code',
		`${window.location.origin}/o/oauth2/redirect`
	);

	return getTokenRequestBody();
}

describe('FromUserAgentApplication', () => {
	it('creates a client for a readable application', async () => {
		fetchMock.mockResponseOnce(
			JSON.stringify({
				client_id: clientId,
				homePageURL: 'http://localhost:8080',
			})
		);

		await expect(FromUserAgentApplication('erc')).resolves.toBeInstanceOf(
			OAuth2Client
		);
	});

	it('encodes the external reference code in the lookup', async () => {
		fetchMock.mockResponseOnce(
			JSON.stringify({
				client_id: clientId,
				homePageURL: 'http://localhost:8080',
			})
		);

		await FromUserAgentApplication('a&b#c');

		expect(fetchMock).toHaveBeenCalledWith(
			expect.stringContaining('externalReferenceCode=a%26b%23c')
		);
	});

	it('names the cause when the application endpoint fails', async () => {
		fetchMock.mockResponseOnce('', {status: 500});

		await expect(FromUserAgentApplication('erc')).rejects.toThrow(
			'Unable to get the application erc because the request failed with status 500'
		);
	});

	it('names the cause when the application is not readable', async () => {
		fetchMock.mockResponseOnce('', {status: 400});

		await expect(FromUserAgentApplication('erc')).rejects.toThrow(
			'No Application User Agent profile found for erc'
		);
	});
});

describe('resource', () => {
	const homePageURL = getRandomURL();

	afterEach(() => {
		delete (Liferay as any).OAuth2;
	});

	function mockApplication() {
		fetchMock.mockResponseOnce(
			JSON.stringify({client_id: clientId, homePageURL})
		);
	}

	function mockGlobalApplication() {
		(Liferay as any).OAuth2 = {
			getUserAgentApplication: () => ({
				clientId,
				homePageURL,
				redirectURIs: [`${window.location.origin}/o/oauth2/redirect`],
			}),
		};
	}

	it('defaults to the home page URL for a user agent application', async () => {
		mockApplication();

		const body = await requestToken(await FromUserAgentApplication('erc'));

		expect(body.getAll('resource')).toEqual([homePageURL]);
	});

	it('defaults to the home page URL for a global user agent application', async () => {
		mockGlobalApplication();

		const body = await requestToken(
			(Liferay as any).OAuth2Client.FromUserAgentApplication('erc')
		);

		expect(body.getAll('resource')).toEqual([homePageURL]);
	});

	it('sends the requested resources for a global user agent application', async () => {
		mockGlobalApplication();

		const mcpURL = `${getRandomURL()}/o/mcp`;

		const body = await requestToken(
			(Liferay as any).OAuth2Client.FromUserAgentApplication('erc', {
				resource: [homePageURL, mcpURL],
			})
		);

		expect(body.getAll('resource')).toEqual([homePageURL, mcpURL]);
	});

	it('still accepts a debug flag as the second argument', async () => {
		mockApplication();

		const body = await requestToken(
			await FromUserAgentApplication('erc', true)
		);

		expect(body.getAll('resource')).toEqual([homePageURL]);
	});

	it('sends every requested resource', async () => {
		mockApplication();

		const mcpURL = `${getRandomURL()}/o/mcp`;

		const body = await requestToken(
			await FromUserAgentApplication('erc', {
				resource: [homePageURL, mcpURL],
			})
		);

		expect(body.getAll('resource')).toEqual([homePageURL, mcpURL]);
	});

	it('sends no resource for an empty list', async () => {
		mockApplication();

		const body = await requestToken(
			await FromUserAgentApplication('erc', {resource: []})
		);

		expect(body.has('resource')).toBe(false);
	});

	it('sends no resource from parameters unless requested', async () => {
		const body = await requestToken(createClient());

		expect(body.has('resource')).toBe(false);
	});

	it('sends the resource from parameters', async () => {
		const body = await requestToken(createClient(homePageURL));

		expect(body.getAll('resource')).toEqual([homePageURL]);
	});
});

describe('session cache', () => {
	beforeEach(() => {
		mockSessionStorage();
	});

	afterEach(() => {
		delete (Liferay.Util as any).SessionStorage;

		document.body.innerHTML = '';
	});

	it('caches one token per set of resources', async () => {
		const homePageURL = getRandomURL();

		await expect(
			fetchWithNewToken('home-page-token', createClient([homePageURL]))
		).resolves.toBe('Bearer home-page-token');

		const mcpURL = `${getRandomURL()}/o/mcp`;

		await expect(
			fetchWithNewToken('mcp-token', createClient([homePageURL, mcpURL]))
		).resolves.toBe('Bearer mcp-token');

		fetchMock.mockResponseOnce('');

		await createClient([mcpURL, homePageURL]).fetch('/api');

		expect(getAuthorizationHeader()).toBe('Bearer mcp-token');
	});
});

describe('state', () => {
	beforeEach(() => {
		mockSessionStorage();
	});

	afterEach(() => {
		delete (Liferay.Util as any).SessionStorage;

		document.body.innerHTML = '';
	});

	it('sends an opaque state', async () => {
		createClient().fetch('/api');

		const iframe = await findIframe();

		expect(getState(iframe)).toMatch(/^[0-9a-f]{32}$/);
	});

	it('requests a token for a reply carrying the issued state', async () => {
		await expect(fetchWithNewToken('token', createClient())).resolves.toBe(
			'Bearer token'
		);
	});

	it('rejects a reply carrying another state', async () => {
		fetchMock.mockResponseOnce(
			JSON.stringify({access_token: 'token', expires_in: 60})
		);

		const response = createClient().fetch('/api');

		const iframe = await findIframe();

		reply(iframe, `${clientId}-${Liferay.authToken}-token`);

		await expect(response).rejects.toBe('state does not match');

		expect(fetchMock).not.toHaveBeenCalled();
	});
});
