/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useCallback, useEffect, useRef} from 'react';

const SETTLE_TIMEOUT = 500;

export function useUnifiedSidebarFocusReturn({
	buttonRef,
	navigationId,
	visible,
}: {
	buttonRef: React.RefObject<HTMLButtonElement | null>;
	navigationId: string;
	visible: boolean;
}) {
	const shouldFocusRef = useRef(false);

	const trackFocus = useCallback(
		(visible: boolean) => {
			shouldFocusRef.current = visible
				? document.activeElement === buttonRef.current
				: !!document
						.getElementById(navigationId)
						?.contains(document.activeElement);
		},
		[buttonRef, navigationId]
	);

	useEffect(() => {
		const button = buttonRef.current;

		if (!button) {
			return;
		}

		let frameId: number;
		let left = button.getBoundingClientRect().left;
		let stableFrames = 0;

		const start = performance.now();

		const cancelFocus = () => {
			shouldFocusRef.current = false;
		};

		const removeInputListeners = () => {
			document.removeEventListener('keydown', cancelFocus, true);
			document.removeEventListener('pointerdown', cancelFocus, true);
		};

		if (visible) {
			document.addEventListener('keydown', cancelFocus, true);
			document.addEventListener('pointerdown', cancelFocus, true);
		}

		const focusWhenSettled = () => {
			const currentLeft = button.getBoundingClientRect().left;

			const settled =
				currentLeft === left &&
				!document
					.getElementById(navigationId)
					?.classList.contains('c-slideout-transition');

			stableFrames = settled ? stableFrames + 1 : 0;

			left = currentLeft;

			if (
				stableFrames >= 2 ||
				performance.now() - start > SETTLE_TIMEOUT
			) {
				removeInputListeners();

				if (
					shouldFocusRef.current ||
					document.activeElement === button
				) {
					shouldFocusRef.current = false;

					button.blur();

					frameId = requestAnimationFrame(() => button.focus());
				}

				return;
			}

			frameId = requestAnimationFrame(focusWhenSettled);
		};

		frameId = requestAnimationFrame(focusWhenSettled);

		return () => {
			cancelAnimationFrame(frameId);

			removeInputListeners();
		};
	}, [buttonRef, navigationId, visible]);

	return trackFocus;
}
