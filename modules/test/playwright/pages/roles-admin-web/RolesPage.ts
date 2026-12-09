/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {FrameLocator, Locator, Page, expect} from '@playwright/test';

import {DataTablePage} from '../account-admin-web/DataTablePage';
import {GlobalMenuPage} from '../product-navigation-applications-menu/GlobalMenuPage';
import {RoleAssigneesPage} from './RoleAssigneesPage';
import {RolePage} from './RolePage';
import {RoleUserGroupSelectorPage} from './RoleUserGroupSelectorPage';

export class RolesPage {
	readonly accountRolesLink: Locator;
	readonly applicationsMenuButton: Locator;
	readonly copyFrame: FrameLocator;
	readonly copyFrameValidNameErrorMessage: Locator;
	readonly copyFrameUniqueNameErrorMessage: Locator;
	readonly copyFrameNewRoleNameInput: Locator;
	readonly copyFrameSaveButton: Locator;
	readonly deleteButton: Locator;
	readonly duplicateMenuItem: Locator;
	readonly globalMenuPage: GlobalMenuPage;
	readonly newRoleNameInput: Locator;
	readonly noPermissionMessage: Locator;
	readonly numberAssigneesCell: (
		roleName: string,
		value: string
	) => Promise<Locator>;
	readonly optionsButton: Locator;
	readonly organizationRolesLink: Locator;
	readonly page: Page;
	readonly roleAssigneesPage: RoleAssigneesPage;
	readonly roleCell: (value: string, exact?: boolean) => Locator;
	readonly rolePage: RolePage;
	readonly rolesLink: (name: string) => Locator;
	readonly roleUserGroupSelectorPage: RoleUserGroupSelectorPage;
	readonly rolesTable: DataTablePage;
	readonly siteRolesLink: Locator;
	readonly statusText: (value: string) => Locator;
	readonly userLink: Locator;

	constructor(page: Page) {
		this.accountRolesLink = page.getByRole('link', {
			exact: true,
			name: 'Account Roles',
		});
		this.applicationsMenuButton = page
			.getByRole('button', {name: 'Open Applications Menu'})
			.or(page.getByTestId('globalMenu'));
		this.copyFrame = page.frameLocator('iframe[id="modalIframe"]');
		this.copyFrameValidNameErrorMessage = this.copyFrame
			.locator('.alert.alert-dismissible')
			.getByText('Please enter a valid name');
		this.copyFrameUniqueNameErrorMessage = this.copyFrame.getByText(
			'Please enter a unique name'
		);
		this.copyFrameNewRoleNameInput =
			this.copyFrame.getByLabel('New Role Name');
		this.copyFrameSaveButton = this.copyFrame.getByRole('button', {
			name: 'Save',
		});
		this.deleteButton = page
			.getByRole('menuitem', {name: 'Delete'})
			.or(page.getByRole('link', {name: 'Delete'}));
		this.duplicateMenuItem = page.getByRole('menuitem', {
			name: 'Duplicate',
		});
		this.globalMenuPage = new GlobalMenuPage(page);
		this.newRoleNameInput = page.getByLabel('New Role Name');
		this.noPermissionMessage = page
			.getByText(
				'You do not have the roles required to access this portlet.'
			)
			.first();
		this.numberAssigneesCell = async (roleName, value) =>
			(await this.rolesTable.row(1, roleName, true)).row.getByRole(
				'cell',
				{exact: true, name: value}
			);
		this.optionsButton = page.getByLabel('Options', {exact: true});
		this.organizationRolesLink = page.getByRole('link', {
			exact: true,
			name: 'Organization Roles',
		});
		this.page = page;
		this.roleAssigneesPage = new RoleAssigneesPage(page);
		this.roleCell = (value, exact = true) =>
			this.page.getByRole('cell', {
				exact,
				name: value,
			});
		this.rolePage = new RolePage(page);
		this.rolesLink = (name) =>
			page.getByRole('link', {
				exact: true,
				name: `${name} Roles`,
			});
		this.roleUserGroupSelectorPage = new RoleUserGroupSelectorPage(page);
		this.rolesTable = new DataTablePage(
			page,
			page
				.locator(
					'#portlet_com_liferay_roles_admin_web_portlet_RolesAdminPortlet div'
				)
				.first()
		);
		this.siteRolesLink = page.getByRole('link', {
			exact: true,
			name: 'Site Roles',
		});
		this.statusText = (value) => page.getByText(value, {exact: true});
		this.userLink = page.getByRole('link', {exact: true, name: 'User'});
	}

	async goto() {
		await this.globalMenuPage.goToControlPanel('Roles');
	}

	async gotoCopyRole(redirectURL: string) {
		const namespace =
			'_com_liferay_roles_admin_web_portlet_RolesAdminPortlet_';

		const searchParams = new URLSearchParams({
			[`${namespace}mvcPath`]: '/copy_role.jsp',
			[`${namespace}redirectURL`]: redirectURL,
			p_p_id: 'com_liferay_roles_admin_web_portlet_RolesAdminPortlet',
			p_p_lifecycle: '0',
			p_p_state: 'maximized',
		});

		await this.page.goto(`/group/control_panel/manage?${searchParams}`);
	}

	async selectRole(roleName: string) {
		await this.page.getByRole('link', {name: roleName}).click();
	}

	async assignRoleToUserGroup(roleName: string, userGroupName: string) {
		await this.rolesTable.changeView('Table');
		await this.rolesTable.search(roleName);
		await (await this.rolesTable.cellLink(roleName)).click();
		await this.rolePage.assigneesLink.click();

		await expect(
			this.roleAssigneesPage.assigneesTable.cell(userGroupName)
		).toHaveCount(0);

		await expect(this.roleAssigneesPage.userGroupsLink).toBeVisible();

		await this.roleAssigneesPage.userGroupsLink.click();

		await expect(
			this.roleAssigneesPage.noDataMessage('user groups')
		).toBeVisible();
		await expect(
			this.roleAssigneesPage.assigneesTable.cell(userGroupName)
		).toHaveCount(0);

		await this.roleAssigneesPage.assigneesTable.newButton.click();

		await expect(
			this.roleUserGroupSelectorPage.userGroupsTable.cell(userGroupName)
		).toBeVisible();

		await this.roleUserGroupSelectorPage.assignUserGroups([userGroupName]);

		await expect(
			this.roleAssigneesPage.assigneesTable.cell(userGroupName)
		).toBeVisible();
	}
}
