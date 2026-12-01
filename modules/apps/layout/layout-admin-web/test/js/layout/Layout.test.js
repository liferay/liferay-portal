/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import React from 'react';

import Layout from '../../../src/main/resources/META-INF/resources/js/layout/Layout';

function renderLayout({isLayoutSetPrototype} = {}) {
	return render(
		<Layout
			context={{namespace: '_namespace_'}}
			props={{
				breadcrumbEntries: [{title: 'Pages'}],
				getItemActionsURL: 'http://localhost/actions',
				isLayoutSetPrototype,
				languageId: 'en_US',
				layoutColumns: [
					[
						{
							hasDuplicatedFriendlyURL: true,
							hasGuestViewPermission: true,
							id: '1',
							key: '1',
							title: 'Page',
							viewUrl: 'http://localhost/page',
						},
					],
				],
				searchContainerId: 'pages',
			}}
		/>
	);
}

describe('Layout', () => {
	const globalLanguageDirection = Liferay.Language.direction;

	beforeAll(() => {
		global.AUI = function () {
			return {use: () => {}};
		};

		Liferay.Language.direction = {en_US: 'ltr'};
	});

	afterAll(() => {
		delete global.AUI;

		Liferay.Language.direction = globalLanguageDirection;
	});

	beforeEach(() => {
		Liferay.FeatureFlags['LPS-174417'] = true;
	});

	afterEach(() => {
		Liferay.FeatureFlags['LPS-174417'] = false;
	});

	it('warns about a friendly URL that conflicts with the site template', () => {
		renderLayout();

		expect(
			screen.getByRole('link', {
				name: 'Page. there-is-a-page-with-the-same-friendly-url-in-the-site-template',
			})
		).toBeInTheDocument();
	});

	it('warns about a friendly URL that conflicts with a site using the site template', () => {
		renderLayout({isLayoutSetPrototype: true});

		expect(
			screen.getByRole('link', {
				name: 'Page. there-is-a-page-with-the-same-friendly-url-in-a-site-using-this-site-template',
			})
		).toBeInTheDocument();
	});
});
