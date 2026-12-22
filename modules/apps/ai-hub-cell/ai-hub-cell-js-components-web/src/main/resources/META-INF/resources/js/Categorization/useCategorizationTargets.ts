/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useCallback, useRef, useState} from 'react';

import {
	CategorizationContext,
	CategorizationStatus,
	ECategorizationAgent,
	Suggestion,
} from './types';

function resolveTargetSuggestions(
	agent: ECategorizationAgent,
	context: CategorizationContext,
	targets: string[]
): Suggestion[] {
	const suggestions: Suggestion[] = [];

	if (agent === ECategorizationAgent.AUTO_CATEGORIZE) {
		const appliedCategoryIds = new Set(context.appliedCategoryIds ?? []);
		const candidateCategories = context.candidateCategories ?? [];
		const seen = new Set<number>();

		targets.forEach((target) => {
			const name = target.trim().toLowerCase();

			const candidateCategory = candidateCategories.find(
				(candidate) => candidate.name.trim().toLowerCase() === name
			);

			if (
				candidateCategory &&
				!appliedCategoryIds.has(candidateCategory.id) &&
				!seen.has(candidateCategory.id)
			) {
				seen.add(candidateCategory.id);

				suggestions.push({
					id: candidateCategory.id,
					name: candidateCategory.name,
				});
			}
		});

		return suggestions;
	}

	const appliedTags = new Set(
		(context.appliedTags ?? []).map((appliedTag) =>
			appliedTag.toLowerCase()
		)
	);

	const existingTagsByLowerCase = new Map<string, string>();

	(context.existingTags ?? []).forEach((existingTag) =>
		existingTagsByLowerCase.set(existingTag.toLowerCase(), existingTag)
	);

	const seen = new Set<string>();

	targets.forEach((target) => {
		const name = target.trim();
		const lowerCaseName = name.toLowerCase();

		if (
			!name ||
			appliedTags.has(lowerCaseName) ||
			seen.has(lowerCaseName)
		) {
			return;
		}

		seen.add(lowerCaseName);

		const existingTag = existingTagsByLowerCase.get(lowerCaseName);

		suggestions.push({
			isNew: existingTag === undefined,
			name: existingTag ?? name,
		});
	});

	return suggestions;
}

export default function useCategorizationTargets(agent: ECategorizationAgent) {
	const [status, setStatus] = useState<CategorizationStatus>('idle');
	const [suggestions, setSuggestions] = useState<Suggestion[]>([]);

	const stoppedRef = useRef<boolean>(false);

	const resolveTargets = useCallback(
		(context: CategorizationContext, targets: string[]) => {
			if (stoppedRef.current) {
				return;
			}

			const resolved = resolveTargetSuggestions(agent, context, targets);

			setSuggestions(resolved);
			setStatus(resolved.length ? 'ready' : 'empty');
		},
		[agent]
	);

	const stop = useCallback(() => {
		stoppedRef.current = true;

		setStatus('stopped');
	}, []);

	return {
		resolveTargets,
		status,
		stop,
		suggestions,
	};
}
