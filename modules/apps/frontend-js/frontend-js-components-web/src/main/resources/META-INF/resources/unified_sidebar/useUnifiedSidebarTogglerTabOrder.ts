/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useEffect} from 'react';

export function useUnifiedSidebarTogglerTabOrder({
	buttonRef,
	navigationId,
}: {
	buttonRef: React.RefObject<HTMLButtonElement | null>;
	navigationId: string;
}) {
	useEffect(() => {
		const onKeyDown = (event: KeyboardEvent) => {
			const button = buttonRef.current;
			const navigation = document.getElementById(navigationId);

			if (
				event.key !== 'Tab' ||
				!button ||
				!navigation?.querySelector('[data-focus-scope-start="true"]')
			) {
				return;
			}

			const tabbableElements = Array.from(
				navigation.querySelectorAll<HTMLElement>(
					'a[href], button, input, select, textarea, [tabindex]'
				)
			).filter(
				(element) =>
					element.tabIndex >= 0 && !element.matches(':disabled')
			);

			const firstElement = tabbableElements[0];
			const lastElement = tabbableElements[tabbableElements.length - 1];

			let nextElement;

			if (document.activeElement === button) {
				nextElement = event.shiftKey ? lastElement : firstElement;
			}
			else if (
				document.activeElement ===
				(event.shiftKey ? firstElement : lastElement)
			) {
				nextElement = button;
			}

			if (nextElement) {
				event.preventDefault();
				event.stopPropagation();

				nextElement.focus();
			}
		};

		document.addEventListener('keydown', onKeyDown, true);

		return () => document.removeEventListener('keydown', onKeyDown, true);
	}, [buttonRef, navigationId]);
}
