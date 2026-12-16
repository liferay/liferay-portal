/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import CMSSidebar from '../../../src/main/resources/META-INF/resources/js/sidebar/CMSSidebar';

jest.mock('@clayui/shared', () => ({
	...jest.requireActual('@clayui/shared'),
	useIsMobileDevice: () => false,
}));

const SECTIONS: React.ComponentProps<typeof CMSSidebar>['sections'] = [
	{
		key: 'primary',
		props: {
			active: '2',
			expandedKeys: ['1'],
			navItems: [
				{
					id: '1',
					items: [
						{
							href: '/web/cms/all',
							icon: 'folder',
							id: '2',
							label: 'All',
						},
						{
							href: '/web/cms/files',
							icon: 'documents-and-media',
							id: '3',
							label: 'Files',
						},
					],
					label: 'Assets',
				},
			],
		},
		type: 'navigation',
	},
	{
		key: 'spaces',
		props: {
			allSpacesActive: false,
			allSpacesURL: '/web/cms/all-spaces',
			assetLibraries: [
				{
					id: 4,
					name: 'Marketing',
					settings: {logoColor: 'outline-0'},
					url: '/web/cms/spaces/4',
				},
			],
			assetLibrariesCount: 1,
			newSpaceURL: '/web/cms/new-space',
			showAddButton: true,
		},
		type: 'spaces',
	},
];

const PERSONAL_MENU: React.ComponentProps<typeof CMSSidebar>['personalMenu'] = {
	color: 3,
	isImpersonated: false,
	itemsURL: '/items-url',
	notificationsCount: 0,
	showColorSchemeButton: false,
	userName: 'Test Test',
};

function getTrigger() {
	return document.querySelector<HTMLButtonElement>(
		'.cms-control-menu .sidebar-toggle'
	)!;
}

function renderComponent(
	props: Partial<React.ComponentProps<typeof CMSSidebar>> = {}
) {
	return render(
		<CMSSidebar
			expandedKeys={null}
			expandedKeysSessionKey="expandedKeysSessionKey"
			navigationId="navigationId"
			preview={false}
			sections={SECTIONS}
			showBanner={false}
			sidebarStateSessionKey="com.liferay.application.list_sidebarState"
			visible
			{...props}
		/>
	);
}

describe('CMSSidebar', () => {
	const util = Liferay.Util;

	beforeEach(() => {
		(window as any).IntersectionObserver = class {
			disconnect() {}

			observe() {}

			unobserve() {}
		};

		(window as any).matchMedia = (query: string) => ({
			addEventListener: () => {},
			matches: true,
			media: query,
			removeEventListener: () => {},
		});

		document.body.classList.add('cms-sidebar-open');

		document.body.insertAdjacentHTML(
			'afterbegin',
			`<nav class="cms-control-menu">
				<button aria-expanded="true" class="sidebar-toggle" data-titleclose="close-sidebar" data-titleopen="open-sidebar" disabled type="button">
					<span class="inline-item">open</span>
					<span class="hide inline-item">closed</span>
				</button>
				<h1 class="cms-title">Content Hub</h1>
			</nav>`
		);

		Liferay.Util = {
			...Liferay.Util,
			Session: {
				get: jest.fn(),
				set: jest.fn(() => Promise.resolve()),
			},
		};
	});

	afterEach(() => {
		delete (window as any).IntersectionObserver;
		delete (window as any).matchMedia;

		document.body.classList.remove(
			'c-slideout-transition',
			'c-slideout-transition-in',
			'c-slideout-transition-out',
			'cms-sidebar-open'
		);

		document.querySelector('.cms-control-menu')?.remove();

		Liferay.Util = util;
	});

	it('has no accessibility violations', async () => {
		const {container} = renderComponent();

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('hides the page bar trigger while pinned', async () => {
		renderComponent();

		expect(getTrigger()).not.toBeVisible();

		await userEvent.click(screen.getByLabelText('close-menu'));

		expect(getTrigger()).toBeVisible();
	});

	it('keeps the focus on the toggle when unpinned from it', async () => {
		renderComponent();

		const toggle = screen.getByLabelText('close-menu');

		toggle.focus();

		await userEvent.keyboard('{Enter}');

		await waitFor(() =>
			expect(toggle).toHaveAttribute('aria-expanded', 'false')
		);

		expect(toggle).toHaveFocus();
	});

	it('renders the navigation with the active item', () => {
		renderComponent();

		const navigation = screen.getByRole('navigation', {
			name: 'Content Hub',
		});

		expect(within(navigation).getByText('Assets')).toHaveAttribute(
			'aria-expanded',
			'true'
		);
		expect(within(navigation).getByText('All')).toHaveClass('active');
		expect(within(navigation).getByText('Files')).toHaveAttribute(
			'href',
			'/web/cms/files'
		);
	});

	it('renders pinned in the page editor and leaves the page bar trigger alone', async () => {
		renderComponent({preview: true, visible: false});

		expect(
			screen.getByRole('navigation', {name: 'Content Hub'})
		).toBeVisible();

		const trigger = getTrigger();

		expect(trigger).toBeDisabled();
		expect(trigger).toBeVisible();
		expect(trigger).not.toHaveAttribute('aria-controls');

		await userEvent.click(screen.getByLabelText('close-menu'));

		await userEvent.keyboard('{Control>}{Alt>}m{/Alt}{/Control}');

		expect(
			screen.getByRole('navigation', {name: 'Content Hub'})
		).toBeVisible();
		expect(document.body).toHaveClass('cms-sidebar-open');
		expect(document.body).not.toHaveClass('c-slideout-transition');
		expect(Liferay.Util.Session.set).not.toHaveBeenCalled();
	});

	it('renders the navigation with the product name when the page bar has no title', () => {
		document.querySelector('.cms-title')?.remove();

		renderComponent();

		expect(
			screen.getByRole('navigation', {name: 'content-hub'})
		).toBeInTheDocument();
	});

	it('renders the spaces with links and the button to add one', () => {
		renderComponent();

		expect(screen.getByText('spaces')).toHaveAttribute(
			'aria-expanded',
			'true'
		);
		expect(screen.getByText('Marketing').closest('a')).toHaveAttribute(
			'href',
			'/web/cms/spaces/4'
		);
		expect(screen.getByText('all-spaces-x')).toHaveAttribute(
			'href',
			'/web/cms/all-spaces'
		);
		expect(
			screen.getByRole('menuitem', {name: 'add-space'})
		).toBeInTheDocument();
	});

	it('shows the CMS product icon in the header of the peek', async () => {
		renderComponent({visible: false});

		await userEvent.hover(getTrigger());

		expect(
			screen.getByLabelText('pin-menu').querySelector('img')
		).toHaveAttribute(
			'src',
			`${Liferay.ThemeDisplay.getPathThemeImages()}/product_icons/cms_sm.svg`
		);
	});

	it('toggles from the page bar trigger', async () => {
		renderComponent({visible: false});

		const trigger = getTrigger();

		expect(trigger).not.toBeDisabled();
		expect(trigger).toHaveAttribute('aria-controls', 'navigationId');
		expect(trigger).toHaveAttribute('aria-expanded', 'false');

		await userEvent.click(trigger);

		expect(trigger).toHaveAttribute('aria-expanded', 'true');
	});

	it('renders the personal menu except in the preview', () => {
		const {unmount} = renderComponent({personalMenu: PERSONAL_MENU});

		expect(
			screen.getByRole('button', {name: /x-user-profile/})
		).toBeInTheDocument();

		unmount();

		renderComponent({personalMenu: PERSONAL_MENU, preview: true});

		expect(
			screen.queryByRole('button', {name: /x-user-profile/})
		).not.toBeInTheDocument();
	});
});
