/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen} from '@testing-library/react';
import React from 'react';
import {DndProvider} from 'react-dnd';
import {HTML5Backend} from 'react-dnd-html5-backend';

import MillerColumnsItem from '../../../src/main/resources/META-INF/resources/js/miller_columns/MillerColumnsItem';

const SITE_TEMPLATE_WARNING =
	'there-is-a-page-with-the-same-friendly-url-in-the-site-template';

const SITE_WARNING =
	'there-is-a-page-with-the-same-friendly-url-in-a-site-using-this-site-template';

function renderItem({isLayoutSetPrototype = false, item = {}} = {}) {
	return render(
		<DndProvider backend={HTML5Backend}>
			<ul role="menu">
				<MillerColumnsItem
					getItemActionsURL="http://localhost/actions"
					isLayoutSetPrototype={isLayoutSetPrototype}
					item={{
						columnIndex: 0,
						hasDuplicatedFriendlyURL: true,
						hasGuestViewPermission: true,
						id: '1',
						itemIndex: 0,
						key: '1',
						title: 'Page',
						viewUrl: 'http://localhost/page',
						...item,
					}}
					items={new Map()}
					namespace="_namespace_"
				/>
			</ul>
		</DndProvider>
	);
}

describe('MillerColumnsItem', () => {
	beforeEach(() => {
		Liferay.FeatureFlags['LPS-174417'] = true;
	});

	afterEach(() => {
		Liferay.FeatureFlags['LPS-174417'] = false;
	});

	it('has no accessibility violations', async () => {
		const {container} = renderItem();

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('warns about a friendly URL that conflicts with the site template', () => {
		renderItem();

		expect(
			screen.getByRole('link', {name: `Page. ${SITE_TEMPLATE_WARNING}`})
		).toBeInTheDocument();
	});

	it('warns about a friendly URL that conflicts with a site using the site template', () => {
		renderItem({isLayoutSetPrototype: true});

		expect(
			screen.getByRole('link', {name: `Page. ${SITE_WARNING}`})
		).toBeInTheDocument();
	});

	it('warns about a draft page with a conflicting friendly URL', () => {
		renderItem({
			item: {
				description: 'Description',
				states: [{id: 'draft', label: 'Draft'}],
			},
		});

		expect(
			screen.getByRole('link', {name: `Page. ${SITE_TEMPLATE_WARNING}`})
		).toBeInTheDocument();
		expect(screen.getByText('Draft')).toBeInTheDocument();
	});

	it('does not warn when the friendly URL does not conflict', () => {
		renderItem({item: {hasDuplicatedFriendlyURL: false}});

		expect(screen.getByRole('link', {name: 'Page'})).toBeInTheDocument();
	});

	it('does not warn when LPS-174417 is disabled', () => {
		Liferay.FeatureFlags['LPS-174417'] = false;

		renderItem();

		expect(screen.getByRole('link', {name: 'Page'})).toBeInTheDocument();
	});
});
