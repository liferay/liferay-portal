/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	getCMSItemSelectorFilters,
	getCMSItemSelectorGroupedFilters,
} from '../src/main/resources/META-INF/resources/item_selector/getCMSItemSelectorFilters';
import {
	EEntityFieldType,
	ISelectionFilterConfig,
} from '../src/main/resources/META-INF/resources/item_selector/types';

const Liferay = {
	Language: {
		get: (key: string) => key,
	},
};

(global as any).Liferay = Liferay;

describe('getCMSItemSelectorFilters', () => {
	it('returns the correct filter configurations', () => {
		const filters = getCMSItemSelectorFilters(12345);

		expect(filters.length).toBe(11);

		expect(filters.map((f) => f.id)).toEqual([
			'groupIds',
			'objectDefinitionExternalReferenceCode',
			'taxonomyCategoryIds',
			'keywords',
			'creatorId',
			'status',
			'dateCreated',
			'dateDisplay',
			'dateExpiration',
			'dateModified',
			'dateReview',
		]);

		const spaceFilter = filters.find(
			(f) => f.id === 'groupIds'
		) as ISelectionFilterConfig;

		expect(spaceFilter?.apiURL).toContain("filter=type eq 'Space'");
		expect(spaceFilter?.entityFieldType).toBe(
			EEntityFieldType.COLLECTION_INTEGER
		);

		const typeFilter = filters.find(
			(f) => f.id === 'objectDefinitionExternalReferenceCode'
		) as ISelectionFilterConfig;

		expect(typeFilter?.apiURL).toContain(
			"objectFolderExternalReferenceCode eq 'L_CMS_FILE_TYPES'"
		);
		expect(typeFilter?.entityFieldType).toBe(EEntityFieldType.STRING);
		expect(typeFilter?.itemLabel).toBe('label.LANG');

		const categoryFilter = filters.find(
			(f) => f.id === 'taxonomyCategoryIds'
		) as ISelectionFilterConfig;
		expect(categoryFilter?.entityFieldType).toBe(
			EEntityFieldType.COLLECTION_INTEGER
		);

		const tagsFilter = filters.find(
			(f) => f.id === 'keywords'
		) as ISelectionFilterConfig;
		expect(tagsFilter?.entityFieldType).toBe(
			EEntityFieldType.COLLECTION_STRING
		);

		const authorFilter = filters.find(
			(f) => f.id === 'creatorId'
		) as ISelectionFilterConfig;
		expect(authorFilter?.apiURL).toBe(
			'/o/headless-cms/v1.0/asset-creators'
		);
		expect(authorFilter?.autocompleteEnabled).toBe(true);
		expect(authorFilter?.entityFieldType).toBe(EEntityFieldType.INTEGER);
		expect(authorFilter?.itemKey).toBe('id');
		expect(authorFilter?.itemLabel).toBe('name');

		const statusFilter = filters.find(
			(f) => f.id === 'status'
		) as ISelectionFilterConfig;

		expect(statusFilter.items).toBeDefined();
		expect(statusFilter.items?.length).toBe(5);
	});

	it('returns the correct grouped filter configurations', () => {
		const groupedFilters = getCMSItemSelectorGroupedFilters();

		expect(groupedFilters.length).toBe(2);
		expect(groupedFilters[0].filters.length).toBe(8);
		expect(groupedFilters[0].filters[0]).toBe('groupIds');
		expect(groupedFilters[0].filters).toContain('cmpProjectObjectEntryIds');
		expect(groupedFilters[0].filters).toContain('extension');
		expect(groupedFilters[1].filters.length).toBe(5);
	});

	it('lets the caller override the space filter id', () => {
		const groupedFilters = getCMSItemSelectorGroupedFilters('scopeGroupId');

		expect(groupedFilters[0].filters[0]).toBe('scopeGroupId');
	});
});
