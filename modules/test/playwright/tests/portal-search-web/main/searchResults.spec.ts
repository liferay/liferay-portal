/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, expect, mergeTests} from '@playwright/test';
import {createReadStream} from 'fs';
import path from 'path';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {instanceSettingsPagesTest} from '../../../fixtures/instanceSettingsPagesTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {pageEditorPagesTest} from '../../../fixtures/pageEditorPagesTest';
import {searchPageTest} from '../../../fixtures/searchPageTest';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import {hoverAndExpectToBeVisible} from '../../../utils/hoverAndExpectToBeVisible';
import {reloadUntilVisible} from '../../../utils/reloadUntilVisible';
import getBasicWebContentStructureId from '../../../utils/structured-content/getBasicWebContentStructureId';

export const test = mergeTests(
	isolatedSiteTest,
	loginTest(),
	dataApiHelpersTest,
	pageEditorPagesTest,
	searchPageTest
);

test.describe('Result Detail Navigation', () => {
	test('Navigates to the asset edit page from the search result details @LPS-112599', async ({
		apiHelpers,
		page,
		searchPage,
		site,
	}) => {
		const content = getRandomString();
		const title = getRandomString();

		let siteLayout: Layout;

		await test.step('Create a basic web content article', async () => {
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				content,
				ddmStructureId: await getBasicWebContentStructureId(apiHelpers),
				groupId: site.id,
				titleMap: {en_US: title},
			});
		});

		await test.step('Build a search page on the site', async () => {
			siteLayout = await apiHelpers.jsonWebServicesLayout.addLayout({
				groupId: site.id,
				options: {type: 'portlet'},
				title: getRandomString(),
			});

			await page.goto(
				`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`
			);

			await searchPage.addPortlet('Search Bar', 'Search');

			await searchPage.addPortlet('Search Results', 'Search');
		});

		const resultLink = searchPage.searchResults.getByRole('link', {
			name: title,
		});

		await test.step('Search for the article', async () => {
			await expect(async () => {
				await page.goto(
					`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`
				);

				await searchPage.searchKeywordInMainContent(title);

				await expect(resultLink).toBeVisible({timeout: 2000});
			}).toPass({timeout: 30000});
		});

		await test.step('Open the result details in context', async () => {
			await resultLink.click();

			await expect(
				searchPage.searchResults.locator('.asset-title')
			).toHaveText(title);
		});

		await test.step('Click Edit and assert the article edit page loads with its content', async () => {
			await hoverAndExpectToBeVisible({
				autoClick: true,
				target: searchPage.searchResults.getByRole('link', {
					name: /edit/i,
				}),
				trigger: searchPage.searchResults
					.getByText(title, {exact: true})
					.first(),
			});

			await expect(page).toHaveURL(/mvcRenderCommandName.*edit_article/);

			await expect(
				page
					.getByRole('textbox', {name: 'Rich Text Editor. Editing'})
					.filter({hasText: content})
			).toBeVisible();
		});
	});
});

test.describe('Results Display', () => {
	test('Search results image thumbnail for PDFs render correctly @LPD-71503', async ({
		apiHelpers,
		page,
		searchPage,
		site,
	}) => {
		let siteLayout: Layout;

		await test.step('Upload a PDF to documents and media', async () => {
			await apiHelpers.headlessDelivery.postDocument(
				site.id,
				createReadStream(
					path.join(__dirname, '/dependencies/test.pdf')
				),
				{
					description: '',
					fileName: 'test.pdf',
					title: 'Sample Document',
				}
			);
		});

		await test.step('Create a portlet page associated to site', async () => {
			siteLayout = await apiHelpers.jsonWebServicesLayout.addLayout({
				groupId: site.id,
				options: {type: 'portlet'},
				title: getRandomString(),
			});
		});

		await test.step('Navigate to the site page', async () => {
			await page.goto(
				`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`
			);
		});

		await test.step('Add search bar and results portlet to new page', async () => {
			await searchPage.addPortlet('Search Bar', 'Search');

			await searchPage.addPortlet('Search Results', 'Search');
		});

		await test.step('Search for "test" and view PDF in results', async () => {
			await searchPage.searchKeywordInMainContent('test');

			await expect(
				searchPage.searchResults.getByText('Sample Document')
			).toBeVisible();
		});

		await test.step('Verify correct alt text for thumbnail image', async () => {

			// Reload and wait for PDF image generation

			await reloadUntilVisible({
				beforeReload: () => page.waitForTimeout(1000),
				myLocator: searchPage.searchResults.locator('img.sticker-img'),
				page,
			});

			await expect(
				searchPage.searchResults.getByAltText(
					'Sample Document Thumbnail'
				)
			).toBeVisible();
		});
	});
});

const approximateCountsTest = mergeTests(
	test,
	featureFlagsTest({'LPD-98858': {enabled: true}}),
	instanceSettingsPagesTest
);

approximateCountsTest.describe('Multiple Widgets on a Page', () => {
	approximateCountsTest(
		'Change the pagination delta of a search results widget on a page with two search results widgets @LPD-36512',
		async ({apiHelpers, page, searchPage, site}) => {
			let siteLayout: Layout;

			await test.step('Create web content for search results', async () => {
				const basicWebContentStructureId =
					await getBasicWebContentStructureId(apiHelpers);

				for (let count = 0; count < 21; count++) {
					await apiHelpers.jsonWebServicesJournal.addWebContent({
						ddmStructureId: basicWebContentStructureId,
						groupId: site.id,
						titleMap: {en_US: `Test Web Content ${count}`},
					});
				}
			});

			await test.step('Create a portlet page associated to site', async () => {
				siteLayout = await apiHelpers.jsonWebServicesLayout.addLayout({
					groupId: site.id,
					options: {type: 'portlet'},
					title: getRandomString(),
				});
			});

			await test.step('Navigate to the site page', async () => {
				await page.goto(
					`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`
				);
			});

			await test.step('Add Search Results and Search Options portlets', async () => {
				await searchPage.addPortlet('Search Results', 'Search');

				await searchPage.addPortlet('Search Options', 'Search');

				await searchPage.addPortlet('Search Results', 'Search');

				await searchPage.addPortlet('Search Options', 'Search');
			});

			await test.step('Configure Search Results portlets', async () => {
				await searchPage.openSearchPortletConfiguration(
					'Search Results'
				);

				await searchPage.fillPortletConfigurationsInput([
					{
						label: 'Pagination Delta Parameter',
						value: 'delta1',
					},
					{
						label: 'Pagination Start Parameter',
						value: 'start1',
					},
					{
						label: 'Federated Search Key',
						value: 'federatedSearchKey1',
					},
				]);

				await searchPage.savePortletConfiguration();

				await searchPage.openSearchPortletConfiguration(
					'Search Results',
					1
				);

				await searchPage.fillPortletConfigurationsInput([
					{
						label: 'Federated Search Key',
						value: 'federatedSearchKey2',
					},
				]);

				await searchPage.savePortletConfiguration();
			});

			await test.step('Configure Search Options Configuration portlets', async () => {
				await searchPage.openSearchPortletConfiguration(
					'Search Options'
				);

				await searchPage.selectPortletConfigurationsCheckbox([
					{
						label: 'Allow Empty Searches',
						value: true,
					},
				]);
				await searchPage.fillPortletConfigurationsInput([
					{
						label: 'Federated Search Key',
						value: 'federatedSearchKey1',
					},
				]);

				await searchPage.savePortletConfiguration();

				await searchPage.openSearchPortletConfiguration(
					'Search Options',
					1
				);

				await searchPage.selectPortletConfigurationsCheckbox([
					{
						label: 'Allow Empty Searches',
						value: true,
					},
				]);
				await searchPage.fillPortletConfigurationsInput([
					{
						label: 'Federated Search Key',
						value: 'federatedSearchKey2',
					},
				]);

				await searchPage.savePortletConfiguration();
			});

			await test.step('Check if the pagination delta of a Search Results widget persists when changing that of another widget', async () => {
				await page.reload();

				await searchPage.selectPaginationItemsPerPage(40);

				await expect(
					searchPage.searchResultsPaginationItemsPerPageToggle.nth(1)
				).toHaveText('20 Entries');

				await searchPage.selectPaginationItemsPerPage(60, 1);

				await expect(
					searchPage.searchResultsPaginationItemsPerPageToggle.nth(0)
				).toHaveText('40 Entries');
			});

			await test.step('Remove the federatedSearchKey of one Search Results and Search Options widget', async () => {
				await searchPage.openSearchPortletConfiguration(
					'Search Results'
				);

				await searchPage.fillPortletConfigurationsInput([
					{
						label: 'Federated Search Key',
						value: '',
					},
				]);

				await searchPage.savePortletConfiguration();

				await searchPage.openSearchPortletConfiguration(
					'Search Options'
				);

				await searchPage.fillPortletConfigurationsInput([
					{
						label: 'Federated Search Key',
						value: '',
					},
				]);

				await searchPage.savePortletConfiguration();
			});

			await test.step('Navigate to the site page', async () => {
				await page.goto(
					`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`
				);
			});

			await test.step('Check if the pagination delta of a search results widget persists when changing that of another widget', async () => {
				await searchPage.selectPaginationItemsPerPage(60);

				await expect(
					searchPage.searchResultsPaginationItemsPerPageToggle.nth(1)
				).toHaveText('20 Entries');

				await searchPage.selectPaginationItemsPerPage(40, 1);

				await expect(
					searchPage.searchResultsPaginationItemsPerPageToggle.nth(0)
				).toHaveText('60 Entries');
			});
		}
	);
});

approximateCountsTest.describe('Limit Result Count Accuracy', () => {
	async function addSearchResultsPage(apiHelpers, page, searchPage, site) {
		const siteLayout = await apiHelpers.jsonWebServicesLayout.addLayout({
			groupId: site.id,
			options: {type: 'portlet'},
			title: getRandomString(),
		});

		const layoutURL = `/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`;

		await page.goto(layoutURL);

		await searchPage.addPortlet('Search Results', 'Search');

		return layoutURL;
	}

	approximateCountsTest(
		'Configures the limit result count accuracy of a widget',
		{tag: '@LPD-100860'},
		async ({apiHelpers, page, searchPage, site}) => {
			await test.step('Build a search page on the site', async () => {
				await addSearchResultsPage(apiHelpers, page, searchPage, site);
			});

			const limitCheckbox = searchPage.modalIFrame.getByLabel(
				'Limit Result Count Accuracy'
			);

			await test.step('Verify the limit is disabled by default and has no threshold field', async () => {
				await searchPage.openSearchPortletConfiguration(
					'Search Results'
				);

				await expect(limitCheckbox).not.toBeChecked();
				await expect(
					searchPage.modalIFrame.getByRole('spinbutton', {
						name: 'Result Count Accuracy Threshold',
					})
				).not.toBeAttached();
			});

			await test.step('Enable the limit and save', async () => {
				await searchPage.selectPortletConfigurationsCheckbox([
					{
						label: 'Limit Result Count Accuracy',
						value: true,
					},
				]);

				await searchPage.savePortletConfiguration();
			});

			await test.step('Verify the limit stays enabled', async () => {
				await searchPage.openSearchPortletConfiguration(
					'Search Results'
				);

				await expect(limitCheckbox).toBeChecked();
			});

			await test.step('Disable the limit and save', async () => {
				await searchPage.selectPortletConfigurationsCheckbox([
					{
						label: 'Limit Result Count Accuracy',
						value: false,
					},
				]);

				await searchPage.savePortletConfiguration();
			});

			await test.step('Verify the limit stays disabled', async () => {
				await searchPage.openSearchPortletConfiguration(
					'Search Results'
				);

				await expect(limitCheckbox).not.toBeChecked();
			});
		}
	);

	approximateCountsTest(
		'Hides facet frequencies and lists terms alphabetically',
		{tag: ['@LPD-117461', '@LPD-117462']},
		async ({apiHelpers, page, searchPage, site}) => {
			const suffix = getRandomString().toLowerCase();

			const alphaTag = `alpha-${suffix}`;
			const keyword = `blog-${suffix}`;
			const zetaTag = `zeta-${suffix}`;

			await test.step('Tag one blog with alpha and two blogs with zeta', async () => {
				await apiHelpers.headlessDelivery.postBlog(site.id, {
					headline: `${keyword} 1`,
					keywords: [alphaTag],
				});

				for (let count = 2; count <= 3; count++) {
					await apiHelpers.headlessDelivery.postBlog(site.id, {
						headline: `${keyword} ${count}`,
						keywords: [zetaTag],
					});
				}
			});

			let layoutURL: string;

			await test.step('Build a search page with tag and modified facets', async () => {
				layoutURL = await addSearchResultsPage(
					apiHelpers,
					page,
					searchPage,
					site
				);

				await searchPage.addPortlet('Search Bar', 'Search');
				await searchPage.addPortlet('Tag Facet', 'Search');
				await searchPage.addPortlet('Modified Facet', 'Search');
			});

			await test.step('Enable the limit in the search results widget', async () => {
				await searchPage.openSearchPortletConfiguration(
					'Search Results'
				);

				await searchPage.selectPortletConfigurationsCheckbox([
					{
						label: 'Limit Result Count Accuracy',
						value: true,
					},
				]);

				await searchPage.savePortletConfiguration();
			});

			const modifiedFacet = page.locator('.portlet-modified-facet');
			const searchURL = `${layoutURL}?modifiedFrom=2000-01-01&modifiedTo=2099-12-31&q=${keyword}`;
			const tagFacet = page.locator('.portlet-tag-facet');

			await test.step('Search with the custom range of the modified facet selected', async () => {
				await page.goto(searchURL);

				await reloadUntilVisible({
					beforeReload: () => page.waitForTimeout(1000),
					myLocator: tagFacet.getByText(zetaTag, {exact: true}),
					page,
				});
			});

			await test.step('Verify the facets show no frequencies and list terms alphabetically', async () => {
				await expect(tagFacet.locator('.term-name')).toHaveText([
					alphaTag,
					zetaTag,
				]);
				await expect(tagFacet.locator('.term-count')).toHaveCount(0);

				await expect(
					modifiedFacet.locator('.facet-term-selected', {
						hasText: 'Custom Range',
					})
				).toBeVisible();
				await expect(modifiedFacet.locator('.term-count')).toHaveCount(
					0
				);
			});

			await test.step('Verify the display frequencies help message', async () => {
				await searchPage.openSearchPortletConfiguration('Tag Facet');

				await expect(
					searchPage.modalIFrame
						.locator('label', {hasText: 'Display Frequencies'})
						.locator('.taglib-icon-help')
				).toHaveAttribute(
					'title',
					'Frequencies are not displayed when the Search Results widget limits result count accuracy.'
				);

				await searchPage.modalIFrame
					.getByRole('button', {name: 'Cancel'})
					.click();
			});

			await test.step('Disable the limit in the search results widget', async () => {
				await searchPage.openSearchPortletConfiguration(
					'Search Results'
				);

				await searchPage.selectPortletConfigurationsCheckbox([
					{
						label: 'Limit Result Count Accuracy',
						value: false,
					},
				]);

				await searchPage.savePortletConfiguration();
			});

			await test.step('Verify the facets show frequencies in their configured order', async () => {
				await page.goto(searchURL);

				await expect(tagFacet.locator('.term-name')).toHaveText([
					zetaTag,
					alphaTag,
				]);
				await expect(tagFacet.locator('.term-count')).toHaveText([
					'(2)',
					'(1)',
				]);

				await expect(
					modifiedFacet.locator('.term-count').last()
				).toHaveText('(3)');
			});
		}
	);

	approximateCountsTest(
		'Inherits the limit result count accuracy from the instance settings',
		{tag: '@LPD-100860'},
		async ({apiHelpers, instanceSettingsPage, page, searchPage, site}) => {
			try {
				await test.step('Enable the limit in the instance settings', async () => {
					await instanceSettingsPage.goToInstanceSetting(
						'Search',
						'Search Results'
					);

					await instanceSettingsPage.checkOption(
						'Limit Result Count Accuracy',
						true
					);

					await instanceSettingsPage.saveAndWaitForAlert();
				});

				await test.step('Build a search page on the site', async () => {
					await addSearchResultsPage(
						apiHelpers,
						page,
						searchPage,
						site
					);
				});

				await test.step('Verify a new widget inherits the enabled limit', async () => {
					await searchPage.openSearchPortletConfiguration(
						'Search Results'
					);

					await expect(
						searchPage.modalIFrame.getByLabel(
							'Limit Result Count Accuracy'
						)
					).toBeChecked();
				});
			}
			finally {
				await test.step('Reset the instance settings', async () => {
					await instanceSettingsPage.goToInstanceSetting(
						'Search',
						'Search Results'
					);

					await instanceSettingsPage.resetInstanceSetting();
				});
			}
		}
	);
});

const approximateCountsDisabledTest = mergeTests(
	test,
	featureFlagsTest({'LPD-98858': {enabled: false}}),
	instanceSettingsPagesTest
);

approximateCountsDisabledTest.describe(
	'Limit Result Count Accuracy Without the Feature Flag',
	() => {
		approximateCountsDisabledTest(
			'Shows the limit result count accuracy disabled when the feature flag is off',
			{tag: '@LPD-100860'},
			async ({
				apiHelpers,
				instanceSettingsPage,
				page,
				searchPage,
				site,
			}) => {
				await test.step('Verify the instance settings show the option disabled and unchecked', async () => {
					await instanceSettingsPage.goToInstanceSetting(
						'Search',
						'Search Results'
					);

					const limitCheckbox = page.getByLabel(
						'Limit Result Count Accuracy'
					);

					await expect(limitCheckbox).toBeDisabled();
					await expect(limitCheckbox).not.toBeChecked();
					await expect(
						page.getByText(
							/Enable the Limit Count Accuracy in the Search Results Widget feature flag in Instance Settings/
						)
					).toBeVisible();
				});

				const siteLayout =
					await apiHelpers.jsonWebServicesLayout.addLayout({
						groupId: site.id,
						options: {type: 'portlet'},
						title: getRandomString(),
					});

				const layoutURL = `/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`;

				await test.step('Verify the widget configuration shows the option disabled and unchecked', async () => {
					await page.goto(layoutURL);

					await searchPage.addPortlet('Search Results', 'Search');

					await searchPage.openSearchPortletConfiguration(
						'Search Results'
					);

					const limitCheckbox = searchPage.modalIFrame.getByLabel(
						'Limit Result Count Accuracy'
					);

					await expect(limitCheckbox).toBeDisabled();
					await expect(limitCheckbox).not.toBeChecked();
					await expect(
						searchPage.modalIFrame.getByTitle(
							/Limit Count Accuracy in the Search Results Widget feature flag/
						)
					).toBeVisible();
				});

				await test.step('Save the widget configuration', async () => {
					await searchPage.savePortletConfiguration();
				});

				try {
					await test.step('Enable the feature flag and the limit in the instance settings', async () => {
						await apiHelpers.featureFlag.updateFeatureFlag(
							'LPD-98858',
							true
						);

						await instanceSettingsPage.goToInstanceSetting(
							'Search',
							'Search Results'
						);

						await instanceSettingsPage.checkOption(
							'Limit Result Count Accuracy',
							true
						);

						await instanceSettingsPage.saveAndWaitForAlert();
					});

					await test.step('Verify the widget still inherits the limit', async () => {
						await page.goto(layoutURL);

						await searchPage.openSearchPortletConfiguration(
							'Search Results'
						);

						await expect(
							searchPage.modalIFrame.getByLabel(
								'Limit Result Count Accuracy'
							)
						).toBeChecked();
					});
				}
				finally {
					await test.step('Reset the instance settings', async () => {
						await instanceSettingsPage.goToInstanceSetting(
							'Search',
							'Search Results'
						);

						await instanceSettingsPage.resetInstanceSetting();
					});
				}
			}
		);
	}
);

approximateCountsTest.describe('Search Paginator', () => {
	approximateCountsTest(
		'Retains items per page after new keyword search @LPD-19994',
		async ({apiHelpers, page, searchPage, site}) => {
			let siteLayout: Layout;

			await test.step('Create web content for search results', async () => {
				const basicWebContentStructureId =
					await getBasicWebContentStructureId(apiHelpers);

				for (let count = 0; count < 21; count++) {
					await apiHelpers.jsonWebServicesJournal.addWebContent({
						ddmStructureId: basicWebContentStructureId,
						groupId: site.id,
						titleMap: {en_US: `Test Web Content ${count}`},
					});
				}
			});

			await test.step('Create a portlet page associated to site', async () => {
				siteLayout = await apiHelpers.jsonWebServicesLayout.addLayout({
					groupId: site.id,
					options: {type: 'portlet'},
					title: getRandomString(),
				});
			});

			await test.step('Navigate to the site page', async () => {
				await page.goto(
					`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`
				);
			});

			await test.step('Add search bar and results portlet to new page', async () => {
				await searchPage.addPortlet('Search Bar', 'Search');

				await searchPage.addPortlet('Search Results', 'Search');
			});

			await test.step('Perform new search', async () => {
				await searchPage.searchKeywordInMainContent('test');

				await expect(searchPage.searchResultsTotalLabel).toHaveText(
					/\d+ Results for test/
				);
			});

			await test.step('Change pagination items per page and page number', async () => {
				await searchPage.selectPaginationItemsPerPage(20);

				await searchPage.selectPaginationPageNumber(2);
			});

			await test.step('Perform new search with different keyword', async () => {
				await searchPage.searchKeywordInMainContent('web');

				await expect(searchPage.searchResultsTotalLabel).toHaveText(
					/\d+ Results for web/
				);
			});

			await test.step('Verify that page number is reset but items per page is not', async () => {
				await expect(
					searchPage.searchResultsPaginationItemsPerPageToggle
				).toHaveText(/20 Entries/);

				await expect(
					searchPage.searchResultsPaginationBar.getByText('1').first()
				).toHaveAttribute('aria-current', 'page');

				await expect(
					searchPage.searchResultsPaginationDescription
				).toHaveText(/Showing 1 to 20 of \d+ entries./);
			});
		}
	);

	approximateCountsTest(
		'Pagination is not available when currentURL is faulty @LPD-83772',
		async ({apiHelpers, page, searchPage, site}) => {
			let siteLayout: Layout;

			await test.step('Create web content for search results', async () => {
				const basicWebContentStructureId =
					await getBasicWebContentStructureId(apiHelpers);

				for (let count = 0; count < 21; count++) {
					await apiHelpers.jsonWebServicesJournal.addWebContent({
						ddmStructureId: basicWebContentStructureId,
						groupId: site.id,
						titleMap: {en_US: `Test Web Content ${count}`},
					});
				}
			});

			await test.step('Create a portlet page associated to site', async () => {
				siteLayout = await apiHelpers.jsonWebServicesLayout.addLayout({
					groupId: site.id,
					options: {type: 'portlet'},
					title: getRandomString(),
				});
			});

			await test.step('Navigate to the site page', async () => {
				await page.goto(
					`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`
				);
			});

			await test.step('Add search bar and results portlet to new page', async () => {
				await searchPage.addPortlet('Search Bar', 'Search');

				await searchPage.addPortlet('Search Results', 'Search');
			});

			await test.step('Perform new search and verify pagination', async () => {
				await searchPage.searchKeywordInMainContent('test');

				await expect(searchPage.searchResultsTotalLabel).toHaveText(
					/\d+ Results for test/
				);

				await expect(
					searchPage.searchResultsPaginationBar
				).toBeVisible();
			});

			await test.step('Navigate to search page with q, currentURL, and delta parameter', async () => {
				await page.goto(
					`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}?q=test&currentURL=https://www.google.com&delta=5`
				);
			});

			await test.step('Verify search results are available but pagination link has null href', async () => {
				await expect(
					searchPage.searchResultsItems.first()
				).toBeVisible();

				await clickAndExpectToBeVisible({
					target: page.getByRole('option').first(),
					timeout: 2000,
					trigger:
						searchPage.searchResultsPaginationItemsPerPageToggle,
				});

				await expect(page.getByRole('option').first()).toHaveAttribute(
					'href',
					/null/
				);
			});
		}
	);
});

approximateCountsTest.describe('URL Parameters Are Sorted', () => {
	approximateCountsTest(
		'Facet selection, modified range, pagination, and sort links on the page have alphabetically sorted URL parameters @LPD-86163',
		async ({apiHelpers, page, searchPage, site}) => {
			let siteLayout: Layout;

			await test.step('Create web content for search results', async () => {
				const basicWebContentStructureId =
					await getBasicWebContentStructureId(apiHelpers);

				for (let count = 0; count < 21; count++) {
					await apiHelpers.jsonWebServicesJournal.addWebContent({
						ddmStructureId: basicWebContentStructureId,
						groupId: site.id,
						titleMap: {en_US: `Test Web Content ${count}`},
					});
				}
			});

			await test.step('Create a portlet page associated to site', async () => {
				siteLayout = await apiHelpers.jsonWebServicesLayout.addLayout({
					groupId: site.id,
					options: {type: 'portlet'},
					title: getRandomString(),
				});
			});

			await test.step('Navigate to the site page', async () => {
				await page.goto(
					`/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`
				);
			});

			await test.step('Add search portlets to new page', async () => {
				await searchPage.addPortlet('Modified Facet', 'Search');
				await searchPage.addPortlet('Search Bar', 'Search');
				await searchPage.addPortlet('Search Results', 'Search');
				await searchPage.addPortlet('Sort', 'Search');
				await searchPage.addPortlet('Type Facet', 'Search');
			});

			await test.step('Perform a search', async () => {
				await searchPage.searchKeywordInMainContent('test');

				await expect(searchPage.searchResultsTotalLabel).toHaveText(
					/\d+ Results for test/
				);
			});

			await test.step('Verify URL parameters are sorted after clicking facet checkbox', async () => {
				const typeFacetCheckbox =
					await searchPage.getSearchFacetCheckbox(
						/Web Content\s/,
						'Type'
					);

				await searchPage.selectSearchFacetCheckbox(typeFacetCheckbox);

				const facetKeys = Array.from(
					new URL(page.url()).searchParams.keys()
				);

				expect(facetKeys).toEqual([...facetKeys].sort());
			});

			await test.step('Verify URL parameters are sorted after clicking modified facet link', async () => {
				const pastYearFacetLink = await searchPage.getSearchFacetLink(
					'Past Year',
					'Last Modified'
				);

				await searchPage.selectSearchFacetLink(pastYearFacetLink);

				const modifiedKeys = Array.from(
					new URL(page.url()).searchParams.keys()
				);

				expect(modifiedKeys).toEqual([...modifiedKeys].sort());
			});

			await test.step('Verify URL parameters are sorted after changing items per page', async () => {
				await searchPage.selectPaginationItemsPerPage(40);

				const deltaKeys = Array.from(
					new URL(page.url()).searchParams.keys()
				);

				expect(deltaKeys).toEqual([...deltaKeys].sort());

				await searchPage.selectPaginationItemsPerPage(20);
			});

			await test.step('Verify URL parameters are sorted after clicking pagination page number', async () => {
				await searchPage.selectPaginationPageNumber(2);

				const paginationKeys = Array.from(
					new URL(page.url()).searchParams.keys()
				);

				expect(paginationKeys).toEqual([...paginationKeys].sort());
			});

			await test.step('Verify URL parameters are sorted after clicking sort option', async () => {
				const sortPortlet = page.locator('.portlet-sort');

				await sortPortlet
					.getByRole('button', {name: 'Sort By'})
					.click();

				await page.getByRole('menuitem', {name: 'Title'}).click();

				const sortKeys = Array.from(
					new URL(page.url()).searchParams.keys()
				);

				expect(sortKeys).toEqual([...sortKeys].sort());
			});
		}
	);
});

for (const reactPaginatorEnabled of [false, true]) {
	const maximumSearchDepthTest = mergeTests(
		test,
		featureFlagsTest({
			'LPD-98858': {enabled: reactPaginatorEnabled}, // Limit Count Accuracy
		})
	);

	const WEB_CONTENTS_COUNT = 25;

	maximumSearchDepthTest.describe(
		`Maximum Search Depth (React paginator ${reactPaginatorEnabled ? 'on' : 'off'})`,
		() => {
			maximumSearchDepthTest(
				'Shows the reachable page and displayed range when the maximum search depth applies',
				{tag: '@LPD-114866'},
				async ({apiHelpers, page, searchPage, site}) => {
					const keyword = getRandomString();

					const basicWebContentStructureId =
						await getBasicWebContentStructureId(apiHelpers);

					for (let count = 0; count < WEB_CONTENTS_COUNT; count++) {
						await apiHelpers.jsonWebServicesJournal.addWebContent({
							ddmStructureId: basicWebContentStructureId,
							groupId: site.id,
							titleMap: {en_US: `${keyword} ${count}`},
						});
					}

					const siteLayout =
						await apiHelpers.jsonWebServicesLayout.addLayout({
							groupId: site.id,
							options: {type: 'portlet'},
							title: getRandomString(),
						});

					const layoutURL = `/web${site.friendlyUrlPath}${siteLayout.friendlyURL}`;

					await page.goto(layoutURL);

					await searchPage.addPortlet('Search Bar', 'Search');

					await searchPage.addPortlet('Search Results', 'Search');

					async function configureSearchResults(
						input: Locator,
						value: string
					) {
						await searchPage.openSearchPortletConfiguration(
							'Search Results'
						);

						await input.fill(value);

						await searchPage.savePortletConfiguration();
					}

					// When the result count accuracy is limited, the count is exact
					// only up to the maximum search depth.

					function getSearchResultsTotal(maximumSearchDepth: number) {
						return reactPaginatorEnabled
							? `${maximumSearchDepth}+`
							: String(WEB_CONTENTS_COUNT);
					}

					const maximumSearchDepthInput =
						searchPage.modalIFrame.getByRole('spinbutton', {
							name: 'Maximum Search Depth',
						});
					const paginationStartParameterInput =
						searchPage.modalIFrame.getByRole('textbox', {
							name: 'Pagination Start Parameter',
						});

					if (reactPaginatorEnabled) {
						await test.step('Enable the limit result count accuracy', async () => {
							await searchPage.openSearchPortletConfiguration(
								'Search Results'
							);

							await searchPage.selectPortletConfigurationsCheckbox(
								[
									{
										label: 'Limit Result Count Accuracy',
										value: true,
									},
								]
							);

							await searchPage.savePortletConfiguration();
						});
					}

					await test.step('Redirect a page beyond the maximum search depth to the last reachable page', async () => {
						await configureSearchResults(
							maximumSearchDepthInput,
							'20'
						);

						await page.goto(
							`${layoutURL}?delta=5&q=${keyword}&start=6`
						);

						await expect(page).toHaveURL(/[?&]start=4(&|$)/);

						await expect(
							searchPage.searchResultsPaginationDescription
						).toHaveText(
							`Showing 16 to 20 of ${getSearchResultsTotal(20)} entries.`
						);
					});

					await test.step('Redirect using the widget pagination start parameter', async () => {
						await configureSearchResults(
							paginationStartParameterInput,
							'start1'
						);

						await page.goto(
							`${layoutURL}?delta=5&q=${keyword}&start1=6`
						);

						await expect(page).toHaveURL(/[?&]start1=4(&|$)/);

						await expect(
							searchPage.searchResultsPaginationDescription
						).toHaveText(
							`Showing 16 to 20 of ${getSearchResultsTotal(20)} entries.`
						);
					});

					await test.step('End the displayed range at the maximum search depth', async () => {
						await configureSearchResults(
							maximumSearchDepthInput,
							'4'
						);

						await page.goto(`${layoutURL}?delta=20&q=${keyword}`);

						await expect(searchPage.searchResultsItems).toHaveCount(
							4
						);

						// With the result count accuracy limited, the total is
						// capped at the maximum search depth, which fits in one
						// page, so the paginator is hidden

						if (reactPaginatorEnabled) {
							await expect(
								searchPage.searchResultsPaginationDescription
							).toBeHidden();
						}
						else {
							await expect(
								searchPage.searchResultsPaginationDescription
							).toHaveText(
								`Showing 1 to 4 of ${WEB_CONTENTS_COUNT} entries.`
							);
						}
					});
				}
			);
		}
	);
}
