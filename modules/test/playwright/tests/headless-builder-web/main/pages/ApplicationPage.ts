/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Locator, Page} from '@playwright/test';

import {formatDateForUI} from '../../../../utils/applyFDSDateTimeRangeFilter';

export class ApplicationPage {
	readonly addEndpointButton: Locator;
	readonly addSchemaButton: Locator;
	readonly applicationDescriptionTextBox: Locator;
	readonly applicationTitleTextBox: Locator;
	readonly applicationURLTextBox: Locator;
	readonly continueWithoutSavingButton: Locator;
	readonly createButton: Locator;
	readonly endpointConfigurationSchemaSelector: Locator;
	readonly endpointDescriptionTextBox: Locator;
	readonly endpointPathTextBox: Locator;
	readonly httpMethodButton: Locator;
	readonly page: Page;
	readonly pathParameterTextBox: Locator;
	readonly publishButton: Locator;
	readonly schemaNameTextBox: Locator;
	readonly schemaObjectDefinitionSelector: Locator;

	constructor(page: Page) {
		this.addEndpointButton = page.getByLabel('Add API Endpoint');
		this.addSchemaButton = page.getByLabel('Add New Schema');
		this.applicationDescriptionTextBox = page.getByPlaceholder(
			'Add a short description that describes this API.'
		);
		this.applicationTitleTextBox = page.getByRole('textbox', {
			name: 'Enter title.',
		});
		this.applicationURLTextBox = page.locator('#modalURLField');
		this.continueWithoutSavingButton = page.getByRole('button', {
			name: 'Continue Without Saving',
		});
		this.createButton = page.getByRole('button', {name: 'Create'});
		this.endpointConfigurationSchemaSelector = page.getByLabel(
			'Response Body Schema',
			{exact: true}
		);
		this.endpointDescriptionTextBox = page.getByLabel(
			'Add a short description that describes this endpoint.'
		);
		this.endpointPathTextBox = page.getByPlaceholder('Enter Path');
		this.httpMethodButton = page.getByLabel('Method');
		this.page = page;
		this.pathParameterTextBox = page.getByPlaceholder('{Enter Parameter}');
		this.publishButton = page.getByRole('button', {name: 'Publish'});
		this.schemaNameTextBox = page.getByPlaceholder('Enter name.');
		this.schemaObjectDefinitionSelector = page.getByLabel(
			'Select an Object Definition',
			{exact: true}
		);
	}

	async configureSchemaOfEndpoint(name: string) {
		await this.endpointConfigurationSchemaSelector.click();
		await this.page.getByRole('menuitem', {name}).click();
	}

	async filterTableByLastUpdated(from: Date, to: Date, chained = false) {
		await this.page
			.getByRole('button', {exact: true, name: 'Filter'})
			.click();

		if (chained) {
			await this.page
				.getByRole('button', {exact: true, name: 'Back'})
				.click();
		}

		await this.page.getByRole('menuitem', {name: 'Last updated'}).click();
		await this.page
			.getByRole('textbox', {name: 'From'})
			.fill(formatDateForUI(from));
		await this.page
			.getByRole('textbox', {name: 'To'})
			.fill(formatDateForUI(to));
		await this.page.getByRole('button', {name: 'Add Filter'}).click();
	}

	getTableRow(text: string) {
		return this.page.locator('.fds tbody tr', {hasText: text});
	}

	async goToDetailsTab() {
		await this.page.getByRole('button', {name: 'Details'}).click();
		await this.page.waitForLoadState();
	}

	async goToEndpointsTab() {
		await this.page.getByRole('button', {name: 'Endpoints'}).click();
		await this.page.waitForLoadState();
	}

	async goToSchemasTab() {
		await this.page.getByRole('button', {name: 'Schemas'}).click();
		await this.page.waitForLoadState();
	}

	async goToEndpointConfigurationTab() {
		await this.page.getByRole('tab', {name: 'Configuration'}).click();
		await this.page.waitForLoadState();
	}

	async goToEndpointInfoTab() {
		await this.page.getByRole('tab', {name: 'Info'}).click();
		await this.page.waitForLoadState();
	}

	async goToEditEndpoint(path: string) {
		await this.page.getByRole('button', {name: path}).click();
		await this.page.waitForLoadState();
	}

	async openTableRowActions(text: string) {
		await this.getTableRow(text)
			.getByRole('button', {name: 'Actions'})
			.click();
	}

	async searchTable(keyword: string) {
		await this.page
			.locator('.fds')
			.getByRole('searchbox', {name: 'Search'})
			.fill(keyword);
		await this.page.keyboard.press('Enter');
	}

	async selectEndpointRequestSchema(name: string) {
		await this.page.getByLabel('Request Body Schema').click();
		await this.page.getByRole('menuitem', {name}).click();
	}

	async selectEndpointResponseSchema(name: string) {
		await this.page.getByLabel('Response Body Schema').click();
		await this.page.getByRole('menuitem', {name}).click();
	}

	async setEndpointMethod(method: 'GET' | 'POST') {
		await this.page.getByLabel('Method').click();
		await this.page.getByRole('menuitem', {name: method}).click();
	}

	async setEndpointScope(scope: 'Company' | 'Site') {
		await this.page.getByLabel('Select Scope').click();
		await this.page.getByRole('menuitem', {name: scope}).click();
	}

	async setEndpointType(type: 'Collection' | 'Single Element') {
		await this.page.getByLabel('Select Type').click();
		await this.page.getByRole('menuitem', {name: type}).click();
	}

	async setSchemaMainObjectDefinition(objectName: string) {
		await this.schemaObjectDefinitionSelector.click();
		await this.page.getByRole('menuitem', {name: objectName}).click();
	}

	async createEndpoint(
		method: 'GET' | 'POST',
		scope: 'Company' | 'Site',
		path: string,
		options: {
			pathParameter?: string;
			type?: 'Collection' | 'Single Element';
		} = {}
	) {
		await this.goToEndpointsTab();
		await this.addEndpointButton.click();
		await this.setEndpointMethod(method);

		if (options.type) {
			await this.setEndpointType(options.type);
		}

		await this.setEndpointScope(scope);
		await this.endpointPathTextBox.fill(path);

		if (options.pathParameter) {
			await this.pathParameterTextBox.fill(options.pathParameter);
		}

		await this.createButton.click();
	}

	async createCollectionEndpoint(scope: 'Company' | 'Site', path: string) {
		await this.createEndpoint('GET', scope, path, {type: 'Collection'});
	}

	async createSingleElementEndpoint(
		scope: 'Company' | 'Site',
		path: string,
		pathParameter: string
	) {
		await this.createEndpoint('GET', scope, path, {
			pathParameter,
			type: 'Single Element',
		});
	}
}
