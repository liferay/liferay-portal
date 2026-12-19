/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import generateContentWithAIAction from '../../../../../src/main/resources/META-INF/resources/js/main_view/props_transformer/actions/generateContentWithAIAction';

const data = {
	action: 'generateContentWithAI' as const,
	message: 'Generate Content',
};

describe('generateContentWithAIAction', () => {
	let fireSpy: jest.SpyInstance;

	beforeEach(() => {
		fireSpy = jest.spyOn(Liferay, 'fire').mockImplementation(() => {});
	});

	afterEach(() => {
		jest.clearAllMocks();
		jest.restoreAllMocks();
	});

	it('opens the chat with the message', () => {
		generateContentWithAIAction(data);

		expect(fireSpy).toHaveBeenCalledTimes(1);
		expect(fireSpy).toHaveBeenCalledWith('openAIAssistantChat', {
			message: 'Generate Content',
		});
	});
});
