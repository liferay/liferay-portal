/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Text} from '@clayui/core';
import ClayIcon from '@clayui/icon';
import React from 'react';

interface AIHubAgentCardProps {
	aiHubAgentDefinition: AIHubAgentDefinition;
}

export function AIHubAgentCard({
	aiHubAgentDefinition: {description, model, title},
}: AIHubAgentCardProps) {
	return (
		<div className="align-items-center c-gap-3 d-flex lfr-objects__card lfr-objects__card--no-margin p-3">
			<ClayIcon
				className="flex-shrink-0 lexicon-icon-lg text-primary"
				symbol="stars"
			/>

			<div className="c-gap-1 d-flex flex-column">
				<Text size={4} weight="semi-bold">
					{title}
				</Text>

				{description && (
					<Text color="secondary" size={3}>
						{description}
					</Text>
				)}

				{model?.name && (
					<Text color="secondary" size={2}>
						{model.name}
					</Text>
				)}
			</div>
		</div>
	);
}
