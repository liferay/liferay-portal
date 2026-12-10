/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import React from 'react';

import {VerticalNav} from '../';

type Item = {
	active?: boolean;
	disabled?: boolean;
	href?: string;
	id: number | string;
	initialExpanded?: boolean;
	items?: Array<Item>;
	label: string;
};

function getItems(): Array<Item> {
	return [
		{href: '#home', id: 'home', label: 'Home'},
		{
			id: 'design',
			items: [
				{href: '#style-books', id: 'styleBooks', label: 'Style Books'},
				{href: '#web-content', id: 'webContent', label: 'Web Content'},
			],
			label: 'Design',
		},
		{href: '#about', id: 'about', label: 'About'},
	];
}

function renderVerticalNav({
	active,
	expandedKeys = new Set(),
	items = getItems(),
}: {
	active?: string;
	expandedKeys?: Set<React.Key>;
	items?: Array<Item>;
}) {
	const renderNav = (items: Array<Item>) => (
		<VerticalNav
			active={active}
			aria-label="vertical navbar"
			defaultExpandedKeys={expandedKeys}
			items={items}
		>
			{(item: Item) => {
				if (item.disabled) {
					return (
						<li className="nav-item" key={item.id} role="none">
							<button
								className="nav-link"
								disabled
								role="menuitem"
								type="button"
							>
								{item.label}
							</button>
						</li>
					);
				}

				return (
					<VerticalNav.Item
						active={item.active}
						href={item.href}
						initialExpanded={item.initialExpanded}
						items={item.items}
						key={item.id}
						textValue={item.label}
					>
						{item.label}
					</VerticalNav.Item>
				);
			}}
		</VerticalNav>
	);

	const result = render(renderNav(items));

	return {
		...result,
		rerender: () => result.rerender(renderNav(getItems())),
	};
}

function getTabStops() {
	return screen
		.getAllByRole('menuitem')
		.filter((element) => element.getAttribute('tabindex') === '0')
		.map((element) => element.textContent);
}

describe('VerticalNav incremental interactions', () => {
	describe('VerticalNav initial tab stop', () => {
		it('is the active item', () => {
			renderVerticalNav({
				active: 'webContent',
				expandedKeys: new Set(['design']),
			});

			expect(getTabStops()).toEqual(['Web Content']);
		});

		it('is the collapsed ancestor of the active item', () => {
			renderVerticalNav({
				active: 'webContent',
			});

			expect(getTabStops()).toEqual(['Design']);
			expect(
				screen.getByRole('menuitem', {name: 'Design'})
			).toHaveAttribute('aria-expanded', 'false');
		});

		it('is the item flagged as active when there is no active prop', () => {
			const [home, design, about] = getItems();

			renderVerticalNav({
				expandedKeys: new Set(['design']),
				items: [
					home!,
					{
						...design!,
						items: design!.items!.map((item) => ({
							...item,
							active: item.id === 'webContent',
						})),
					},
					about!,
				],
			});

			expect(getTabStops()).toEqual(['Web Content']);
		});

		it('is the first root item when there is no active item', () => {
			const {rerender} = renderVerticalNav({
				expandedKeys: new Set(['design']),
			});

			expect(getTabStops()).toEqual(['Home']);

			rerender();

			expect(getTabStops()).toEqual(['Home']);
		});

		it('skips root items that are not VerticalNav items', () => {
			const [home, ...items] = getItems();

			renderVerticalNav({
				items: [{...home!, disabled: true}, ...items],
			});

			expect(getTabStops()).toEqual(['Design']);
		});

		it('is the first root item when the active item does not exist', () => {
			renderVerticalNav({active: 'missing'});

			expect(getTabStops()).toEqual(['Home']);
		});

		it('is the first root item when the active item is not a VerticalNav item', () => {
			const [home, design, about] = getItems();

			renderVerticalNav({
				active: 'webContent',
				expandedKeys: new Set(['design']),
				items: [
					home!,
					{
						...design!,
						items: design!.items!.map((item) => ({
							...item,
							disabled: item.id === 'webContent',
						})),
					},
					about!,
				],
			});

			expect(getTabStops()).toEqual(['Home']);
		});

		it('matches numeric item ids', () => {
			renderVerticalNav({
				active: '22',
				expandedKeys: new Set(['2']),
				items: [
					{href: '#home', id: 1, label: 'Home'},
					{
						id: 2,
						items: [
							{
								href: '#style-books',
								id: 21,
								label: 'Style Books',
							},
							{
								href: '#web-content',
								id: 22,
								label: 'Web Content',
							},
						],
						label: 'Design',
					},
				],
			});

			expect(getTabStops()).toEqual(['Web Content']);
		});

		it('is the active item inside an item expanded with initialExpanded', () => {
			const [home, design, about] = getItems();

			renderVerticalNav({
				active: 'webContent',
				items: [home!, {...design!, initialExpanded: true}, about!],
			});

			expect(getTabStops()).toEqual(['Web Content']);
		});
	});
});
