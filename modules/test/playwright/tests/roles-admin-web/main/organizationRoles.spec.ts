/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {loginTest} from '../../../fixtures/loginTest';
import {rolesPagesTest} from '../../../fixtures/rolesPagesTest';
import {usersAndOrganizationsPagesTest} from '../../../fixtures/usersAndOrganizationsPagesTest';
import {getRandomInt} from '../../../utils/getRandomInt';
import getRandomString from '../../../utils/getRandomString';

export const test = mergeTests(
	dataApiHelpersTest,
	loginTest(),
	rolesPagesTest,
	usersAndOrganizationsPagesTest
);

test(
	'Select Organization Role should show country name, not key',
	{
		tag: ['@LPD-50296'],
	},
	async ({apiHelpers, editUserPage, usersAndOrganizationsPage}) => {
		const organization1 =
			await apiHelpers.headlessAdminUser.postOrganization({
				name: 'Organization' + getRandomInt(),
			});
		const organization2 =
			await apiHelpers.headlessAdminUser.postOrganization({
				name: 'Organization' + getRandomInt(),
				organizationContactInformation: {
					postalAddresses: [
						{
							addressCountry: 'United States',
							addressLocality: getRandomString(),
							addressType: 'billing',
							postalCode: getRandomString(),
							streetAddressLine1: getRandomString(),
						},
					],
				},
			});

		const user = await apiHelpers.headlessAdminUser.postUserAccount();

		await apiHelpers.headlessAdminUser.assignUserToOrganizationByEmailAddress(
			organization1.id,
			user.emailAddress
		);

		await apiHelpers.headlessAdminUser.assignUserToOrganizationByEmailAddress(
			organization2.id,
			user.emailAddress
		);

		await usersAndOrganizationsPage.goToUsers();
		await (
			await usersAndOrganizationsPage.usersTableRowLink(
				user.alternateName
			)
		).click();

		await editUserPage.rolesLink.waitFor({state: 'visible'});
		await editUserPage.rolesLink.click();
		await editUserPage.selectOrganizationRolesButton.click();

		await expect(
			editUserPage.selectOrganizationRolesFrameCell('united-states')
		).not.toBeVisible();
		await expect(
			editUserPage.selectOrganizationRolesFrameCell('United States')
		).toBeVisible();
	}
);

test(
	'Check search works properly for select organization role',
	{tag: ['@LPD-82274']},
	async ({apiHelpers, editUserPage, page, usersAndOrganizationsPage}) => {
		const user = await apiHelpers.headlessAdminUser.postUserAccount();

		const organization =
			await apiHelpers.headlessAdminUser.postOrganization();

		await apiHelpers.headlessAdminUser.assignUserToOrganizationByEmailAddress(
			organization.id,
			user.emailAddress
		);

		apiHelpers.data.push({
			id: `${organization.id}_${user.emailAddress}`,
			type: 'organizationUserAccountAssociation',
		});

		await usersAndOrganizationsPage.goToUsers();
		await (
			await usersAndOrganizationsPage.usersTableRowLink(
				user.alternateName
			)
		).click();

		await editUserPage.rolesLink.click();
		await editUserPage.selectOrganizationRolesButton.click();

		await expect(
			editUserPage.selectOrganizationRolesSearchBar
		).toBeEnabled();

		await editUserPage.selectOrganizationRolesSearchBar.fill(
			'Administrator'
		);
		await editUserPage.selectOrganizationRolesSearchBarButton.click();

		await page.waitForTimeout(500);

		await expect(
			(
				await editUserPage.selectOrganizationRolesTableRow(
					0,
					' Organization Administrator',
					true
				)
			).row
		).toBeVisible();
		expect(
			(
				await editUserPage.selectOrganizationRolesTable
					.getByRole('row')
					.all()
			).length
		).toEqual(2);

		await editUserPage.selectOrganizationRolesSearchBar.fill(
			organization.name
		);
		await editUserPage.selectOrganizationRolesSearchBarButton.click();

		await page.waitForTimeout(500);

		expect(
			(
				await editUserPage.selectOrganizationRolesTable
					.getByRole('row')
					.all()
			).length
		).toEqual(0);
	}
);

test(
	'View organization addresses in role assignees and organization role selector',
	{tag: ['@LPD-119563', '@LPD-119564']},
	async ({
		apiHelpers,
		editUserPage,
		page,
		roleAssigneesPage,
		rolePage,
		rolesPage,
		usersAndOrganizationsPage,
	}) => {
		const twoLetterIsocode = String(getRandomInt()).substring(0, 2);
		const addressName = `AnyName${getRandomInt()}<img src=x onerror="alert('xss')">`;

		const country = await apiHelpers.headlessAdminAddress.postCountry({
			a2: twoLetterIsocode,
			a3: String(getRandomInt()).substring(0, 3),
			active: true,
			name: addressName,
			number: 900 + Math.floor(Math.random() * 100),
		});

		try {
			await apiHelpers.headlessAdminAddress.postCountryRegion(
				country.id,
				{active: true, name: addressName, regionCode: getRandomString()}
			);

			const organization =
				await apiHelpers.headlessAdminUser.postOrganization({
					organizationContactInformation: {
						postalAddresses: [
							{
								addressCountry: twoLetterIsocode,
								addressLocality: addressName,
								addressRegion: addressName,
								addressType: 'billing',
								postalCode: String(getRandomInt()),
								streetAddressLine1: getRandomString(),
							},
						],
					},
				});

			const role = await apiHelpers.headlessAdminUser.postRole({
				name: getRandomString(),
				roleType: 'regular',
			});

			const organization2 =
				await apiHelpers.headlessAdminUser.postOrganization();

			const user = await apiHelpers.headlessAdminUser.postUserAccount();

			for (const {id} of [organization, organization2]) {
				await apiHelpers.headlessAdminUser.assignUserToOrganizationByEmailAddress(
					id,
					user.emailAddress
				);
			}

			page.on('dialog', async (dialog) => {
				if (dialog.type() === 'alert') {
					throw new Error('Unexpected alert');
				}
			});

			const companyId = await page.evaluate(() => {
				return Liferay.ThemeDisplay.getCompanyId();
			});

			const organizationGroup =
				await apiHelpers.jsonWebServicesGroup.getGroupByKey(
					companyId,
					`${organization.name} LFR_ORGANIZATION`
				);

			await apiHelpers.jsonWebServicesGroup.assignRoleToGroup(
				String(role.id),
				[organizationGroup.groupId]
			);

			await rolesPage.goto();

			await rolesPage.rolesTable.search(role.name);
			await rolesPage.selectRole(role.name);
			await rolePage.assigneesLink.click();
			await roleAssigneesPage.organizationsLink.click();

			try {
				await roleAssigneesPage.assigneesTable.changeView('Table');

				await expect(
					page.getByText(addressName, {exact: true})
				).toHaveCount(3);

				await roleAssigneesPage.assigneesTable.changeView('List');

				await expect(
					page.getByText(addressName, {exact: true})
				).toHaveCount(3);
			}
			finally {
				await roleAssigneesPage.assigneesTable.changeView('Table');
			}

			await usersAndOrganizationsPage.goToUsers();
			await (
				await usersAndOrganizationsPage.usersTableRowLink(
					user.alternateName
				)
			).click();

			await editUserPage.rolesLink.click();
			await editUserPage.selectOrganizationRolesButton.click();

			await expect(
				editUserPage.selectOrganizationRolesFrameCell(addressName)
			).toHaveCount(3);
		}
		finally {
			await apiHelpers.headlessAdminAddress.deleteCountry(country.id);
		}
	}
);
