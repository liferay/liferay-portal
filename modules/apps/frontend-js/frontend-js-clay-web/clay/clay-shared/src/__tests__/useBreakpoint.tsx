/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, renderHook} from '@testing-library/react';

import {Breakpoint, useBreakpoint} from '../useBreakpoint';

type ChangeListener = (event: {matches: boolean}) => void;

function mockViewport(initialWidth: number) {
	const listeners = new Map<ChangeListener, number>();

	let width = initialWidth;

	Object.defineProperty(window, 'matchMedia', {
		configurable: true,
		value: (query: string) => {
			const minWidth = Number(/\d+/.exec(query)![0]);

			return {
				addEventListener: (_type: string, listener: ChangeListener) =>
					listeners.set(listener, minWidth),
				matches: width >= minWidth,
				removeEventListener: (
					_type: string,
					listener: ChangeListener
				) => listeners.delete(listener),
			};
		},
	});

	return {
		listeners,
		resize(nextWidth: number) {
			act(() => {
				width = nextWidth;

				listeners.forEach((minWidth, listener) =>
					listener({matches: nextWidth >= minWidth})
				);
			});
		},
	};
}

describe('useBreakpoint', () => {
	it.each<[Breakpoint, number]>([
		['sm', 576],
		['md', 768],
		['lg', 992],
		['xl', 1200],
	])('follows the viewport across the %s breakpoint', (breakpoint, width) => {
		const viewport = mockViewport(width);

		const {result} = renderHook(() => useBreakpoint(breakpoint));

		expect(result.current).toBe(true);

		viewport.resize(width - 1);

		expect(result.current).toBe(false);

		viewport.resize(width);

		expect(result.current).toBe(true);
	});

	it('stops listening on unmount', () => {
		const viewport = mockViewport(992);

		const {unmount} = renderHook(() => useBreakpoint('lg'));

		expect(viewport.listeners.size).toBe(1);

		unmount();

		expect(viewport.listeners.size).toBe(0);
	});
});
