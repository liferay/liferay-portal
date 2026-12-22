/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Message} from '../types';

export default function addAssistantMessage(
	messages: Message[],
	assistantMessage: Message
) {
	const lastMessage = messages.at(-1);

	if (lastMessage?.images?.length && assistantMessage.images?.length) {
		return [
			...messages.slice(0, -1),
			{
				...assistantMessage,
				images: [...lastMessage.images, ...assistantMessage.images],
			},
		];
	}

	return [...messages, assistantMessage];
}
