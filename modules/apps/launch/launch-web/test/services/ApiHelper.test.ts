/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import fetch from 'jest-fetch-mock';

import ApiHelper from '../../src/main/resources/META-INF/resources/js/services/ApiHelper';

describe('ApiHelper', () => {
	const {location} = window;

	beforeAll(() => {
		delete (window as any).location;

		(window as any).location = {...location, reload: jest.fn()};
	});

	afterAll(() => {
		(window as any).location = location;
	});

	it('returns the data of the response', async () => {
		fetch.mockResponseOnce(JSON.stringify({id: 42}));

		const result = await ApiHelper.get('/o/launch-sets/42');

		expect(result).toEqual({data: {id: 42}, error: null});
	});

	it('sends JSON headers with the page language', async () => {
		fetch.mockResponseOnce(JSON.stringify({}));

		await ApiHelper.get('/o/launch-sets/42');

		const headers = new Headers(fetch.mock.calls[0][1]?.headers);

		expect(headers.get('Accept')).toBe('application/json');
		expect(headers.get('Accept-Language')).toBe('en-US');
		expect(headers.get('Content-Type')).toBe('application/json');
	});

	it('reloads the page when the session has expired', async () => {
		fetch.mockResponseOnce(JSON.stringify({title: 'Unauthorized'}), {
			status: 401,
		});

		const result = await ApiHelper.get('/o/launch-sets');

		expect(window.location.reload).toHaveBeenCalled();
		expect(result).toMatchObject({data: null, error: 'Unauthorized'});
	});

	it('returns empty data when the response has no content', async () => {
		fetch.mockResponseOnce('', {status: 204});

		const result = await ApiHelper.del('/o/launch-entries/1');

		expect(result).toEqual({data: {}, error: null});
	});

	describe('error message', () => {
		it('prefers the title of the error response', async () => {
			fetch.mockResponseOnce(
				JSON.stringify({message: 'Message', title: 'Title'}),
				{status: 400}
			);

			const result = await ApiHelper.post(
				'/o/launch-sets',
				{},
				{errorDefaultMessage: 'unable-to-create-a-launch'}
			);

			expect(result).toMatchObject({data: null, error: 'Title'});
		});

		it('uses the message of the error response when it has no title', async () => {
			fetch.mockResponseOnce(JSON.stringify({message: 'Message'}), {
				status: 400,
			});

			const result = await ApiHelper.patch(
				'/o/launch-sets/42',
				{},
				{errorDefaultMessage: 'unable-to-save-a-launch'}
			);

			expect(result).toMatchObject({data: null, error: 'Message'});
		});

		it('uses the default message of the call when the error response has no text', async () => {
			fetch.mockResponseOnce('Internal Server Error', {status: 500});

			const result = await ApiHelper.get('/o/launch-sets/42', {
				errorDefaultMessage: 'unable-to-load-a-launch',
			});

			expect(result).toEqual({
				data: null,
				error: 'unable-to-load-a-launch',
			});
		});

		it('uses the generic message when the call has no default message', async () => {
			fetch.mockResponseOnce('Internal Server Error', {status: 500});

			const result = await ApiHelper.get('/o/launch-sets/42');

			expect(result).toEqual({
				data: null,
				error: 'an-unexpected-error-occurred',
			});
		});

		it('uses the default message of the call when the request fails', async () => {
			fetch.mockRejectOnce(new Error('Network failure'));

			const result = await ApiHelper.get('/o/launch-sets', {
				errorDefaultMessage: 'unable-to-list-launches',
			});

			expect(result).toEqual({
				data: null,
				error: 'unable-to-list-launches',
			});
		});

		it('uses the generic message when the request fails and the call has no default message', async () => {
			fetch.mockRejectOnce(new Error('Network failure'));

			const result = await ApiHelper.get('/o/launch-sets');

			expect(result).toEqual({
				data: null,
				error: 'an-unexpected-error-occurred',
			});
		});
	});

	describe('abort', () => {
		it('passes the abort signal to the request', async () => {
			fetch.mockResponseOnce(JSON.stringify({items: []}));

			const abortController = new AbortController();

			await ApiHelper.get('/o/launch-sets', {
				signal: abortController.signal,
			});

			expect(fetch.mock.calls[0][1]?.signal).toBe(abortController.signal);
		});

		it('returns an aborted result without an error when the request is aborted', async () => {
			fetch.mockAbortOnce();

			const result = await ApiHelper.get('/o/launch-sets', {
				errorDefaultMessage: 'unable-to-list-launches',
				signal: new AbortController().signal,
			});

			expect(result).toEqual({
				data: null,
				error: null,
				status: 'aborted',
			});
		});
	});

	describe('postFormData', () => {
		it('posts the form data and returns the data of the response', async () => {
			fetch.mockResponseOnce(JSON.stringify({redirect: '/launch'}));

			const body = new FormData();

			body.append('_portlet_scheduledDate', '2030-10-31T09:00');

			const result = await ApiHelper.postFormData(
				'/schedule_launch',
				body
			);

			const [url, init] = fetch.mock.calls[0];

			expect(url).toBe('/schedule_launch');
			expect(init?.body).toBe(body);
			expect(init?.method).toBe('POST');
			expect(result).toEqual({data: {redirect: '/launch'}, error: null});
		});

		it('returns the error of the portlet action', async () => {
			fetch.mockResponseOnce(
				JSON.stringify({error: 'The launch is not scheduled.'})
			);

			const result = await ApiHelper.postFormData(
				'/unschedule_launch',
				new FormData()
			);

			expect(result).toEqual({
				data: null,
				error: 'The launch is not scheduled.',
			});
		});

		it('returns the validation error of the portlet action', async () => {
			fetch.mockResponseOnce(
				JSON.stringify({validationError: 'The date is in the past.'})
			);

			const result = await ApiHelper.postFormData(
				'/schedule_launch',
				new FormData()
			);

			expect(result).toEqual({
				data: null,
				error: 'The date is in the past.',
			});
		});
	});
});
