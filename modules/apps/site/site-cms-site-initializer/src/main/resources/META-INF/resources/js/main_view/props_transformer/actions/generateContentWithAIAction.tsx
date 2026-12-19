/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

interface GenerateContentWithAIData {
	action: 'generateContentWithAI';
	message: string;
}

export default function generateContentWithAIAction(
	data: GenerateContentWithAIData
) {
	Liferay.fire('openAIAssistantChat', {message: data.message});
}
