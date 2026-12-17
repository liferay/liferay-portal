/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetch from 'jest-fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import VisualizationModes from '../../../src/main/resources/META-INF/resources/js/data_set/visualization_modes/VisualizationModes';
import {OBJECT_RELATIONSHIP} from '../../../src/main/resources/META-INF/resources/js/utils/constants';
import {IDataSet} from '../../../src/main/resources/META-INF/resources/js/utils/types';

const DATA_SET = {
	externalReferenceCode: 'test-data-set-erc',
	id: '38718',
	label: 'Test Data Set',
	restApplication: '/data-set-admin/data-sets',
	restEndpoint: '/',
	restSchema: 'DataSet',
} as IDataSet;

const DEFAULT_PROPS = {
	backURL: '/back',
	cellClientExtensionRenderers: [],
	dataSet: DATA_SET,
	fieldTreeItems: [],
	filterClientExtensionRenderers: [],
	filterableFieldTreeItems: [],
	manageUserViewsURL: '/manage-user-views',
	namespace: 'testNamespace_',
	onActiveSectionChange: jest.fn(),
	onDataSetUpdate: jest.fn(),
	resolvedRESTSchemas: [],
	restApplications: [DATA_SET.restApplication],
	saveDataSetSortURL: '/save-data-set-sort',
	saveDataSetTableSectionsURL: '/save-data-set-table-sections',
	spritemap: '/spritemap.svg',
	visualizationModeClientExtensions: [
		{
			externalReferenceCode: 'LXC:timeline',
			icon: 'date',
			name: 'Timeline',
		},
	],
};

// Each row's drag handle is named after its visualization mode

const getRowNames = () =>
	screen
		.getAllByRole('button', {name: /^drag-/})
		.map((button) => button.getAttribute('aria-label')!.slice(5));

const getRow = (name: string) =>
	screen.getAllByRole('row').find((row) => row.textContent?.includes(name))!;

const renderVisualizationModes = (
	props: Partial<typeof DEFAULT_PROPS> & {dataSet?: IDataSet} = {}
) => render(<VisualizationModes {...DEFAULT_PROPS} {...props} />);

describe('VisualizationModes', () => {
	let patchRequestBodies: Array<{visualizationModes: string}>;

	beforeEach(() => {
		patchRequestBodies = [];

		fetch.mockResponse(async (request) => {
			if (request.method === 'PATCH') {
				const body = await request.json();

				patchRequestBodies.push(body);

				return JSON.stringify({...DATA_SET, ...body});
			}

			if (request.url.includes(OBJECT_RELATIONSHIP.DATA_SET_SORTS)) {
				return JSON.stringify({items: []});
			}

			return JSON.stringify({
				...DATA_SET,
				[OBJECT_RELATIONSHIP.DATA_SET_TABLE_SECTIONS]: [
					{fieldName: 'label'},
				],
			});
		});
	});

	it('lists the visualization modes in the order the data set persists, followed by the missing ones', async () => {
		renderVisualizationModes({
			dataSet: {
				...DATA_SET,
				visualizationModes: JSON.stringify([
					{enabled: true, name: 'table'},
					{enabled: true, name: 'LXC:timeline'},
					{enabled: false, name: 'cards'},
				]),
			},
		});

		expect(getRowNames()).toEqual([
			'table',
			'Timeline',
			'cards',
			'list[noun]',
		]);

		expect(within(getRow('cards')).getByRole('switch')).not.toBeChecked();
		expect(within(getRow('list[noun]')).getByRole('switch')).toBeChecked();
	});

	it('renders the name of a client extension visualization mode as text', async () => {
		renderVisualizationModes({
			visualizationModeClientExtensions: [
				{
					externalReferenceCode: 'LXC:timeline',
					icon: 'date',
					name: '<img alt="injected" src="x">',
				},
			],
		});

		expect(
			screen.getByText('<img alt="injected" src="x">')
		).toBeInTheDocument();
		expect(screen.queryByAltText('injected')).not.toBeInTheDocument();
	});

	it('persists the order after moving a visualization mode', async () => {
		renderVisualizationModes();

		screen.getByRole('button', {name: 'drag-cards'}).focus();

		await userEvent.keyboard('{Enter}{ArrowDown}{Enter}');

		expect(getRowNames()).toEqual([
			'list[noun]',
			'cards',
			'table',
			'Timeline',
		]);

		expect(
			JSON.parse(patchRequestBodies[0].visualizationModes).map(
				({name}: {name: string}) => name
			)
		).toEqual(['list', 'cards', 'table', 'LXC:timeline']);
	});

	it('keeps the hidden visualization modes in place when moving one while searching', async () => {
		renderVisualizationModes();

		await userEvent.type(screen.getByPlaceholderText('search'), 'ca');

		expect(getRowNames()).toEqual(['cards']);

		await userEvent.clear(screen.getByPlaceholderText('search'));
		await userEvent.type(screen.getByPlaceholderText('search'), 'li');

		const visibleNames = getRowNames();

		expect(visibleNames).toEqual(['list[noun]', 'Timeline']);

		screen.getByRole('button', {name: 'drag-Timeline'}).focus();

		await userEvent.keyboard('{Enter}{ArrowUp}{Enter}');

		expect(
			JSON.parse(patchRequestBodies[0].visualizationModes).map(
				({name}: {name: string}) => name
			)
		).toEqual(['cards', 'LXC:timeline', 'table', 'list']);

		expect(screen.getByPlaceholderText('search')).toHaveValue('li');
		expect(getRowNames()).toEqual(['Timeline', 'list[noun]']);
	});

	it('searches for special characters without crashing', async () => {
		renderVisualizationModes();

		for (const character of ['(', '[', '*', '+', '?']) {
			await userEvent.clear(screen.getByPlaceholderText('search'));
			await userEvent.type(
				screen.getByPlaceholderText('search'),
				character === '[' ? '[[' : character
			);

			expect(screen.getByPlaceholderText('search')).toHaveValue(
				character
			);
		}
	});

	it('disables client extensions until they are enabled', async () => {
		renderVisualizationModes();

		const toggle = within(getRow('Timeline')).getByRole('switch');

		expect(toggle).not.toBeChecked();

		await userEvent.click(toggle);

		expect(toggle).toBeChecked();

		expect(
			JSON.parse(patchRequestBodies[0].visualizationModes)
		).toContainEqual({enabled: true, name: 'LXC:timeline'});
	});

	it('keeps the configuration and the visualization modes of client extensions that are not deployed', async () => {
		const configuration = {columns: 3};

		renderVisualizationModes({
			dataSet: {
				...DATA_SET,
				visualizationModes: JSON.stringify([
					{configuration, enabled: true, name: 'LXC:timeline'},
					{configuration, enabled: true, name: 'LXC:undeployed'},
				]),
			},
		});

		await userEvent.click(within(getRow('cards')).getByRole('switch'));

		const visualizationModes = JSON.parse(
			patchRequestBodies[0].visualizationModes
		);

		expect(visualizationModes).toContainEqual({
			configuration,
			enabled: true,
			name: 'LXC:timeline',
		});
		expect(visualizationModes).toContainEqual({
			configuration,
			enabled: true,
			name: 'LXC:undeployed',
		});
	});

	it('keeps at least one visualization mode enabled', async () => {
		renderVisualizationModes({
			dataSet: {
				...DATA_SET,
				visualizationModes: JSON.stringify([
					{enabled: true, name: 'table'},
					{enabled: false, name: 'cards'},
					{enabled: false, name: 'list'},
				]),
			},
		});

		expect(within(getRow('table')).getByRole('switch')).toBeDisabled();
		expect(within(getRow('cards')).getByRole('switch')).toBeEnabled();
	});

	it('shows whether the default visualization modes have fields mapped', async () => {
		renderVisualizationModes();

		expect(
			await within(getRow('cards')).findByText('not-mapped')
		).toBeVisible();

		expect(within(getRow('table')).getByText('mapped')).toBeVisible();
		expect(
			within(getRow('Timeline')).queryByText('mapped')
		).not.toBeInTheDocument();
		expect(
			within(getRow('Timeline')).queryByText('not-mapped')
		).not.toBeInTheDocument();
	});

	it('opens a visualization mode from its row menu and goes back from the breadcrumb', async () => {
		renderVisualizationModes();

		await userEvent.click(
			within(getRow('cards')).getByRole('button', {name: 'actions'})
		);
		await userEvent.click(screen.getByRole('menuitem', {name: 'edit'}));

		expect(
			screen.getByRole('heading', {name: 'cards'})
		).toBeInTheDocument();

		await userEvent.click(
			screen.getByRole('button', {name: 'visualization-modes'})
		);

		expect(
			screen.getByRole('heading', {name: 'visualization-modes'})
		).toBeInTheDocument();
	});

	it('opens a visualization mode when clicking its row', async () => {
		renderVisualizationModes();

		await userEvent.click(screen.getByText('Timeline'));

		expect(
			screen.getByRole('heading', {name: 'Timeline'})
		).toBeInTheDocument();
		expect(
			screen.getByText(
				'this-visualization-mode-is-provided-by-a-client-extension-and-receives-all-the-fields-of-each-item'
			)
		).toBeVisible();
	});

	describe('with a client extension that declares sections', () => {
		const SECTIONS = JSON.stringify([
			{label: 'Title', name: 'title', required: true},
			{label: 'Image', name: 'image'},
		]);

		const renderWithSections = (visualizationModes?: string) =>
			renderVisualizationModes({
				dataSet: {...DATA_SET, visualizationModes},
				fieldTreeItems: [
					{label: 'Name', name: 'name'},
					{label: 'Photo', name: 'photo'},
				],
				visualizationModeClientExtensions: [
					{
						externalReferenceCode: 'LXC:timeline',
						icon: 'date',
						name: 'Timeline',
						sections: SECTIONS,
					},
				],
			} as any);

		it('shows the field mapping of the visualization mode as not mapped', async () => {
			renderWithSections(
				JSON.stringify([{enabled: true, name: 'LXC:timeline'}])
			);

			expect(
				within(getRow('Timeline')).getByText('not-mapped')
			).toBeVisible();
		});

		it('shows the field mapping of a disabled visualization mode', async () => {
			renderWithSections(
				JSON.stringify([{enabled: false, name: 'LXC:timeline'}])
			);

			expect(
				within(getRow('Timeline')).getByText('not-mapped')
			).toBeVisible();
		});

		it('shows the field mapping as mapped once each required element has a field', async () => {
			renderWithSections(
				JSON.stringify([
					{
						configuration: {
							sectionFields: {image: 'image', title: 'title'},
						},
						enabled: true,
						name: 'LXC:timeline',
					},
				])
			);

			expect(
				within(getRow('Timeline')).getByText('mapped')
			).toBeVisible();
		});

		it('shows a field mapping table instead of the generic message', async () => {
			renderWithSections();

			await userEvent.click(screen.getByText('Timeline'));

			expect(screen.getByText('Title')).toBeInTheDocument();
			expect(screen.getByText('Image')).toBeInTheDocument();
			expect(screen.getAllByText('not-assigned')).toHaveLength(2);
			expect(
				screen.queryByText(
					'this-visualization-mode-is-provided-by-a-client-extension-and-receives-all-the-fields-of-each-item'
				)
			).not.toBeInTheDocument();
			expect(
				screen.getByText(
					'this-visualization-mode-will-not-be-shown-until-you-assign-a-field-to-each-required-item-element'
				)
			).toBeVisible();
		});

		describe('when assigning a field in a modal', () => {
			beforeEach(() => {
				(Liferay.on as jest.Mock).mockReturnValue({detach: jest.fn()});
			});

			afterEach(() => {
				(Liferay.on as jest.Mock).mockReturnValue(undefined);
			});

			it('persists the field assigned manually to a section and keeps the rest of the configuration', async () => {
				renderWithSections(
					JSON.stringify([
						{
							configuration: {other: 'kept'},
							enabled: true,
							name: 'LXC:timeline',
						},
					])
				);

				await userEvent.click(screen.getByText('Timeline'));
				await userEvent.click(
					screen.getAllByRole('button', {name: 'assign-field'})[0]
				);
				await userEvent.click(
					screen.getByRole('menuitem', {
						name: 'assign-field-manually',
					})
				);
				await userEvent.type(
					await screen.findByPlaceholderText('type-field-here'),
					'name'
				);
				await userEvent.click(
					screen.getByRole('button', {name: 'add'})
				);

				await waitFor(() =>
					expect(
						JSON.parse(patchRequestBodies[0].visualizationModes)
					).toEqual([
						{
							configuration: {
								other: 'kept',
								sectionFields: {title: 'name'},
							},
							enabled: true,
							name: 'LXC:timeline',
						},
					])
				);
			});
		});

		it('clears the field assigned to a section', async () => {
			renderWithSections(
				JSON.stringify([
					{
						configuration: {sectionFields: {title: 'name'}},
						enabled: true,
						name: 'LXC:timeline',
					},
				])
			);

			await userEvent.click(screen.getByText('Timeline'));
			await userEvent.click(
				screen.getByRole('button', {name: 'view-x-options'})
			);
			await userEvent.click(
				screen.getByRole('menuitem', {name: 'clear-assignment'})
			);

			await waitFor(() =>
				expect(
					JSON.parse(patchRequestBodies[0].visualizationModes)
				).toEqual([
					{
						configuration: {sectionFields: {}},
						enabled: true,
						name: 'LXC:timeline',
					},
				])
			);
		});

		it('keeps the fields assigned to the sections when toggling the visualization mode', async () => {
			renderWithSections(
				JSON.stringify([
					{
						configuration: {sectionFields: {title: 'name'}},
						enabled: true,
						name: 'LXC:timeline',
					},
				])
			);

			await userEvent.click(
				within(getRow('Timeline')).getByRole('switch')
			);

			await waitFor(() =>
				expect(
					JSON.parse(patchRequestBodies[0].visualizationModes)
				).toContainEqual({
					configuration: {sectionFields: {title: 'name'}},
					enabled: false,
					name: 'LXC:timeline',
				})
			);
		});

		it('ignores a second save while one is pending', async () => {
			let releaseResponse: Function = () => {};

			const pendingResponse = new Promise((resolve) => {
				releaseResponse = resolve;
			});

			fetch.mockResponse(async (request) => {
				if (request.method === 'PATCH') {
					const body = await request.json();

					patchRequestBodies.push(body);

					await pendingResponse;

					return JSON.stringify({...DATA_SET, ...body});
				}

				return JSON.stringify({...DATA_SET});
			});

			renderWithSections(
				JSON.stringify([
					{
						configuration: {
							sectionFields: {image: 'photo', title: 'name'},
						},
						enabled: true,
						name: 'LXC:timeline',
					},
				])
			);

			await userEvent.click(screen.getByText('Timeline'));

			const [titleOptions, imageOptions] = screen.getAllByRole('button', {
				name: 'view-x-options',
			});

			await userEvent.click(titleOptions);
			await userEvent.click(
				screen.getByRole('menuitem', {name: 'clear-assignment'})
			);

			await waitFor(() => expect(patchRequestBodies).toHaveLength(1));

			await userEvent.click(imageOptions);
			await userEvent.click(
				screen.getByRole('menuitem', {name: 'clear-assignment'})
			);

			expect(patchRequestBodies).toHaveLength(1);

			releaseResponse();

			await waitFor(() =>
				expect(DEFAULT_PROPS.onDataSetUpdate).toHaveBeenCalled()
			);

			expect(patchRequestBodies).toHaveLength(1);
		});

		it('flags assigned sections the client extension no longer declares', async () => {
			renderWithSections(
				JSON.stringify([
					{
						configuration: {
							sectionFields: {removed: 'name', title: 'name'},
						},
						enabled: true,
						name: 'LXC:timeline',
					},
				])
			);

			await userEvent.click(screen.getByText('Timeline'));

			expect(
				screen.getByText(
					'the-client-extension-no-longer-declares-these-item-elements-x'
				)
			).toBeVisible();
		});
	});
});
