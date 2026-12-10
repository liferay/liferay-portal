/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import React from 'react';

import '@testing-library/jest-dom';

import UnifiedSidebar from '../../src/main/resources/META-INF/resources/unified_sidebar/UnifiedSidebar';
import UnifiedSidebarNavigation from '../../src/main/resources/META-INF/resources/unified_sidebar/UnifiedSidebarNavigation';
import {UnifiedSidebarItem} from '../../src/main/resources/META-INF/resources/unified_sidebar/types';

const ITEMS: Array<UnifiedSidebarItem> = [
	{
		href: '/web/guest/pages',
		id: 'pages',
		label: 'Pages',
	},
	{
		href: '/web/guest/documents',
		id: 'documents',
		label: 'Documents',
	},
];

function renderComponent(
	props: Partial<React.ComponentProps<typeof UnifiedSidebarNavigation>> = {}
) {
	return render(
		<UnifiedSidebar categoryImageUrl="imageURL" label="Site Menu" open>
			<UnifiedSidebarNavigation
				active="pages"
				empty={false}
				expandedKeys={new Set()}
				initialExpandedKeys={new Set()}
				items={ITEMS}
				label="Site Menu"
				onExpandedChange={() => {}}
				{...props}
			>
				{(item) => (
					<UnifiedSidebarNavigation.Item
						href={item.href}
						key={item.id}
						textValue={item.label}
					>
						{item.label}
					</UnifiedSidebarNavigation.Item>
				)}
			</UnifiedSidebarNavigation>
		</UnifiedSidebar>
	);
}

describe('UnifiedSidebarNavigation', () => {
	beforeEach(() => {
		(window as any).IntersectionObserver = class {
			disconnect() {}

			observe() {}

			unobserve() {}
		};
	});

	afterEach(() => {
		delete (window as any).IntersectionObserver;
	});

	it('renders the items with the active one', () => {
		renderComponent();

		const navigation = screen.getByRole('navigation', {name: 'Site Menu'});

		expect(navigation).toContainElement(screen.getByText('Pages'));
		expect(screen.getByText('Pages')).toHaveClass('active');
		expect(screen.getByText('Documents')).toHaveAttribute(
			'href',
			'/web/guest/documents'
		);
	});

	it('makes the active item the tab stop', () => {
		renderComponent({active: 'documents'});

		expect(screen.getByText('Documents')).toHaveAttribute('tabindex', '0');
		expect(screen.getByText('Pages')).toHaveAttribute('tabindex', '-1');
	});

	it('renders an empty state when nothing matches', () => {
		renderComponent({empty: true});

		expect(screen.getByText('no-matching-items')).toBeInTheDocument();
		expect(screen.queryByText('Pages')).not.toBeInTheDocument();
	});

	it('renders the footer after the items', () => {
		renderComponent({footer: <p>Banner</p>});

		expect(screen.getByText('Banner')).toBeInTheDocument();
	});
});
