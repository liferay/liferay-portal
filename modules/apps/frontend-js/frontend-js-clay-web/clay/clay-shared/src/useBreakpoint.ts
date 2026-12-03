/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useEffect, useState} from 'react';

const BREAKPOINTS = {
	lg: 992,
	md: 768,
	sm: 576,
	xl: 1200,
} as const;

export type Breakpoint = keyof typeof BREAKPOINTS;

function getMediaQueryList(breakpoint: Breakpoint) {
	if (typeof window === 'undefined' || !window.matchMedia) {
		return null;
	}

	return window.matchMedia(`(min-width: ${BREAKPOINTS[breakpoint]}px)`);
}

/**
 * Returns whether the viewport width is at or above the given Clay grid
 * breakpoint. It is mobile-first, so it has the same meaning as the
 * `media-breakpoint-up` Sass mixin of `@clayui/css`. Use `!useBreakpoint('lg')`
 * for the viewports below the breakpoint.
 */
export function useBreakpoint(breakpoint: Breakpoint): boolean {
	const [matches, setMatches] = useState<boolean>(() => {
		return getMediaQueryList(breakpoint)?.matches ?? false;
	});

	useEffect(() => {
		const mediaQueryList = getMediaQueryList(breakpoint);

		if (!mediaQueryList) {
			return;
		}

		setMatches(mediaQueryList.matches);

		const handleChange = (event: MediaQueryListEvent) => {
			setMatches(event.matches);
		};

		mediaQueryList.addEventListener('change', handleChange);

		return () => {
			mediaQueryList.removeEventListener('change', handleChange);
		};
	}, [breakpoint]);

	return matches;
}
