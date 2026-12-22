/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {sub} from 'frontend-js-web';
import React, {useEffect, useId, useState} from 'react';

import CategorizationSuggestions from '../../Categorization/components/CategorizationSuggestions';
import {
	CATEGORIZE_EVENT,
	COMMIT_EVENT,
	CategorizeEventPayload,
} from '../../Categorization/events';
import {getCandidateCategories} from '../../Categorization/services/getCandidateCategories';
import {getExistingTags} from '../../Categorization/services/getExistingTags';
import {ECategorizationAgent, Suggestion} from '../../Categorization/types';
import useCategorizationTargets from '../../Categorization/useCategorizationTargets';
import AIAssistantMessageBalloonIcon from './AIAssistantMessageBalloonIcon';

interface CategorizationMessageBalloonProps extends CategorizeEventPayload {
	setBalloonGenerating: (key: string, generating: boolean) => void;
}

function getKey(suggestion: Suggestion): string {
	return `${suggestion.id ?? suggestion.name}`;
}

export default function CategorizationMessageBalloon({
	agent,
	classNameId,
	cmsGroupId,
	currentCategoryIds,
	currentTagNames,
	scopeId,
	setBalloonGenerating,
	targets,
}: CategorizationMessageBalloonProps) {
	const balloonId = useId();

	const [committedCount, setCommittedCount] = useState(0);
	const [dismissed, setDismissed] = useState<string[]>([]);

	const {resolveTargets, status, stop, suggestions} =
		useCategorizationTargets(agent);

	useEffect(() => {
		let active = true;

		const fetchCandidateCategories = async () => {
			try {
				return {
					candidateCategories: await getCandidateCategories({
						classNameId,
						cmsGroupId,
						scopeId,
					}),
				};
			}
			catch (error) {
				console.warn((error as Error).message);

				return {candidateCategories: []};
			}
		};

		const fetchExistingTags = async () => {
			try {
				return {
					existingTags: await getExistingTags({cmsGroupId, scopeId}),
				};
			}
			catch (error) {
				console.warn((error as Error).message);

				return {existingTags: []};
			}
		};

		(async () => {
			const data =
				agent === ECategorizationAgent.AUTO_CATEGORIZE
					? await fetchCandidateCategories()
					: await fetchExistingTags();

			if (active) {
				resolveTargets(
					{
						appliedCategoryIds: currentCategoryIds,
						appliedTags: currentTagNames,
						...data,
					},
					targets
				);
			}
		})();

		return () => {
			active = false;
		};
	}, [
		agent,
		classNameId,
		cmsGroupId,
		currentCategoryIds,
		currentTagNames,
		resolveTargets,
		scopeId,
		targets,
	]);

	const visibleSuggestions = suggestions.filter(
		(suggestion) => !dismissed.includes(getKey(suggestion))
	);

	const isCategories = agent === ECategorizationAgent.AUTO_CATEGORIZE;

	const committed = committedCount > 0;

	const confirmationMessage = sub(
		isCategories
			? Liferay.Language.get(
					'great-i-have-added-x-categories-to-your-content'
				)
			: Liferay.Language.get('great-i-have-added-x-tags-to-your-content'),
		`${committedCount}`
	);

	const isLoading = status === 'idle';

	useEffect(() => {
		if (!isLoading) {
			return;
		}

		setBalloonGenerating(balloonId, true);

		return () => setBalloonGenerating(balloonId, false);
	}, [balloonId, isLoading, setBalloonGenerating]);

	useEffect(() => {
		if (!isLoading) {
			return;
		}

		const onCategorize = (payload: CategorizeEventPayload) => {
			if (payload.agent === agent && payload.targets?.length) {
				stop();
			}
		};

		Liferay.on(CATEGORIZE_EVENT, onCategorize);

		return () => {
			Liferay.detach(CATEGORIZE_EVENT, onCategorize);
		};
	}, [agent, isLoading, stop]);

	if (isLoading) {
		return null;
	}

	return (
		<>
			<div className="ai-assistant-chat__ai-assistant-message-balloon d-flex flex-column mb-2 rounded">
				<div className="d-flex flex-row">
					<AIAssistantMessageBalloonIcon />

					<div className="flex-grow-1 m-2">
						<CategorizationSuggestions
							committed={committed}
							kind={isCategories ? 'categories' : 'tags'}
							onCommit={(committedSuggestions) => {
								Liferay.fire(COMMIT_EVENT, {
									agent,
									scopeId,
									suggestions: committedSuggestions,
								});

								setCommittedCount(committedSuggestions.length);
							}}
							onDismiss={(suggestion) =>
								setDismissed((previousDismissed) => [
									...previousDismissed,
									getKey(suggestion),
								])
							}
							status={status}
							suggestions={visibleSuggestions}
						/>
					</div>
				</div>
			</div>

			{committed ? (
				<div className="ai-assistant-chat__ai-assistant-message-balloon d-flex flex-column mb-2 rounded">
					<div className="d-flex flex-row">
						<AIAssistantMessageBalloonIcon />

						<div className="flex-grow-1 m-2">
							{confirmationMessage}
						</div>
					</div>
				</div>
			) : null}
		</>
	);
}
