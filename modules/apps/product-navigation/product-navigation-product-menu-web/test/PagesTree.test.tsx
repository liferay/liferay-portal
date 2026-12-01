/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen} from '@testing-library/react';
import React from 'react';

import '@testing-library/jest-dom';

import PagesTree from '../src/main/resources/META-INF/resources/js/PagesTree';

const SITE_TEMPLATE_WARNING =
	'there-is-a-page-with-the-same-friendly-url-in-the-site-template';

const SITE_WARNING =
	'there-is-a-page-with-the-same-friendly-url-in-a-site-using-this-site-template';

function renderPagesTree({
	isLayoutSetPrototype = false,
	item = {},
}: {
	isLayoutSetPrototype?: boolean;
	item?: object;
} = {}) {
	return render(
		<PagesTree
			config={{
				isLayoutSetPrototype,
				loadMoreItemsURL: 'http://localhost/load-more',
				maxPageSize: 20,
				moveItemURL: 'http://localhost/move',
				namespace: '_namespace_',
				stagingEnabled: false,
			}}
			isPrivateLayoutsTree={false}
			items={[
				{
					hasDuplicatedFriendlyURL: true,
					hasGuestViewPermission: true,
					id: '1',
					name: 'Page',
					regularURL: 'http://localhost/page',
					...item,
				},
			]}
			selectedLayoutId={0}
			selectedLayoutPath={[]}
		/>
	);
}

describe('PagesTree', () => {
	beforeEach(() => {
		Liferay.FeatureFlags['LPS-174417'] = true;
	});

	afterEach(() => {
		Liferay.FeatureFlags['LPS-174417'] = false;
	});

	it('has no accessibility violations', async () => {
		const {container} = renderPagesTree();

		await checkAccessibility({bestPractices: true, context: container});
	});

	it('warns about a friendly URL that conflicts with the site template', () => {
		renderPagesTree();

		expect(
			screen.getByRole('link', {name: `Page. ${SITE_TEMPLATE_WARNING}`})
		).toBeInTheDocument();
	});

	it('warns about a friendly URL that conflicts with a site using the site template', () => {
		renderPagesTree({isLayoutSetPrototype: true});

		expect(
			screen.getByRole('link', {name: `Page. ${SITE_WARNING}`})
		).toBeInTheDocument();
	});

	it('does not warn when the friendly URL does not conflict', () => {
		renderPagesTree({item: {hasDuplicatedFriendlyURL: false}});

		expect(screen.getByRole('link', {name: 'Page'})).toBeInTheDocument();
	});

	it('does not warn when LPS-174417 is disabled', () => {
		Liferay.FeatureFlags['LPS-174417'] = false;

		renderPagesTree();

		expect(screen.getByRole('link', {name: 'Page'})).toBeInTheDocument();
	});
});
