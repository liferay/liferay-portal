/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fireEvent, renderHook} from '@testing-library/react';

import '@testing-library/jest-dom';

import {useUnifiedSidebarTogglerTabOrder} from '../../src/main/resources/META-INF/resources/unified_sidebar/useUnifiedSidebarTogglerTabOrder';

const NAVIGATION_ID = 'navigation';

function renderTabOrder({trapped}: {trapped: boolean}) {
	const toggler = document.createElement('button');

	const navigation = document.createElement('aside');

	navigation.id = NAVIGATION_ID;

	const search = document.createElement('input');

	const item = document.createElement('a');

	item.href = '#item';

	const unreachableItem = document.createElement('a');

	unreachableItem.href = '#unreachable-item';
	unreachableItem.tabIndex = -1;

	navigation.append(search, item, unreachableItem);

	if (trapped) {
		const scopeStart = document.createElement('span');

		scopeStart.dataset.focusScopeStart = 'true';

		navigation.prepend(scopeStart);
	}

	document.body.append(toggler, navigation);

	renderHook(() =>
		useUnifiedSidebarTogglerTabOrder({
			buttonRef: {current: toggler},
			navigationId: NAVIGATION_ID,
		})
	);

	return {item, search, toggler};
}

function tab(shiftKey = false) {
	return fireEvent.keyDown(document.activeElement!, {key: 'Tab', shiftKey});
}

describe('useUnifiedSidebarTogglerTabOrder', () => {
	afterEach(() => {
		document.body.innerHTML = '';
	});

	it('moves from the last item of the trapped navigation to the toggler and on to its first item', () => {
		const {item, search, toggler} = renderTabOrder({trapped: true});

		item.focus();

		expect(tab()).toBe(false);
		expect(toggler).toHaveFocus();

		expect(tab()).toBe(false);
		expect(search).toHaveFocus();
	});

	it('moves backward from the first item of the trapped navigation to the toggler and on to its last item', () => {
		const {item, search, toggler} = renderTabOrder({trapped: true});

		search.focus();

		expect(tab(true)).toBe(false);
		expect(toggler).toHaveFocus();

		expect(tab(true)).toBe(false);
		expect(item).toHaveFocus();
	});

	it('leaves Tab alone when the navigation does not trap the focus', () => {
		const {item} = renderTabOrder({trapped: false});

		item.focus();

		expect(tab()).toBe(true);
		expect(item).toHaveFocus();
	});
});
