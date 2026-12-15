/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';
import getPageDefinition from '../../layout-content-page-editor-web/main/utils/getPageDefinition';
import getWidgetDefinition from '../../layout-content-page-editor-web/main/utils/getWidgetDefinition';

const test = mergeTests(
	apiHelpersTest,
	featureFlagsTest({'LPS-178052': {enabled: true}}),
	isolatedSiteTest,
	loginTest()
);

test(
	'Abstract display style shows the article content as text',
	{tag: '@LPD-119575'},
	async ({apiHelpers, page, site}) => {
		const text = getRandomString();

		await apiHelpers.jsonWebServicesKnowledgeBase.addKBArticle({
			content: `&lt;b&gt;${text}&lt;/b&gt;`,
			groupId: site.id,
			sections: ['general'],
		});

		const layout = await apiHelpers.headlessDelivery.createSitePage({
			pageDefinition: getPageDefinition([
				getWidgetDefinition({
					id: getRandomString(),
					widgetConfig: {
						adminKBArticleSections: ['general'],
						kbArticleDisplayStyle: 'abstract',
						kbArticlesSections: ['general'],
					},
					widgetName:
						'com_liferay_knowledge_base_web_portlet_SectionPortlet',
				}),
			]),
			siteId: site.id,
			title: getRandomString(),
		});

		await page.goto(`/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`);

		const articleContent = page.locator('.kb-article-content');

		await expect(articleContent).toContainText(`<b>${text}</b>`);
		await expect(articleContent.locator('b')).toHaveCount(0);
	}
);
