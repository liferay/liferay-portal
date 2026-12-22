/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export enum ECategorizationAgent {
	AUTO_CATEGORIZE = 'L_AUTO_CATEGORIZE',
	GENERATE_TAGS = 'L_GENERATE_TAGS',
}

export const CATEGORIZATION_INTENT_AGENT = 'L_CATEGORIZATION_INTENT';

export type CategorizationStatus = 'empty' | 'idle' | 'ready' | 'stopped';

export interface CandidateCategory {
	id: number;
	name: string;
	vocabulary: string;
}

export interface CategorizationContext {
	appliedCategoryIds?: number[];
	appliedTags?: string[];
	candidateCategories?: CandidateCategory[];
	existingTags?: string[];
}

export interface IntentAction {
	agent: 'categorize' | 'tag';
	count: number;
	targets: string[];
}

export interface IntentVerdict {
	actions: IntentAction[];
	passthrough: boolean;
}

export interface Suggestion {
	id?: number;
	isNew?: boolean;
	name: string;
}
