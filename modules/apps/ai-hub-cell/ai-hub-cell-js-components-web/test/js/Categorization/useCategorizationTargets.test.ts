/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, renderHook} from '@testing-library/react';

import {ECategorizationAgent} from '../../../src/main/resources/META-INF/resources/js/Categorization/types';
import useCategorizationTargets from '../../../src/main/resources/META-INF/resources/js/Categorization/useCategorizationTargets';

const CANDIDATES = [
	{id: 39001, name: 'International', vocabulary: 'Travel'},
	{id: 39002, name: 'Roadtrip', vocabulary: 'Travel'},
];

describe('useCategorizationTargets', () => {
	it('excludes the applied categories when resolving explicit targets', () => {
		const {result} = renderHook(() =>
			useCategorizationTargets(ECategorizationAgent.AUTO_CATEGORIZE)
		);

		act(() => {
			result.current.resolveTargets(
				{
					appliedCategoryIds: [39001],
					candidateCategories: CANDIDATES,
				},
				['International', 'Roadtrip']
			);
		});

		expect(result.current.suggestions).toEqual([
			{id: 39002, name: 'Roadtrip'},
		]);
	});

	it('excludes the applied tags when resolving explicit targets', () => {
		const {result} = renderHook(() =>
			useCategorizationTargets(ECategorizationAgent.GENERATE_TAGS)
		);

		act(() => {
			result.current.resolveTargets(
				{
					appliedTags: ['japan'],
					existingTags: ['Japan'],
				},
				['Japan', 'kayaking']
			);
		});

		expect(result.current.suggestions).toEqual([
			{isNew: true, name: 'kayaking'},
		]);
	});

	it('stays stopped when the targets resolve after it was stopped', () => {
		const {result} = renderHook(() =>
			useCategorizationTargets(ECategorizationAgent.AUTO_CATEGORIZE)
		);

		act(() => {
			result.current.stop();
		});

		act(() => {
			result.current.resolveTargets({candidateCategories: CANDIDATES}, [
				'International',
			]);
		});

		expect(result.current).toMatchObject({
			status: 'stopped',
			suggestions: [],
		});
	});
});
