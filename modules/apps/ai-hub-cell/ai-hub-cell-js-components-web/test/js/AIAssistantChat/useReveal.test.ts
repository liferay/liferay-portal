/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {closeMarkdown} from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/useReveal';

describe('closeMarkdown', () => {
	it('closes the formatting that is still open', () => {
		expect(closeMarkdown('Run `yarn te')).toBe('Run `yarn te`');
		expect(closeMarkdown('Some **bold te')).toBe('Some **bold te**');
		expect(closeMarkdown('Some **bold*')).toBe('Some **bold**');
		expect(closeMarkdown('Some *italic **bold')).toBe(
			'Some *italic **bold***'
		);
	});

	it('hides a link until it is complete', () => {
		expect(closeMarkdown('See [the gui')).toBe('See ');
		expect(closeMarkdown('See [the guide](https://lifer')).toBe('See ');
		expect(closeMarkdown('See [the guide](https://liferay.com)')).toBe(
			'See [the guide](https://liferay.com)'
		);
	});

	it('hides a marker with no text after it', () => {
		expect(closeMarkdown('Some *')).toBe('Some');
		expect(closeMarkdown('Some **')).toBe('Some');
		expect(closeMarkdown('Some `')).toBe('Some');
	});

	it('keeps complete markdown as it is', () => {
		expect(closeMarkdown('* An item with `code`')).toBe(
			'* An item with `code`'
		);
		expect(closeMarkdown('**Done** and *sent*')).toBe(
			'**Done** and *sent*'
		);
	});
});
