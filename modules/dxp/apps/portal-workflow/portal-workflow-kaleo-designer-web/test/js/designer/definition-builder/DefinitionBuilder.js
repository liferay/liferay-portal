/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {act, fireEvent, render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {openToast} from 'frontend-js-components-web';
import * as frontendJSWebModule from 'frontend-js-web';
import React from 'react';

import DefinitionBuilder from '../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/DefinitionBuilder';

jest.mock('frontend-js-components-web', () => ({
	...jest.requireActual('frontend-js-components-web'),
	openToast: jest.fn(),
}));

const connectNodes = (sourceHandle, targetHandle) => {
	act(() => {
		document.elementFromPoint = () => sourceHandle;

		sourceHandle.dispatchEvent(
			new MouseEvent('mousedown', {bubbles: true})
		);

		document.elementFromPoint = () => targetHandle;

		document.dispatchEvent(new MouseEvent('mouseup', {bubbles: true}));
	});
};

const dropNode = (type, clientX) => {
	const data = {};

	const dataTransfer = {
		getData: (format) => data[format],
		setData: (format, value) => {
			data[format] = value;
		},
	};

	fireEvent.dragStart(document.querySelector(`.sidebar .${type}-node`), {
		dataTransfer,
	});
	fireEvent.drop(document.querySelector('.react-flow'), {
		clientX,
		clientY: 600,
		dataTransfer,
	});
};

const getNode = (type) =>
	document.querySelector(`.react-flow__node-${type} .node`);

const props = {
	displayNames: ['English (United States)'],
	languageIds: ['en_US'],
	title: 'New Workflow',
	translations: {},
	version: '0',
};

describe('The DefinitionBuilder component should', () => {
	let container;

	beforeAll(async () => {
		const renderResult = render(<DefinitionBuilder {...props} />);

		container = renderResult.container;
	});

	afterEach(() => {
		jest.restoreAllMocks();
	});

	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('Be rendered with DiagramBuilder and UpperToolbar', () => {
		const diagramBuilder = container.querySelector('div.diagram-builder');
		const upperToolbar = container.querySelector('nav.upper-toolbar');

		expect(diagramBuilder).toBeTruthy();
		expect(upperToolbar).toBeTruthy();
	});

	it('Block saving when a node label or name is blank', async () => {
		const fetchSpy = jest.spyOn(frontendJSWebModule, 'fetch');

		render(<DefinitionBuilder {...props} />);

		dropNode('task', 600);

		const labelInput = screen.getByRole('textbox', {name: /^label/});

		await userEvent.clear(labelInput);
		await userEvent.type(labelInput, ' ');

		expect(screen.getAllByText('this-field-is-required')).toHaveLength(1);

		const nameInput = screen.getByRole('textbox', {name: /^node name/});

		await userEvent.clear(nameInput);

		expect(screen.getAllByText('this-field-is-required')).toHaveLength(2);

		await userEvent.type(nameInput, ' ');

		expect(screen.getAllByText('this-field-is-required')).toHaveLength(2);

		await userEvent.click(screen.getByText('save'));

		expect(fetchSpy).not.toHaveBeenCalled();
		expect(openToast).toHaveBeenCalledWith({
			message: 'please-fill-out-the-fields-before-saving-or-publishing',
			title: 'some-fields-need-to-be-filled'.slice(0, -1),
			type: 'danger',
		});
	});

	it('Block saving when two nodes have the same name', async () => {
		const fetchSpy = jest.spyOn(frontendJSWebModule, 'fetch');

		render(<DefinitionBuilder {...props} />);

		await userEvent.click(getNode('start'));

		const nameInput = screen.getByRole('textbox', {name: /^node name/});

		const startNodeName = nameInput.value;

		await userEvent.click(getNode('end'));
		await userEvent.clear(nameInput);
		await userEvent.type(nameInput, startNodeName);

		expect(
			screen.getByText('a-node-with-that-name-already-exists')
		).toBeInTheDocument();

		await userEvent.click(screen.getByText('save'));

		expect(fetchSpy).not.toHaveBeenCalled();
		expect(openToast).toHaveBeenCalledWith({
			message: 'please-rename-this-with-another-words',
			title: 'you-have-the-same-name-in-two-nodes'.slice(0, -1),
			type: 'danger',
		});
	});

	it('Connect two nodes only once in the same direction', async () => {
		const fetchSpy = jest
			.spyOn(frontendJSWebModule, 'fetch')
			.mockResolvedValue({json: async () => ({}), ok: false});

		render(<DefinitionBuilder {...props} />);

		const endTargetHandle = document.querySelector(
			'.react-flow__node-end [data-handleid="rightTarget"]'
		);
		const startSourceHandle = document.querySelector(
			'.react-flow__node-start [data-handleid="rightSource"]'
		);

		connectNodes(startSourceHandle, endTargetHandle);

		await userEvent.click(screen.getByLabelText('back'));

		connectNodes(startSourceHandle, endTargetHandle);

		await userEvent.click(screen.getByText('save'));

		const {content} = JSON.parse(fetchSpy.mock.calls[0][1].body);

		expect(content.match(/<transition>/g)).toHaveLength(1);
	});

	it('Fill new nodes with default information', async () => {
		render(<DefinitionBuilder {...props} />);

		dropNode('task', 600);

		expect(screen.getByText('asset-creator')).toBeInTheDocument();
		expect(screen.getByRole('textbox', {name: 'description'})).toHaveValue(
			'ask-a-user-to-work-on-the-item'
		);
		expect(screen.getByRole('textbox', {name: /^label/})).toHaveValue(
			'task'
		);
		expect(
			screen.getByRole('textbox', {name: /^node name/}).value
		).not.toBe('');

		await userEvent.click(screen.getByLabelText('back'));

		dropNode('fork', 900);

		expect(screen.getByRole('textbox', {name: 'description'})).toHaveValue(
			'split-the-workflow-into-multiple-paths'
		);

		await userEvent.click(getNode('end'));

		expect(screen.getByRole('textbox', {name: 'description'})).toHaveValue(
			'conclude-the-workflow'
		);

		await userEvent.click(getNode('start'));

		expect(screen.getByRole('textbox', {name: 'description'})).toHaveValue(
			'begin-a-workflow'
		);
	});

	it('Highlight and show the information of the selected node', async () => {
		render(<DefinitionBuilder {...props} />);

		dropNode('task', 600);

		expect(getNode('end')).not.toHaveClass('selected');
		expect(getNode('task')).toHaveClass('selected');

		const nameInput = screen.getByRole('textbox', {name: /^node name/});

		await userEvent.clear(nameInput);
		await userEvent.type(nameInput, 'TaskId01');

		await userEvent.click(getNode('start'));

		expect(getNode('start')).toHaveClass('selected');
		expect(getNode('task')).not.toHaveClass('selected');

		await userEvent.click(getNode('end'));

		expect(getNode('end')).toHaveClass('selected');
		expect(getNode('start')).not.toHaveClass('selected');

		await userEvent.click(getNode('task'));

		expect(getNode('end')).not.toHaveClass('selected');
		expect(getNode('task')).toHaveClass('selected');
		expect(screen.getByRole('textbox', {name: /^node name/})).toHaveValue(
			'TaskId01'
		);
	});
});
