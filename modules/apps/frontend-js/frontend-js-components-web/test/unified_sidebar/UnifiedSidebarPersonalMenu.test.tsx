/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import React from 'react';

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import, @liferay/no-extraneous-dependencies
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';

import UnifiedSidebarPersonalMenu from '../../src/main/resources/META-INF/resources/unified_sidebar/UnifiedSidebarPersonalMenu';

const DEFAULT_PROPS = {
	color: 3,
	isImpersonated: false,
	itemsURL: '/items-url',
	notificationsCount: 0,
	showColorSchemeButton: false,
	userName: 'Test Test',
	visible: true,
};

describe('UnifiedSidebarPersonalMenu', () => {
	afterEach(() => {
		jest.restoreAllMocks();
	});

	it('shows a notifications link with a singular or plural name only with unread notifications', () => {
		const messages: Record<string, string> = {
			'x-new-notification': '{0} New Notification',
			'x-new-notifications': '{0} New Notifications',
		};

		jest.spyOn(Liferay.Language, 'get').mockImplementation(
			(key: string) => messages[key] ?? key
		);

		const {rerender} = render(
			<UnifiedSidebarPersonalMenu
				{...DEFAULT_PROPS}
				notificationsCount={3}
				notificationsURL="/notifications"
			/>
		);

		expect(
			screen.getByRole('link', {name: '3 New Notifications'})
		).toHaveAttribute('href', '/notifications');

		rerender(
			<UnifiedSidebarPersonalMenu
				{...DEFAULT_PROPS}
				notificationsCount={1}
				notificationsURL="/notifications"
			/>
		);

		expect(
			screen.getByRole('link', {name: '1 New Notification'})
		).toHaveAttribute('href', '/notifications');

		rerender(
			<UnifiedSidebarPersonalMenu
				{...DEFAULT_PROPS}
				notificationsCount={0}
				notificationsURL="/notifications"
			/>
		);

		expect(screen.queryByRole('link')).not.toBeInTheDocument();
	});

	it('shows the portrait and the impersonation mark only when the user has them', () => {
		const {rerender} = render(
			<UnifiedSidebarPersonalMenu
				{...DEFAULT_PROPS}
				isImpersonated
				userPortraitURL="/portrait"
			/>
		);

		const trigger = screen.getByRole('button', {name: /x-user-profile/});

		expect(trigger.querySelector('img')).toHaveAttribute(
			'src',
			'/portrait'
		);
		expect(
			trigger.querySelector(
				'.unified-sidebar-personal-menu-impersonation'
			)
		).toBeInTheDocument();

		rerender(<UnifiedSidebarPersonalMenu {...DEFAULT_PROPS} />);

		expect(trigger.querySelector('img')).not.toBeInTheDocument();
		expect(
			trigger.querySelector(
				'.unified-sidebar-personal-menu-impersonation'
			)
		).not.toBeInTheDocument();
	});

	it('has no accessibility violations', async () => {
		const {container} = render(
			<UnifiedSidebarPersonalMenu
				{...DEFAULT_PROPS}
				isImpersonated
				notificationsCount={2}
				notificationsURL="/notifications"
			/>
		);

		await checkAccessibility({bestPractices: true, context: container});
	});
});
