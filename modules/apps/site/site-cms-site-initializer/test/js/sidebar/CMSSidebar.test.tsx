/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import CMSSidebar from '../../../src/main/resources/META-INF/resources/js/sidebar/CMSSidebar';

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
			matches: false,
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
				<img alt="" src="/logo.svg" />
				<h1 class="cms-title">Liferay CMS</h1>
			</nav>`
		);

		jest.spyOn(Liferay, 'fire');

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

		jest.restoreAllMocks();

		Liferay.Util = util;
	});

	it('renders the navigation with the active item', () => {
		renderComponent();

		const navigation = screen.getByRole('navigation', {
			name: 'Liferay CMS',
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

	it('toggles from the page bar trigger', async () => {
		renderComponent();

		const trigger = document.querySelector(
			'.cms-control-menu .sidebar-toggle'
		)!;

		expect(trigger).not.toBeDisabled();
		expect(trigger).toHaveAttribute('aria-controls', 'navigationId');
		expect(trigger).toHaveAttribute('aria-expanded', 'true');

		await userEvent.click(trigger);

		expect(Liferay.fire).toHaveBeenCalledWith('cmsSidebarStateRequested', {
			visible: false,
		});
	});

	it('has no accessibility violations', async () => {
		const {container} = renderComponent();

		await checkAccessibility({bestPractices: true, context: container});
	});
});
