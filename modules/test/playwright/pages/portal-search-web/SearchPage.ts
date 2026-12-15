/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {FrameLocator, Locator, Page, expect} from '@playwright/test';

import {clickAndExpectToBeVisible} from '../../utils/clickAndExpectToBeVisible';
import {waitForAlert} from '../../utils/waitForAlert';

export class SearchPage {
	readonly page: Page;
	readonly modalIFrame: FrameLocator;
	readonly addPanelBody: Locator;
	readonly configurationMenuItem: Locator;
	readonly controlMenuAddButton: Locator;
	readonly searchBarInputInMainContent: Locator;
	readonly searchBarInputInNavBar: Locator;
	readonly searchBarPortletInMainContent: Locator;
	readonly searchBarPortletInNavBar: Locator;
	readonly searchBarSuggestions: Locator;
	readonly searchOptionsConfigurationLink: Locator;
	readonly searchResults: Locator;
	readonly searchResultsItems: Locator;
	readonly searchResultsPaginationBar: Locator;
	readonly searchResultsPaginationDescription: Locator;
	readonly searchResultsPaginationItemsPerPageToggle: Locator;
	readonly searchResultsPaginationItemsPerPageDropdown: Locator;
	readonly searchResultsTotalLabel: Locator;
	readonly siteFacetTerms: Locator;

	constructor(page: Page) {
		this.page = page;

		this.addPanelBody = page.locator('.add-content-menu');
		this.controlMenuAddButton = page
			.locator('.control-menu-nav-item')
			.getByRole('button', {
				exact: true,
				name: 'Add',
			});
		this.configurationMenuItem = page.getByRole('menuitem', {
			exact: true,
			name: 'Configuration',
		});
		this.modalIFrame = page.frameLocator('iframe[id="modalIframe"]');
		this.searchBarPortletInMainContent = page.locator(
			'#main-content .portlet-search-bar'
		);
		this.searchBarPortletInNavBar = page.locator(
			'.navbar .portlet-search-bar'
		);
		this.searchOptionsConfigurationLink = page.getByText(
			'Configure additional search options in this page'
		);
		this.searchResults = page.locator('.portlet-search-results');

		// Search Bar Elements

		this.searchBarInputInMainContent =
			this.searchBarPortletInMainContent.getByPlaceholder('Search...');
		this.searchBarInputInNavBar =
			this.searchBarPortletInNavBar.getByPlaceholder('Search...');
		this.searchBarSuggestions = page.locator(
			'.search-bar-suggestions-dropdown-menu'
		);

		// Search Results Elements

		this.searchResultsItems =
			this.searchResults.locator('.list-group-item');
		this.searchResultsPaginationBar =
			this.searchResults.locator('.pagination');
		this.searchResultsPaginationDescription = this.searchResults.locator(
			'.pagination-results'
		);
		this.searchResultsPaginationItemsPerPageToggle =
			this.searchResults.locator('.pagination-items-per-page button');
		this.searchResultsPaginationItemsPerPageDropdown =
			this.searchResults.locator(
				'.pagination-items-per-page .dropdown-menu'
			);
		this.searchResultsTotalLabel = this.searchResults.locator(
			'.search-total-label'
		);

		// Search Facet Elements

		this.siteFacetTerms = page.locator('.portlet-site-facet .term-name');
	}

	async addPortlet(portletName: string, category: string) {
		if (!(await this.addPanelBody.isVisible())) {
			await this.controlMenuAddButton.click();
		}

		await this.addPanelBody
			.getByRole('textbox', {name: 'Search Form'})
			.fill(portletName);

		const categoryPanel = this.addPanelBody.locator('.panel').filter({
			has: this.page.locator(
				`xpath=//span[@class='panel-title' and contains(.,'${category}')]`
			),
		});

		await categoryPanel.getByText(portletName, {exact: true}).click();

		// The widget is rendered before the layout is saved, so wait for the
		// save to finish or a following reload can lose the widget

		const updateLayoutResponsePromise = this.page.waitForResponse(
			(response) =>
				response.request().method() === 'POST' &&
				response.url().includes('/portal/update_layout')
		);

		await categoryPanel
			.locator('li')
			.filter({hasText: new RegExp(`^${portletName}$`)})
			.getByLabel('Add Content')
			.click();

		expect((await updateLayoutResponsePromise).ok()).toBe(true);
	}

	async assertSearchParameter(name: string, values: (number | string)[]) {
		await expect
			.poll(() =>
				new URL(this.page.url()).searchParams.getAll(name).sort()
			)
			.toEqual(values.map(String).sort());
	}

	async assertSearchResults(keyword: string, titles: string[]) {
		await expect(this.searchResultsTotalLabel).toHaveText(
			`${titles.length} ${titles.length === 1 ? 'Result' : 'Results'} for ${keyword}`
		);

		for (const title of titles) {
			await expect(
				this.searchResults.getByRole('link', {exact: true, name: title})
			).toBeVisible();
		}
	}

	async fillPortletConfigurationsInput(
		options: {label: string; value: string}[]
	) {
		for (const option of options) {
			const configurationInput = this.modalIFrame.getByLabel(
				option.label
			);

			await configurationInput.fill(option.value);
		}
	}

	async getSearchFacetCheckbox(
		searchFacetTerm: string | RegExp,
		type: string
	): Promise<Locator> {
		return this.page
			.locator(
				`xpath=//div[contains(.,'${type}') and contains(@class, 'panel-group')]`
			)
			.getByRole('checkbox', {name: searchFacetTerm});
	}

	getSearchFacetClearButton(searchFacetTerm: string | RegExp): Locator {
		return this.page
			.locator('.search-facet')
			.filter({
				has: this.page.getByRole('checkbox', {name: searchFacetTerm}),
			})
			.getByRole('button', {name: /Clear/});
	}

	async getSearchFacetLink(
		searchFacetTerm: string,
		type: string
	): Promise<Locator> {
		return this.page.locator(
			`xpath=//div[contains(.,'${type}') and contains(@class, 'panel-group')]//*[contains(.,'${searchFacetTerm}') and contains(@class, 'term-name')]`
		);
	}

	async goto() {
		await this.page.goto('/web/guest/search');
	}

	async openSearchPortletConfiguration(
		portletName: string,
		index: number = 0
	) {
		const portletTopper = this.page
			.locator('.portlet-topper', {hasText: portletName})
			.nth(index);

		await this.page
			.locator('.portlet', {
				hasText: portletName,
			})
			.nth(index)
			.hover();

		await expect(portletTopper).toBeVisible();

		await portletTopper.getByLabel('Options').click();

		await this.configurationMenuItem.click();

		await expect(this.page.locator('#modalIframe')).toBeVisible();
	}

	async removeSearchPortlet(portletName: string, index: number = 0) {
		const portletTopper = this.page
			.locator('.portlet-topper', {hasText: portletName})
			.nth(index);

		await this.page
			.locator('.portlet', {
				hasText: portletName,
			})
			.nth(index)
			.hover();

		await expect(portletTopper).toBeVisible();

		await portletTopper.getByLabel('Options').click();

		await this.page.once('dialog', async (dialog) => {
			await dialog.accept();
		});

		await this.page
			.getByRole('menuitem', {
				exact: true,
				name: 'Remove',
			})
			.click();
	}

	async savePortletConfiguration() {
		await this.modalIFrame.getByRole('button', {name: 'Save'}).click();

		await waitForAlert(
			this.modalIFrame,
			'Success:You have successfully updated the setup.'
		);

		await this.modalIFrame.getByRole('button', {name: 'Cancel'}).click();
	}

	async searchKeywordInMainContent(searchText: string) {
		await this.searchBarInputInMainContent.fill(searchText);

		await this.searchBarInputInMainContent.press('Enter');
	}

	async searchKeywordInNavBar(searchText: string) {
		await this.searchBarInputInNavBar.fill(searchText);

		await this.searchBarInputInNavBar.press('Enter');
	}

	async selectPaginationItemsPerPage(delta: number, index: number = 0) {
		await clickAndExpectToBeVisible({
			autoClick: true,
			target: this.searchResultsPaginationItemsPerPageDropdown
				.nth(index)
				.getByRole('option', {
					name: new RegExp(`${delta}`),
				}),
			trigger: this.searchResultsPaginationItemsPerPageToggle.nth(index),
		});

		await expect(
			this.searchResultsPaginationItemsPerPageToggle.nth(index)
		).toHaveText(new RegExp(`${delta} Entries`));
	}

	async selectPaginationPageNumber(pageNumber: number) {
		await this.searchResultsPaginationBar
			.getByText(pageNumber.toString())
			.first()
			.click();

		await expect(
			this.searchResultsPaginationBar
				.getByText(pageNumber.toString())
				.first()
		).toHaveAttribute('aria-current', 'page');
	}

	async selectPortletConfigurationsCheckbox(
		options: {label: string; value: boolean}[]
	) {
		for (const option of options) {
			const configurationCheckbox = this.modalIFrame.locator(
				`xpath=//*[text()[contains(.,'${option.label}')]]//input`
			);

			await this.selectSearchFacetCheckbox(
				configurationCheckbox,
				option.value
			);
		}
	}

	async selectPortletConfigurationsSelect(
		options: {label: string; value: string}[]
	) {
		for (const option of options) {
			const configurationSelect = this.modalIFrame.getByLabel(
				option.label,
				{exact: true}
			);

			await configurationSelect.selectOption({label: option.value});
		}
	}

	async selectSearchFacetCheckbox(
		searchFacetCheckbox: Locator,
		value: boolean = true
	) {
		if (value) {
			await searchFacetCheckbox.check();

			await expect(searchFacetCheckbox).toBeChecked();
		}
		else {
			await searchFacetCheckbox.uncheck();

			await expect(searchFacetCheckbox).not.toBeChecked();
		}

		await expect(searchFacetCheckbox).not.toBeDisabled();
	}

	async selectSearchFacetLink(
		searchFacetLink: Locator,
		value: boolean = true
	) {
		await searchFacetLink.click();

		await expect(searchFacetLink).not.toBeDisabled();

		if (value) {
			await expect(searchFacetLink).toHaveClass(/facet-term-selected/);
		}
		else {
			await expect(searchFacetLink).not.toHaveClass(
				/facet-term-selected/
			);
		}
	}
}
