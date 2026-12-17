/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import getPageDefinition from '../../layout-content-page-editor-web/main/utils/getPageDefinition';
import getWidgetDefinition from '../../layout-content-page-editor-web/main/utils/getWidgetDefinition';

const test = mergeTests(
	dataApiHelpersTest,
	featureFlagsTest({'LPS-178052': {enabled: true}}),
	isolatedSiteTest,
	loginTest()
);

test(
	'The categorization filter shows the selected category',
	{tag: '@LPD-120963'},
	async ({apiHelpers, browser, site}) => {

		// Create a visible and a hidden category

		const vocabulary =
			await apiHelpers.headlessAdminTaxonomy.postSiteTaxonomyVocabulary({
				name: getRandomString(),
				siteId: site.id,
			});

		const [hiddenCategory, visibleCategory] = await Promise.all(
			[getRandomString(), getRandomString()].map((name) =>
				apiHelpers.headlessAdminTaxonomy.postTaxonomyVocabularyTaxonomyCategory(
					{name, vocabularyId: vocabulary.id}
				)
			)
		);

		await apiHelpers.headlessAdminTaxonomy.putTaxonomyCategoriesTaxonomyCategoryPermissions(
			visibleCategory.id,
			{actionIds: ['VIEW'], roleName: 'Guest'}
		);
		await apiHelpers.headlessAdminTaxonomy.putTaxonomyVocabulariesTaxonomyVocabularyPermissions(
			vocabulary.id,
			{actionIds: ['VIEW'], roleName: 'Guest'}
		);

		// Create a category in another site

		const otherSite = await apiHelpers.headlessAdminSite.postSite({
			membershipType: 'private',
			name: getRandomString(),
		});

		const otherSiteVocabulary =
			await apiHelpers.headlessAdminTaxonomy.postSiteTaxonomyVocabulary({
				name: getRandomString(),
				siteId: otherSite.id,
			});

		const otherSiteCategory =
			await apiHelpers.headlessAdminTaxonomy.postTaxonomyVocabularyTaxonomyCategory(
				{
					name: getRandomString(),
					vocabularyId: otherSiteVocabulary.id,
				}
			);

		await apiHelpers.headlessAdminTaxonomy.putTaxonomyCategoriesTaxonomyCategoryPermissions(
			otherSiteCategory.id,
			{actionIds: ['VIEW'], roleName: 'Guest'}
		);
		await apiHelpers.headlessAdminTaxonomy.putTaxonomyVocabulariesTaxonomyVocabularyPermissions(
			otherSiteVocabulary.id,
			{actionIds: ['VIEW'], roleName: 'Guest'}
		);

		// Create a page with an Asset Publisher and a categorized blog entry

		const blogPosting = await apiHelpers.headlessDelivery.postBlog(
			site.id,
			{taxonomyCategoryIds: [visibleCategory.id], viewableBy: 'Anyone'}
		);

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getWidgetDefinition({
					id: getRandomString(),
					widgetConfig: {selectionStyle: 'dynamic'},
					widgetName:
						'com_liferay_asset_publisher_web_portlet_AssetPublisherPortlet',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		const guestContext = await browser.newContext();

		const guestPage = await guestContext.newPage();

		const layoutURL = `/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`;

		const heading = guestPage.locator('.taglib-categorization-filter');
		const keywords = guestPage.locator('meta[name="keywords"]');

		await test.step('Check the visible category', async () => {
			await guestPage.goto(
				`${layoutURL}?p_r_p_categoryId=${visibleCategory.id}`
			);

			await expect(heading).toContainText(visibleCategory.name);
			await expect(heading).toContainText(vocabulary.name);
			await expect(keywords).toHaveAttribute(
				'content',
				new RegExp(visibleCategory.name, 'i')
			);
			await expect(
				guestPage.getByText(blogPosting.headline).first()
			).toBeVisible();
		});

		await test.step('Check the hidden category', async () => {
			await guestPage.goto(
				`${layoutURL}?p_r_p_categoryId=${hiddenCategory.id}`
			);

			await expect(
				guestPage.locator('.portlet-asset-publisher')
			).toBeVisible();
			await expect(heading).toHaveCount(0);

			const content = (await guestPage.content()).toLowerCase();

			expect(content).not.toContain(hiddenCategory.name.toLowerCase());
			expect(content).not.toContain(vocabulary.name.toLowerCase());
		});

		await test.step('Check the category of another site', async () => {
			await guestPage.goto(
				`${layoutURL}?p_r_p_categoryId=${otherSiteCategory.id}`
			);

			await expect(
				guestPage.locator('.portlet-asset-publisher')
			).toBeVisible();
			await expect(heading).toHaveCount(0);

			const content = (await guestPage.content()).toLowerCase();

			expect(content).not.toContain(otherSiteCategory.name.toLowerCase());
			expect(content).not.toContain(
				otherSiteVocabulary.name.toLowerCase()
			);
		});

		await guestContext.close();
	}
);
