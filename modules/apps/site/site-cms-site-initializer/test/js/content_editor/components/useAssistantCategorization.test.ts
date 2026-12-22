/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {renderHook, waitFor} from '@testing-library/react';

import CategorizationSuggestionService from '../../../../src/main/resources/META-INF/resources/js/common/services/CategorizationSuggestionService';
import useAssistantCategorization from '../../../../src/main/resources/META-INF/resources/js/content_editor/components/useAssistantCategorization';
import {
	CATEGORIZE_EVENT,
	COMMIT_EVENT,
	REQUEST_CATEGORIZE_EVENT,
} from '../../../../src/main/resources/META-INF/resources/js/main_view/info_panel/components/categorizationAgentEvents';
import ObjectEntryService from '../../../../src/main/resources/META-INF/resources/js/main_view/info_panel/services/ObjectEntryService';

jest.mock('frontend-js-components-web', () => ({
	openToast: jest.fn(),
}));
jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/common/services/CategorizationSuggestionService'
);
jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/content_editor/utils/getEditedContent'
);
jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/main_view/info_panel/services/ObjectEntryService'
);

const mockCreateTagNames =
	CategorizationSuggestionService.createTagNames as jest.Mock;
const mockGetObjectEntry = ObjectEntryService.getObjectEntry as jest.Mock;
const mockResolveNewCategoryBriefs =
	CategorizationSuggestionService.resolveNewCategoryBriefs as jest.Mock;

type TCategorizationFields = Parameters<
	typeof useAssistantCategorization
>[0]['categorizationFields'];

const DRAFT_FIELDS = {
	assetCategoryIds: {
		serverValue: '39001',
		value: [{taxonomyCategoryId: 39001}],
	},
	assetTagNames: {
		serverValue: 'draft-tag',
		value: ['draft-tag'],
	},
} as TCategorizationFields;

const PERSISTED_ENTRY = {
	data: {
		contentRawText: 'persisted content',
		id: 30,
		keywords: ['persisted-tag'],
		scopeId: 555,
		systemProperties: {
			objectDefinitionBrief: {
				classNameId: 30982,
				externalReferenceCode: 'erc',
			},
		},
		taxonomyCategoryBriefs: [{taxonomyCategoryId: 88001}],
	},
};

function renderAssistantCategorization(
	categorizationFields: TCategorizationFields
) {
	const fire = jest.fn();
	const handlers: Record<string, (payload: unknown) => void> = {};
	const onUpdateCategorization = jest.fn();

	(global as any).Liferay.detach = jest.fn();
	(global as any).Liferay.fire = fire;
	(global as any).Liferay.on = jest.fn(
		(event: string, handler: (payload: unknown) => void) => {
			handlers[event] = handler;
		}
	);

	renderHook(() =>
		useAssistantCategorization({
			assetLibraryId: '123',
			categorizationFields,
			cmsGroupId: '456',
			contentAPIURL: 'contentAPIURL',
			onUpdateCategorization,
			panel: null,
		})
	);

	return {fire, handlers, onUpdateCategorization};
}

describe('useAssistantCategorization', () => {
	beforeEach(() => {
		mockGetObjectEntry.mockReset();
		mockGetObjectEntry.mockResolvedValue(PERSISTED_ENTRY);
	});

	it('adds the categories confirmed by Categorize Content to the unsaved categories', async () => {
		mockResolveNewCategoryBriefs.mockResolvedValue([
			{taxonomyCategoryId: 2},
		]);

		const {handlers, onUpdateCategorization} =
			renderAssistantCategorization(DRAFT_FIELDS);

		handlers[COMMIT_EVENT]({
			agent: 'L_CATEGORIZE_CONTENT',
			scopeId: 555,
			suggestions: [{id: 2, name: 'Two'}],
		});

		await waitFor(() =>
			expect(onUpdateCategorization).toHaveBeenCalledWith([
				'assetCategoryIds',
				{
					serverValue: '39001,2',
					value: [
						{taxonomyCategoryId: 39001},
						{taxonomyCategoryId: 2},
					],
				},
			])
		);
		expect(mockResolveNewCategoryBriefs).toHaveBeenCalledWith(
			[{id: 2, name: 'Two'}],
			[39001]
		);
	});

	it('adds the tags confirmed by Tag Content to the unsaved tags', async () => {
		mockCreateTagNames.mockResolvedValue(['draft-tag', 'Hiking']);

		const {handlers, onUpdateCategorization} =
			renderAssistantCategorization(DRAFT_FIELDS);

		handlers[COMMIT_EVENT]({
			agent: 'L_TAG_CONTENT',
			scopeId: 555,
			suggestions: [{name: 'Hiking'}],
		});

		await waitFor(() =>
			expect(onUpdateCategorization).toHaveBeenCalledWith([
				'assetTagNames',
				{
					serverValue: 'draft-tag,Hiking',
					value: ['draft-tag', 'Hiking'],
				},
			])
		);
		expect(mockCreateTagNames).toHaveBeenCalledWith([{name: 'Hiking'}], {
			assetLibraryId: 555,
			cmsGroupId: '456',
		});
	});

	it('sends the unsaved tags from the side panel as the current tags', async () => {
		const {fire, handlers} = renderAssistantCategorization(DRAFT_FIELDS);

		handlers[REQUEST_CATEGORIZE_EVENT]({
			actions: [{agent: 'tag', count: 3, targets: ['Hiking']}],
		});

		await waitFor(() =>
			expect(fire).toHaveBeenCalledWith(CATEGORIZE_EVENT, {
				agent: 'L_GENERATE_TAGS',
				cmsGroupId: '456',
				currentTagNames: ['draft-tag'],
				scopeId: 555,
				suppressUserMessage: true,
				targets: ['Hiking'],
			})
		);
	});

	it('keeps the sent tags when the side panel edits them in place afterwards', async () => {
		const assetTagNames = {serverValue: 'draft-tag', value: ['draft-tag']};

		const {fire, handlers} = renderAssistantCategorization({
			...DRAFT_FIELDS,
			assetTagNames,
		} as TCategorizationFields);

		handlers[REQUEST_CATEGORIZE_EVENT]({
			actions: [{agent: 'tag', count: 3, targets: ['Hiking']}],
		});

		await waitFor(() => expect(fire).toHaveBeenCalled());

		assetTagNames.value.splice(0, 1);

		expect(fire).toHaveBeenCalledWith(
			CATEGORIZE_EVENT,
			expect.objectContaining({currentTagNames: ['draft-tag']})
		);
	});

	it('sends a request that names categories to Auto Categorize', async () => {
		const {fire, handlers} = renderAssistantCategorization(DRAFT_FIELDS);

		handlers[REQUEST_CATEGORIZE_EVENT]({
			actions: [{agent: 'categorize', count: 3, targets: ['Travel']}],
		});

		await waitFor(() =>
			expect(fire).toHaveBeenCalledWith(CATEGORIZE_EVENT, {
				agent: 'L_AUTO_CATEGORIZE',
				classNameId: 30982,
				cmsGroupId: '456',
				currentCategoryIds: [39001],
				scopeId: 555,
				suppressUserMessage: true,
				targets: ['Travel'],
			})
		);
		expect(fire).not.toHaveBeenCalledWith(
			'openAIAssistantChat',
			expect.anything()
		);
	});

	it('starts Categorize Content with the unsaved categories for a request that names no category', async () => {
		const {fire, handlers} = renderAssistantCategorization(DRAFT_FIELDS);

		handlers[REQUEST_CATEGORIZE_EVENT]({
			actions: [{agent: 'categorize', count: 5, targets: []}],
		});

		await waitFor(() =>
			expect(fire).toHaveBeenCalledWith('openAIAssistantChat', {
				agentContext: {
					count: 5,
					entries: JSON.stringify([
						{
							appliedCategories: [39001],
							classNameId: 30982,
							content: 'persisted content',
							id: 30,
							spaceId: 555,
						},
					]),
				},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
			})
		);
		expect(fire).not.toHaveBeenCalledWith(
			CATEGORIZE_EVENT,
			expect.anything()
		);
	});

	it('starts Tag Content with the unsaved tags for a request that names no tag', async () => {
		const {fire, handlers} = renderAssistantCategorization(DRAFT_FIELDS);

		handlers[REQUEST_CATEGORIZE_EVENT]({
			actions: [{agent: 'tag', count: 5, targets: []}],
		});

		await waitFor(() =>
			expect(fire).toHaveBeenCalledWith('openAIAssistantChat', {
				agentContext: {
					count: 5,
					entries: JSON.stringify([
						{
							appliedTags: ['draft-tag'],
							classNameId: 30982,
							content: 'persisted content',
							id: 30,
							spaceId: 555,
						},
					]),
				},
				agentDefinitionExternalReferenceCode: 'L_TAG_CONTENT',
			})
		);
		expect(fire).not.toHaveBeenCalledWith(
			CATEGORIZE_EVENT,
			expect.anything()
		);
	});

	it('falls back to the persisted entry when the side panel fields are not loaded', async () => {
		const {fire, handlers} = renderAssistantCategorization(null);

		handlers[REQUEST_CATEGORIZE_EVENT]({
			actions: [{agent: 'tag', count: 3, targets: ['Hiking']}],
		});

		await waitFor(() =>
			expect(fire).toHaveBeenCalledWith(
				CATEGORIZE_EVENT,
				expect.objectContaining({
					currentTagNames: ['persisted-tag'],
				})
			)
		);
	});
});
