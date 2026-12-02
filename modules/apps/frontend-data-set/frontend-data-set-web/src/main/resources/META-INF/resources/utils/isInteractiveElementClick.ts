/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

const INTERACTIVE_ELEMENTS_SELECTOR = [
	'[role="button"]',
	'[role="checkbox"]',
	'[role="link"]',
	'[role="menuitem"]',
	'a',
	'button',
	'input',
	'label',
	'select',
	'textarea',
].join(',');

const isInteractiveElementClick = function (
	event: React.MouseEvent<HTMLElement>
): boolean {
	const interactiveElement = (event.target as Element).closest(
		INTERACTIVE_ELEMENTS_SELECTOR
	);

	return (
		!!interactiveElement &&
		interactiveElement !== event.currentTarget &&
		event.currentTarget.contains(interactiveElement)
	);
};

export default isInteractiveElementClick;
