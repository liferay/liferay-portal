/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import {rolesPagesTest} from '../../../fixtures/rolesPagesTest';
import {usersAndOrganizationsPagesTest} from '../../../fixtures/usersAndOrganizationsPagesTest';
import {getRandomInt} from '../../../utils/getRandomInt';
import {performUserSwitch, userData} from '../../../utils/performLogin';
import {PORTLET_URLS} from '../../../utils/portletUrls';

export const test = mergeTests(
	dataApiHelpersTest,
	loginTest(),
	rolesPagesTest,
	usersAndOrganizationsPagesTest
);

const PORTLET_NAMESPACE =
	'_com_liferay_roles_selector_web_portlet_RolesSelectorPortlet_';

const isolatedSiteRolesSelectorTest = mergeTests(test, isolatedSiteTest);

isolatedSiteRolesSelectorTest(
	'Do not show the names of a site and a role the user cannot assign',
	{
		tag: ['@LPD-120585'],
	},
	async ({apiHelpers, page, site, usersAndOrganizationsPage}) => {
		const {accountManagerRole, organization, user} =
			await test.step('Add an organization administrator', async () => {
				const organization =
					await apiHelpers.headlessAdminUser.postOrganization({
						name: 'Organization' + getRandomInt(),
					});
				const user =
					await apiHelpers.headlessAdminUser.postUserAccount();

				userData[user.alternateName] = {
					name: user.givenName,
					password: 'test',
					surname: user.familyName,
				};

				await apiHelpers.headlessAdminUser.assignUserToOrganizationByEmailAddress(
					organization.id,
					user.emailAddress
				);

				const accountManagerRole =
					await apiHelpers.headlessAdminUser.getRoleByName(
						'Account Manager'
					);
				const organizationAdministratorRole =
					await apiHelpers.headlessAdminUser.getRoleByName(
						'Organization Administrator'
					);

				await apiHelpers.headlessAdminUser.assignUserToOrganizationRole(
					organizationAdministratorRole.id,
					user.id,
					organization.id
				);

				return {accountManagerRole, organization, user};
			});

		const siteRole = await test.step('Add a site role', async () => {
			return await apiHelpers.headlessAdminUser.postRole({
				name: 'SiteRole' + getRandomInt(),
				roleType: 'site',
			});
		});

		const rolesSelectorURL =
			await test.step('Get the roles selector URL issued for the organization', async () => {
				await performUserSwitch(page, user.alternateName);

				await usersAndOrganizationsPage.goToOrganizationsWithLimitedAccess();

				await (
					await usersAndOrganizationsPage.organizationsTable.rowActions(
						organization.name
					)
				).click();
				await usersAndOrganizationsPage.assignOrganizationRolesMenuItem.click();

				return new URL(
					await usersAndOrganizationsPage.assignOrganizationRolesIFrame
						.owner()
						.getAttribute('src'),
					page.url()
				);
			});

		await test.step('Check the organization and the organization role', async () => {
			rolesSelectorURL.searchParams.set(
				`${PORTLET_NAMESPACE}roleId`,
				String(accountManagerRole.id)
			);

			const response = await page.request.get(
				rolesSelectorURL.toString()
			);

			const content = await response.text();

			expect(content).toContain(organization.name);
			expect(content).toContain(accountManagerRole.name);
		});

		await test.step('Check the site and the site role', async () => {
			rolesSelectorURL.searchParams.set(
				`${PORTLET_NAMESPACE}groupId`,
				String(site.id)
			);
			rolesSelectorURL.searchParams.set(
				`${PORTLET_NAMESPACE}roleId`,
				String(siteRole.id)
			);

			const response = await page.request.get(
				rolesSelectorURL.toString()
			);

			const content = await response.text();

			expect(content).not.toContain(site.name);
			expect(content).not.toContain(siteRole.name);
		});
	}
);

test(
	'Do not show users list when assigning a role without proper permission',
	{
		tag: ['@LPD-54145'],
	},
	async ({apiHelpers, page, usersAndOrganizationsPage}) => {
		const org1 = await apiHelpers.headlessAdminUser.postOrganization({
			name: 'Organization' + getRandomInt(),
		});
		const user1 = await apiHelpers.headlessAdminUser.postUserAccount();

		userData[user1.alternateName] = {
			name: user1.givenName,
			password: 'test',
			surname: user1.familyName,
		};

		await apiHelpers.headlessAdminUser.assignUserToOrganizationByEmailAddress(
			org1.id,
			user1.emailAddress
		);

		const role = await apiHelpers.headlessAdminUser.getRoleByName(
			'Organization Administrator'
		);

		await apiHelpers.headlessAdminUser.assignUserToOrganizationRole(
			role.id,
			user1.id,
			org1.id
		);

		const org2 = await apiHelpers.headlessAdminUser.postOrganization({
			name: 'Organization' + getRandomInt(),
		});
		const user2 = await apiHelpers.headlessAdminUser.postUserAccount();

		await apiHelpers.headlessAdminUser.assignUserToOrganizationByEmailAddress(
			org2.id,
			user2.emailAddress
		);

		const companyId = await page.evaluate(() => {
			return Liferay.ThemeDisplay.getCompanyId();
		});
		const org2Group = await apiHelpers.jsonWebServicesGroup.getGroupByKey(
			companyId,
			`${org2.name} LFR_ORGANIZATION`
		);
		const authToken = await page.evaluate(() => Liferay.authToken);

		const urlSearchParams = new URLSearchParams();
		urlSearchParams.append('p_p_auth', authToken);
		urlSearchParams.append('p_p_lifecycle', '0');
		urlSearchParams.append('p_p_mode', 'view');
		urlSearchParams.append('p_p_state', 'pop_up');
		urlSearchParams.append(
			`${PORTLET_NAMESPACE}className`,
			'com.liferay.portal.kernel.model.User'
		);
		urlSearchParams.append(
			`${PORTLET_NAMESPACE}groupId`,
			org2Group.groupId
		);
		urlSearchParams.append(`${PORTLET_NAMESPACE}keywords`, '');
		urlSearchParams.append(
			`${PORTLET_NAMESPACE}roleId`,
			role.id.toString()
		);
		urlSearchParams.append(`${PORTLET_NAMESPACE}tabs1`, 'available');

		const baseUrl = `/group/guest${PORTLET_URLS.roleSelector}`;
		const response = await page.request.get(
			baseUrl + '&' + urlSearchParams.toString()
		);

		await page.goto(response.url());

		await expect(
			await usersAndOrganizationsPage.assignOrganizationRolesUserCell(
				user2.name
			)
		).toBeVisible();

		await performUserSwitch(page, user1.alternateName);

		await usersAndOrganizationsPage.goToOrganizationsWithLimitedAccess();

		await (
			await usersAndOrganizationsPage.organizationsTable.rowActions(
				org1.name
			)
		).click();
		await usersAndOrganizationsPage.assignOrganizationRolesMenuItem.click();
		await (
			await usersAndOrganizationsPage.assignOrganizationRolesTableRowLink(
				'Account Manager'
			)
		).click();
		await usersAndOrganizationsPage.assignOrganizationRolesSearchBarButton.click();

		await expect(
			await usersAndOrganizationsPage.assignOrganizationRolesUserTableCell(
				user1.name
			)
		).toBeVisible();

		await page.goto(response.url());

		await expect(
			await usersAndOrganizationsPage.assignOrganizationRolesUserCell(
				user2.name
			)
		).toHaveCount(0);
	}
);
