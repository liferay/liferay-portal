/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {isolatedChannelTest} from '../../../fixtures/isolatedChannelTest';
import {loginAnalyticsCloudTest} from '../../../fixtures/loginAnalyticsCloudTest';
import {loginTest} from '../../../fixtures/loginTest';
import {AccountLifecycle} from '../../../helpers/json-web-services/JSONWebServicesOSBFaroApiHelper';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import getRandomString from '../../../utils/getRandomString';
import {selectAndExpectToHaveValue} from '../../../utils/selectAndExpectToHaveValue';
import {waitForAlert} from '../../../utils/waitForAlert';
import {waitForLoading} from '../main/utils/loading';
import {Nanites, runNanites} from '../main/utils/nanites';
import {ACPage, navigateToACPageViaURL} from '../main/utils/navigation';

const STAGES = [
	{conditionValue: 'Technology', field: 'industry', name: 'Awareness'},
	{conditionValue: 'Healthcare', field: 'industry', name: 'Engagement'},
];

export const test = mergeTests(
	apiHelpersTest,
	isolatedChannelTest,
	loginAnalyticsCloudTest(),
	loginTest()
).extend<{
	createLifecycle: (name: string) => Promise<AccountLifecycle>;
	gotoLifecycle: (path?: string) => Promise<void>;
}>({
	createLifecycle: [
		async ({analyticsChannel: channel, apiHelpers, project}, use) => {
			try {
				await use((name) =>
					apiHelpers.jsonWebServicesOSBFaro.createAccountLifecycle({
						channelId: channel.id,
						groupId: project.groupId,
						name,
						stages: STAGES,
					})
				);
			}
			finally {
				await apiHelpers.jsonWebServicesOSBFaro.deleteAccountLifecycles(
					channel.id,
					project.groupId
				);
			}
		},
		{auto: true},
	],
	gotoLifecycle: async ({analyticsChannel: channel, page, project}, use) => {
		await use((path) =>
			navigateToACPageViaURL({
				acPage: ACPage.lifecyclePage,
				channelID: channel.id,
				page,
				path,
				projectID: project.groupId,
			})
		);
	},
});

function randomName(prefix: string) {
	return `${prefix} ${getRandomString().slice(0, 8)}`;
}

async function openSwitchPanel(page: Page) {
	await clickAndExpectToBeVisible({
		target: page.getByText('Switch Lifecycle Dashboard'),
		timeout: 2000,
		trigger: page.getByRole('button', {name: 'Switch Dashboard'}),
	});
}

async function selectMenuAction({
	action,
	menuName = 'Menu',
	page,
}: {
	action: string;
	menuName?: string;
	page: Page;
}) {
	await clickAndExpectToBeVisible({
		autoClick: true,
		target: page.getByRole('menuitem', {exact: true, name: action}),
		timeout: 2000,
		trigger: page.getByRole('button', {exact: true, name: menuName}),
	});
}

test(
	'Create a lifecycle and see it in the lifecycles list',
	{
		tag: '@LPD-123048',
	},
	async ({gotoLifecycle, page}) => {
		const lifecycleName = randomName('Lifecycle');

		await gotoLifecycle();

		await waitForLoading(page);

		await expect(page.getByText('Configure a New Lifecycle')).toBeVisible();

		await page.getByRole('link', {name: 'New Lifecycle'}).click();

		await expect(
			page.getByRole('heading', {name: 'New Lifecycle'})
		).toBeVisible();

		await page.locator('#lifecycleName').fill(lifecycleName);
		await page
			.locator('#lifecycleDescription')
			.fill('Lifecycle description');

		await page.getByRole('button', {name: 'Add Stage'}).click();

		await page.locator('[id^="stageName-"]').fill('Awareness');
		await page
			.locator('[id^="stageDescription-"]')
			.fill('Awareness description');

		await clickAndExpectToBeVisible({
			autoClick: true,
			target: page.getByRole('option', {exact: true, name: 'industry'}),
			timeout: 2000,
			trigger: page.getByLabel('Select Attribute for Condition 1'),
		});

		await clickAndExpectToBeVisible({
			autoClick: true,
			target: page.getByRole('option', {exact: true, name: 'is'}),
			timeout: 2000,
			trigger: page.getByLabel('Select Operator for Condition 1'),
		});

		await page.getByLabel('Value for Condition 1').fill('Technology');

		await page.getByRole('button', {name: 'Create Lifecycle'}).click();

		await page.waitForURL(/lifecycleId=/);

		await expect(
			page.getByRole('heading', {name: lifecycleName})
		).toBeVisible();

		await openSwitchPanel(page);

		await expect(
			page.getByRole('link', {exact: true, name: lifecycleName})
		).toBeVisible();
	}
);

test(
	'Duplicate a lifecycle and save the copy with a new name',
	{
		tag: '@LPD-123048',
	},
	async ({createLifecycle, gotoLifecycle, page}) => {
		const lifecycleName = randomName('Source');
		const copyName = randomName('Copy');

		await createLifecycle(lifecycleName);

		await gotoLifecycle();

		await openSwitchPanel(page);

		await selectMenuAction({
			action: 'Duplicate',
			menuName: `Actions for ${lifecycleName}`,
			page,
		});

		const nameInput = page.locator('#lifecycleName');

		await expect(nameInput).toHaveValue(`${lifecycleName} (1)`);

		await expect(
			page.getByRole('group', {exact: true, name: 'Engagement'})
		).toBeVisible();

		await nameInput.fill(copyName);

		await page.getByRole('button', {name: 'Create Lifecycle'}).click();

		await page.waitForURL(/lifecycleId=/);

		await expect(page.getByRole('heading', {name: copyName})).toBeVisible();

		await openSwitchPanel(page);

		for (const name of [lifecycleName, copyName]) {
			await expect(
				page.getByRole('link', {exact: true, name})
			).toBeVisible();
		}
	}
);

test(
	'Edit a lifecycle and see the changes after reopening it',
	{
		tag: '@LPD-123048',
	},
	async ({createLifecycle, gotoLifecycle, page}) => {
		const newDescription = randomName('Updated');

		const lifecycle = await createLifecycle(randomName('Edit'));

		const editPath = `/${lifecycle.externalReferenceCode}/edit`;

		await gotoLifecycle(editPath);

		await expect(
			page.getByRole('heading', {name: 'Edit Lifecycle'})
		).toBeVisible();

		await page.locator('#lifecycleDescription').fill(newDescription);

		await page
			.getByRole('group', {exact: true, name: 'Engagement'})
			.click();

		await page.locator('[id^="stageName-"]').fill('Consideration');

		await page.getByRole('button', {name: 'Save Lifecycle'}).click();

		await waitForAlert(
			page,
			'Success:The lifecycle was updated successfully.'
		);

		await gotoLifecycle(editPath);

		await expect(page.locator('#lifecycleDescription')).toHaveValue(
			newDescription
		);

		await expect(
			page.getByRole('group', {exact: true, name: 'Consideration'})
		).toBeVisible();

		await expect(
			page.getByRole('group', {exact: true, name: 'Engagement'})
		).toBeHidden();
	}
);

test(
	'Set a lifecycle as the default and see the default mark move to it',
	{
		tag: '@LPD-123048',
	},
	async ({createLifecycle, gotoLifecycle, page}) => {
		const firstName = randomName('First');
		const secondName = randomName('Second');

		await createLifecycle(firstName);
		await createLifecycle(secondName);

		await gotoLifecycle();

		await openSwitchPanel(page);

		const defaultMark = (name: string) =>
			page
				.getByRole('listitem')
				.filter({has: page.getByRole('link', {exact: true, name})})
				.getByRole('img', {name: 'Default'});

		await expect(defaultMark(firstName)).toBeVisible();
		await expect(defaultMark(secondName)).toBeHidden();

		await selectMenuAction({
			action: 'Set Default',
			menuName: `Actions for ${secondName}`,
			page,
		});

		await waitForAlert(
			page,
			'Success:The default lifecycle was updated successfully.'
		);

		await expect(defaultMark(secondName)).toBeVisible();
		await expect(defaultMark(firstName)).toBeHidden();
	}
);

test(
	'Turn lifecycle notifications on and off',
	{
		tag: '@LPD-123048',
	},
	async ({createLifecycle, gotoLifecycle, page}) => {
		await createLifecycle(randomName('Notifications'));

		await gotoLifecycle();

		const dialog = page.getByRole('dialog');
		const newAccountsCheckbox = dialog.getByLabel('New Accounts', {
			exact: true,
		});
		const emailFrequency = dialog.getByLabel('Email Frequency');

		const openNotificationsModal = async () => {
			await selectMenuAction({action: 'Manage Notifications', page});

			await expect(
				dialog.getByText('Manage Lifecycle Notifications')
			).toBeVisible();
		};

		const saveAndReopen = async () => {
			await dialog.getByRole('button', {name: 'Save'}).click();

			await waitForAlert(
				page,
				'Success:Notification settings were saved.'
			);

			await page.reload();

			await openNotificationsModal();
		};

		await openNotificationsModal();

		await expect(newAccountsCheckbox).not.toBeChecked();
		await expect(emailFrequency).toBeDisabled();

		await newAccountsCheckbox.check();

		await selectAndExpectToHaveValue({
			optionLabel: 'Weekly',
			select: emailFrequency,
		});

		await saveAndReopen();

		await expect(newAccountsCheckbox).toBeChecked();
		await expect(emailFrequency).toHaveValue(/weekly/i);

		await newAccountsCheckbox.uncheck();

		await saveAndReopen();

		await expect(newAccountsCheckbox).not.toBeChecked();
		await expect(emailFrequency).toBeDisabled();
	}
);

test(
	'Lifecycle dashboard shows the stage cards and counts of a lifecycle',
	{
		tag: '@LPD-123048',
	},
	async ({apiHelpers, createLifecycle, gotoLifecycle, page}) => {
		const lifecycle = await createLifecycle(randomName('Dashboard'));

		await gotoLifecycle(`/${lifecycle.externalReferenceCode}`);

		await expect(
			page.getByText('Your dashboard is almost ready!')
		).toBeVisible();

		await runNanites({
			apiHelpers,
			naniteNames: [Nanites.AccountLifecycleNanite],
			page,
		});

		await expect(async () => {
			await page.reload();

			await expect(
				page.getByRole('button', {exact: true, name: STAGES[0].name})
			).toBeVisible({timeout: 5000});
		}).toPass({timeout: 60000});

		for (const {name} of STAGES) {
			await expect(
				page.getByRole('button', {exact: true, name})
			).toBeVisible();
		}

		await expect(page.getByText(/% of all accounts/)).toHaveCount(
			STAGES.length
		);
	}
);

test(
	'Delete a lifecycle after confirming and see it leave the list',
	{
		tag: '@LPD-123048',
	},
	async ({createLifecycle, gotoLifecycle, page}) => {
		const keptName = randomName('Kept');
		const lifecycleName = randomName('Delete');

		await createLifecycle(keptName);

		const lifecycle = await createLifecycle(lifecycleName);

		await gotoLifecycle(`/${lifecycle.externalReferenceCode}`);

		await expect(
			page.getByRole('heading', {name: lifecycleName})
		).toBeVisible();

		await selectMenuAction({action: 'Delete', page});

		const dialog = page.getByRole('dialog');

		await expect(
			dialog.getByText(`Delete "${lifecycleName}"?`)
		).toBeVisible();

		await dialog.getByRole('button', {name: 'Delete'}).click();

		await page.waitForURL(/\/lifecycles/);

		await expect(page.getByRole('heading', {name: keptName})).toBeVisible();

		await openSwitchPanel(page);

		await expect(
			page.getByRole('link', {exact: true, name: keptName})
		).toBeVisible();

		await expect(
			page.getByRole('link', {exact: true, name: lifecycleName})
		).toBeHidden();
	}
);
