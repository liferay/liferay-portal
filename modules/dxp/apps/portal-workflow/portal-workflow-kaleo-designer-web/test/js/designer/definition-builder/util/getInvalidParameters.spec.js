/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

import getInvalidParameters from '../../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/util/getInvalidParameters';

const MODEL_PARAMETERS = {
	items: [
		{min: 1, name: 'maxOutputTokens', type: 'integer'},
		{max: 1, min: 0, name: 'temperature', type: 'double'},
	],
};

const getElement = (id, label, parameters, modelProvider = 'bedrockERC') => ({
	data: {label: {en_US: label}, modelProvider, parameters},
	id,
});

it('load the parameters of each model provider once', async () => {
	fetch.mockResponseOnce(JSON.stringify(MODEL_PARAMETERS));

	const elements = [
		getElement('llmNode', 'LLM', [{name: 'temperature', value: '0.5'}]),
		getElement('otherLLMNode', 'Other LLM', [
			{name: 'temperature', value: '5'},
		]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toStrictEqual({
		label: 'Other LLM',
		name: 'temperature',
		value: '5',
	});
	expect(fetch).toHaveBeenCalledTimes(1);
});

it('return a number parameter whose value is not a decimal number', async () => {
	fetch.mockResponseOnce(JSON.stringify(MODEL_PARAMETERS));

	const elements = [
		getElement('llmNode', 'LLM', [{name: 'temperature', value: '0x1'}]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toStrictEqual({
		label: 'LLM',
		name: 'temperature',
		value: '0x1',
	});
});

it('return an integer parameter whose value exceeds the integer range', async () => {
	fetch.mockResponseOnce(JSON.stringify(MODEL_PARAMETERS));

	const elements = [
		getElement('llmNode', 'LLM', [
			{name: 'maxOutputTokens', value: '2147483648'},
		]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toStrictEqual({
		label: 'LLM',
		name: 'maxOutputTokens',
		value: '2147483648',
	});
});

it('return null for a parameter the provider does not declare', async () => {
	fetch.mockResponseOnce(JSON.stringify(MODEL_PARAMETERS));

	const elements = [
		getElement('llmNode', 'LLM', [{name: 'stopSequences', value: 'abc'}]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toBeNull();
});

it('return null when every value is inside the range of the provider', async () => {
	fetch.mockResponseOnce(JSON.stringify(MODEL_PARAMETERS));

	const elements = [
		getElement('llmNode', 'LLM', [
			{name: 'maxOutputTokens', value: '512'},
			{name: 'temperature', value: '0.5'},
		]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toBeNull();
});

it('return null when loading the parameters of the provider fails', async () => {
	fetch.mockRejectOnce(new Error('Failed to fetch'));

	const elements = [
		getElement('llmNode', 'LLM', [{name: 'temperature', value: '5'}]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toBeNull();
});

it('return null when no node has a model provider', async () => {
	const elements = [
		{data: {label: {en_US: 'Start'}}, id: 'startNode'},
		getElement('llmNode', 'LLM', [{name: 'temperature', value: '5'}], ''),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toBeNull();
});

it('return null when the parameters of the provider cannot be loaded', async () => {
	fetch.mockResponseOnce(JSON.stringify({}), {status: 404});

	const elements = [
		getElement('llmNode', 'LLM', [{name: 'temperature', value: '5'}]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toBeNull();
});

it('return null when the provider returns no parameters', async () => {
	fetch.mockResponseOnce(JSON.stringify({}));

	const elements = [
		getElement('llmNode', 'LLM', [{name: 'temperature', value: '5'}]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toBeNull();
});

it('return the value, the parameter and the node label of an invalid parameter', async () => {
	fetch.mockResponseOnce(JSON.stringify(MODEL_PARAMETERS));

	const elements = [
		getElement('decisionNode', 'AI Decision', [
			{name: 'maxOutputTokens', value: 'abc'},
		]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toStrictEqual({
		label: 'AI Decision',
		name: 'maxOutputTokens',
		value: 'abc',
	});
});

it('skip an empty parameter entry', async () => {
	fetch.mockResponseOnce(JSON.stringify(MODEL_PARAMETERS));

	const elements = [
		getElement('llmNode', 'LLM', [
			null,
			{name: 'temperature', value: '0.5'},
		]),
	];

	expect(await getInvalidParameters(elements, 'en_US')).toBeNull();
});
