/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Dispatch, SetStateAction, useEffect} from 'react';

const MARKERS = ['**', '*', '`'];

const REVEAL_CHARACTERS_PER_TICK = 6;

const REVEAL_TICKS_PER_SECOND = 15;

interface RevealableMessage {
	revealedCharacters?: number;
	streaming?: boolean;
	text: string;
}

export function closeMarkdown(markdown: string): string {
	if ((markdown.match(/^\s*```/gm) ?? []).length % 2) {
		return `${markdown}\n\`\`\``;
	}

	let completedMarkdown = markdown.replace(/\[[^\]\n]*(\]\([^)\n]*)?$/, '');

	let unmarkedMarkdown = completedMarkdown
		.replace(/^\s*```[\s\S]*?^\s*```/gm, '')
		.replace(/`[^`\n]*`/g, '')
		.replace(/(^|\s)\*(?=\s)/gm, '$1');

	for (const marker of MARKERS) {
		const parts = unmarkedMarkdown.split(marker);

		if (parts.length % 2 === 0) {
			completedMarkdown = completedMarkdown.trimEnd();

			completedMarkdown =
				completedMarkdown.endsWith(marker) &&
				unmarkedMarkdown.trimEnd().endsWith(marker)
					? completedMarkdown.slice(0, -marker.length).trimEnd()
					: completedMarkdown + marker;
		}

		unmarkedMarkdown = parts.join('');
	}

	return completedMarkdown;
}

export function finishRevealing<T extends RevealableMessage>(message: T): T {
	return {...message, revealedCharacters: undefined};
}

function reveal<T extends RevealableMessage>(message: T): T {
	if (message.revealedCharacters === undefined) {
		return message;
	}

	let revealedCharacters = message.text.length;

	if (!document.hidden) {
		revealedCharacters = Math.min(
			message.text.length,
			message.revealedCharacters + REVEAL_CHARACTERS_PER_TICK
		);
	}

	if (!message.streaming && revealedCharacters === message.text.length) {
		return finishRevealing(message);
	}

	return {...message, revealedCharacters};
}

export default function useReveal<T extends RevealableMessage>(
	messages: T[],
	setMessages: Dispatch<SetStateAction<T[]>>
) {
	const revealing = messages.some(
		(message) => message.revealedCharacters !== undefined
	);

	useEffect(() => {
		if (!revealing) {
			return;
		}

		const interval = setInterval(
			() =>
				setMessages((previousMessages) => previousMessages.map(reveal)),
			1000 / REVEAL_TICKS_PER_SECOND
		);

		return () => clearInterval(interval);
	}, [revealing, setMessages]);

	return revealing;
}
