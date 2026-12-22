/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {CategorizationCommitSuggestion} from '../../../common/services/CategorizationSuggestionService';

export const AUTO_CATEGORIZE_AGENT = 'L_AUTO_CATEGORIZE';

export const CATEGORIZE_CONTENT_AGENT = 'L_CATEGORIZE_CONTENT';

export const CATEGORIZE_CONTENT_COUNT = 3;

export const CATEGORIZE_EVENT = 'cms:aiAssistant:categorize';

export const COMMIT_EVENT = 'cms:aiAssistant:commit';

export const GENERATE_TAGS_AGENT = 'L_GENERATE_TAGS';

export const REQUEST_CATEGORIZE_EVENT = 'cms:aiAssistant:requestCategorize';

export const TAG_CONTENT_AGENT = 'L_TAG_CONTENT';

export const TAG_CONTENT_COUNT = 3;

export interface CategorizationAction {
	agent: 'categorize' | 'tag';
	count?: number;
	targets?: string[];
}

export interface CategorizationCommitPayload {
	agent:
		| typeof AUTO_CATEGORIZE_AGENT
		| typeof CATEGORIZE_CONTENT_AGENT
		| typeof GENERATE_TAGS_AGENT
		| typeof TAG_CONTENT_AGENT;
	scopeId?: number | string;
	suggestions: CategorizationCommitSuggestion[];
}

export type {CategorizationCommitSuggestion};

export interface CategorizeEventPayload {
	agent: typeof AUTO_CATEGORIZE_AGENT | typeof GENERATE_TAGS_AGENT;
	classNameId?: number;
	cmsGroupId: number | string;
	content: string;
	count?: number;
	currentCategoryIds?: number[];
	currentTagNames?: string[];
	scopeId: number | string;
	suppressUserMessage?: boolean;
	targets?: string[];
}

export interface RequestCategorizePayload {
	actions: CategorizationAction[];
}

export function startCategorizeContent({
	appliedCategoryIds,
	classNameId,
	content,
	count = CATEGORIZE_CONTENT_COUNT,
	id,
	message,
	spaceId,
}: {
	appliedCategoryIds: number[];
	classNameId: number;
	content: string;
	count?: number;
	id?: number;
	message?: string;
	spaceId?: number | string;
}) {
	Liferay.fire('openAIAssistantChat', {
		agentContext: {
			count,
			entries: JSON.stringify([
				{
					appliedCategories: appliedCategoryIds,
					classNameId,
					content,
					id,
					spaceId,
				},
			]),
		},
		agentDefinitionExternalReferenceCode: CATEGORIZE_CONTENT_AGENT,
		message,
	});
}

export function startTagContent({
	appliedTagNames,
	classNameId,
	content,
	count = TAG_CONTENT_COUNT,
	id,
	message,
	spaceId,
}: {
	appliedTagNames: string[];
	classNameId: number;
	content: string;
	count?: number;
	id?: number;
	message?: string;
	spaceId?: number | string;
}) {
	Liferay.fire('openAIAssistantChat', {
		agentContext: {
			count,
			entries: JSON.stringify([
				{
					appliedTags: appliedTagNames,
					classNameId,
					content,
					id,
					spaceId,
				},
			]),
		},
		agentDefinitionExternalReferenceCode: TAG_CONTENT_AGENT,
		message,
	});
}
