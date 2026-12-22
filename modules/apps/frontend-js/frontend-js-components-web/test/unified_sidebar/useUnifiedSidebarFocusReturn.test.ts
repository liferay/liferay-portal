/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, fireEvent, renderHook} from '@testing-library/react';

import '@testing-library/jest-dom';

import {useUnifiedSidebarFocusReturn} from '../../src/main/resources/META-INF/resources/unified_sidebar/useUnifiedSidebarFocusReturn';

const NAVIGATION_ID = 'navigation';

function advanceFrames(milliseconds: number) {
	act(() => {
		jest.advanceTimersByTime(milliseconds);
	});
}

function renderFocusReturn(visible: boolean) {
	const navigation = document.createElement('aside');

	navigation.classList.add('c-slideout-transition');
	navigation.id = NAVIGATION_ID;
	navigation.tabIndex = -1;

	const item = document.createElement('a');

	item.href = '#item';

	navigation.append(item);

	const toggler = document.createElement('button');

	document.body.append(navigation, toggler);

	const {rerender, result} = renderHook(
		({visible}) =>
			useUnifiedSidebarFocusReturn({
				buttonRef: {current: toggler},
				navigationId: NAVIGATION_ID,
				visible,
			}),
		{initialProps: {visible: !visible}}
	);

	if (visible) {
		toggler.focus();

		advanceFrames(600);
	}
	else {
		item.focus();
	}

	act(() => {
		result.current(visible);
	});

	rerender({visible});

	if (visible) {
		navigation.focus();
	}
	else {

		// Hiding the closed panel drops the focus to the body

		item.blur();
	}

	return {navigation, toggler};
}

describe('useUnifiedSidebarFocusReturn', () => {
	beforeEach(() => {
		jest.useFakeTimers();
	});

	afterEach(() => {
		jest.useRealTimers();

		document.body.innerHTML = '';
	});

	it('focuses the toggler once the navigation stops sliding', () => {
		const {navigation, toggler} = renderFocusReturn(false);

		advanceFrames(100);

		expect(toggler).not.toHaveFocus();

		navigation.classList.remove('c-slideout-transition');

		advanceFrames(100);

		expect(toggler).toHaveFocus();
	});

	it('focuses the toggler when the navigation never stops sliding', () => {
		const {toggler} = renderFocusReturn(false);

		advanceFrames(600);

		expect(toggler).toHaveFocus();
	});

	it('keeps the focus on the toggler after pinning', () => {
		const {navigation, toggler} = renderFocusReturn(true);

		navigation.classList.remove('c-slideout-transition');

		advanceFrames(100);

		expect(toggler).toHaveFocus();
	});

	it('leaves the focus where the user moves it while pinning', () => {
		const {navigation} = renderFocusReturn(true);

		fireEvent.pointerDown(navigation);

		navigation.classList.remove('c-slideout-transition');

		advanceFrames(100);

		expect(navigation).toHaveFocus();
	});
});
