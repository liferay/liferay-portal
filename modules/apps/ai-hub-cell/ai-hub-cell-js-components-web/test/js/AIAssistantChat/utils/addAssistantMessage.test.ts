/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import addAssistantMessage from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/utils/addAssistantMessage';

describe('addAssistantMessage', () => {
	it('adds the message after the existing ones', () => {
		expect(
			addAssistantMessage([{sender: 'user', text: 'Hello'}], {
				sender: 'assistant',
				text: 'Hi',
			})
		).toEqual([
			{sender: 'user', text: 'Hello'},
			{sender: 'assistant', text: 'Hi'},
		]);
	});

	it('merges the images into the last message when it already has images', () => {
		expect(
			addAssistantMessage(
				[{images: ['first'], sender: 'assistant', text: ''}],
				{images: ['second'], sender: 'assistant', text: ''}
			)
		).toEqual([
			{images: ['first', 'second'], sender: 'assistant', text: ''},
		]);
	});
});
