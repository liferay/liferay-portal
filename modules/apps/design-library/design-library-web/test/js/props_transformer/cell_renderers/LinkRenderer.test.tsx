/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import LinkRenderer from '../../../../src/main/resources/META-INF/resources/js/props_transformer/cell_renderers/LinkRenderer';

const FRAGMENT_COLLECTION_CLASS_NAME =
	'com.liferay.fragment.model.FragmentCollection';
const STYLE_BOOK_ENTRY_CLASS_NAME =
	'com.liferay.style.book.model.StyleBookEntry';

const _renderLinkRenderer = ({
	actions,
	draft,
	itemData,
	markedAsDefault,
	onRowClick,
}: {
	actions: any;
	draft?: boolean;
	itemData: any;
	markedAsDefault?: boolean;
	onRowClick?: () => void;
}) =>
	render(
		<div onClick={onRowClick}>
			<LinkRenderer
				actions={actions as any}
				draft={draft}
				itemData={itemData as any}
				markedAsDefault={markedAsDefault}
				options={{actionId: 'edit'}}
				stickerClassName=""
				symbol="book"
				value={itemData?.name ?? ''}
			/>
		</div>
	);

describe('LinkRenderer', () => {
	it('renders a link when an action matches the actionId', () => {
		_renderLinkRenderer({
			actions: [
				{
					data: {id: 'edit'},
					href: '/fragment',
					label: 'edit',
				},
			],
			itemData: {
				entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
				name: 'Set 1',
			},
		});

		expect(screen.getByRole('link', {name: 'Set 1'})).toHaveAttribute(
			'href',
			'/fragment'
		);
	});

	it('does not select the row when the link is clicked', async () => {
		const onRowClick = jest.fn();

		_renderLinkRenderer({
			actions: [
				{
					data: {id: 'edit'},
					href: '/fragment',
					label: 'edit',
				},
			],
			itemData: {
				entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
				name: 'Set 1',
			},
			onRowClick,
		});

		await userEvent.click(screen.getByRole('link', {name: 'Set 1'}));

		expect(onRowClick).not.toHaveBeenCalled();
	});

	it('renders plain text when the action visibilityFilter does not match the entryClassName', () => {
		_renderLinkRenderer({
			actions: [
				{
					data: {
						id: 'edit',
						visibilityFilters: {
							entryClassName: STYLE_BOOK_ENTRY_CLASS_NAME,
						},
					},
					href: '/style-book',
					label: 'edit',
				},
			],
			itemData: {
				entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
				name: 'Set 1',
			},
		});

		expect(screen.queryByRole('link')).not.toBeInTheDocument();
		expect(screen.getByText('Set 1')).toBeInTheDocument();
	});

	it('renders plain text when no action matches the actionId', () => {
		_renderLinkRenderer({
			actions: [
				{
					data: {id: 'delete'},
					href: '/other',
					label: 'delete',
				},
			],
			itemData: {
				entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
				name: 'Set 1',
			},
		});

		expect(screen.queryByRole('link')).not.toBeInTheDocument();
		expect(screen.getByText('Set 1')).toBeInTheDocument();
	});

	it.each([
		[true, 'default', 1],
		[false, '', 0],
	])(
		'describes the link as default only when markedAsDefault is %s',
		(markedAsDefault, description, defaultIconCount) => {
			_renderLinkRenderer({
				actions: [
					{
						data: {id: 'edit'},
						href: '/display-page-template',
						label: 'edit',
					},
				],
				itemData: {
					entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
					name: 'Set 1',
				},
				markedAsDefault,
			});

			const link = screen.getByRole('link', {name: 'Set 1'});

			expect(link).toHaveAccessibleDescription(description);
			expect(within(link).queryAllByText('default')).toHaveLength(
				defaultIconCount
			);
		}
	);

	it('shows the default icon next to the plain text when no action matches the actionId', () => {
		_renderLinkRenderer({
			actions: [],
			itemData: {
				entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
				name: 'Set 1',
			},
			markedAsDefault: true,
		});

		expect(screen.queryByRole('link')).not.toBeInTheDocument();
		expect(screen.getByText('default')).toBeInTheDocument();
	});

	it('decorates the link href with backURL and redirect when the action target is a portlet link', () => {
		_renderLinkRenderer({
			actions: [
				{
					data: {id: 'edit'},
					href: '/o/fragment?p_p_id=fragment_portlet',
					label: 'edit',
					target: 'link',
				},
			],
			itemData: {
				entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
				name: 'Set 1',
			},
		});

		const href = screen
			.getByRole('link', {name: 'Set 1'})
			.getAttribute('href');

		expect(href).toContain('_fragment_portlet_backURL=');
		expect(href).toContain('_fragment_portlet_redirect=');
	});

	it.each([
		[true, 'draft', 1],
		[false, '', 0],
	])(
		'shows the Draft label next to the link only when draft is %s',
		(draft, description, draftLabelCount) => {
			_renderLinkRenderer({
				actions: [
					{
						data: {id: 'edit'},
						href: '/fragment',
						label: 'edit',
					},
				],
				draft,
				itemData: {
					entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
					name: 'Set 1',
				},
			});

			const link = screen.getByRole('link', {name: 'Set 1'});

			expect(link).toHaveAccessibleDescription(description);
			expect(within(link).queryByText('draft')).not.toBeInTheDocument();
			expect(screen.queryAllByText('draft')).toHaveLength(
				draftLabelCount
			);
		}
	);

	it('describes the link as draft and default when draft and markedAsDefault are true', () => {
		_renderLinkRenderer({
			actions: [
				{
					data: {id: 'edit'},
					href: '/fragment',
					label: 'edit',
				},
			],
			draft: true,
			itemData: {
				entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
				name: 'Set 1',
			},
			markedAsDefault: true,
		});

		expect(
			screen.getByRole('link', {name: 'Set 1'})
		).toHaveAccessibleDescription('draft default');
	});

	it('shows the Draft label next to the plain text when no action matches the actionId', () => {
		_renderLinkRenderer({
			actions: [],
			draft: true,
			itemData: {
				entryClassName: FRAGMENT_COLLECTION_CLASS_NAME,
				name: 'Set 1',
			},
		});

		expect(screen.queryByRole('link')).not.toBeInTheDocument();
		expect(screen.getByText('Set 1')).toBeInTheDocument();
		expect(screen.getByText('draft')).toBeInTheDocument();
		expect(screen.queryByText('default')).not.toBeInTheDocument();
	});
});
