/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fetch} from 'frontend-js-web';

export type RequestResult<T> =
	| {data: T; error: null; status?: string}
	| {data: null; error: string; status?: string};

export interface RequestOptions {
	errorDefaultMessage?: string;
}

interface ApiErrorResponse {
	message?: string;
	status?: string;
	title?: string;
}

interface PortletActionResponse {
	error?: string;
	validationError?: string;
}

const UNEXPECTED_ERROR_MESSAGE = Liferay.Language.get(
	'an-unexpected-error-occurred'
);

const HEADERS = new Headers({
	'Accept': 'application/json',
	'Accept-Language': Liferay.ThemeDisplay.getBCP47LanguageId(),
	'Content-Type': 'application/json',
});

async function handleRequest<T>(
	fetcher: () => Promise<Response>,
	{errorDefaultMessage}: RequestOptions = {}
): Promise<RequestResult<T>> {
	const defaultMessage = errorDefaultMessage ?? UNEXPECTED_ERROR_MESSAGE;

	try {
		const response = await fetcher();

		if (response.status === 401) {
			window.location.reload();
		}

		if (!response.ok) {
			const errorResponse: ApiErrorResponse =
				(await response.json().catch(() => ({}))) ?? {};

			return {
				data: null,
				error:
					errorResponse.title ??
					errorResponse.message ??
					defaultMessage,
				status: errorResponse.status,
			};
		}

		if (response.status === 204) {
			return {data: {} as T, error: null};
		}

		const data: T = await response.json();

		return {data, error: null};
	}
	catch (error) {
		return {data: null, error: defaultMessage};
	}
}

function del<T>(
	url: string,
	options?: RequestOptions
): Promise<RequestResult<T>> {
	return handleRequest<T>(
		() => fetch(url, {headers: HEADERS, method: 'DELETE'}),
		options
	);
}

function get<T>(
	url: string,
	options?: RequestOptions
): Promise<RequestResult<T>> {
	return handleRequest<T>(
		() => fetch(url, {headers: HEADERS, method: 'GET'}),
		options
	);
}

function patch<T>(
	url: string,
	body: unknown,
	options?: RequestOptions
): Promise<RequestResult<T>> {
	return handleRequest<T>(
		() =>
			fetch(url, {
				body: JSON.stringify(body),
				headers: HEADERS,
				method: 'PATCH',
			}),
		options
	);
}

function post<T>(
	url: string,
	body: unknown,
	options?: RequestOptions
): Promise<RequestResult<T>> {
	return handleRequest<T>(
		() =>
			fetch(url, {
				body: JSON.stringify(body),
				headers: HEADERS,
				method: 'POST',
			}),
		options
	);
}

async function postFormData<T>(
	url: string,
	body: FormData,
	options?: RequestOptions
): Promise<RequestResult<T>> {
	const result = await handleRequest<T & PortletActionResponse>(
		() => fetch(url, {body, method: 'POST'}),
		options
	);

	if (result.data) {
		const {error, validationError} = result.data;

		if (error || validationError) {
			return {data: null, error: (error || validationError) as string};
		}
	}

	return result;
}

export default {del, get, patch, post, postFormData};
