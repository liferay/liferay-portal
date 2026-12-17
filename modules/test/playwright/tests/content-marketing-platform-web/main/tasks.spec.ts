/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../fixtures/featureFlagsTest';
import {globalMenuPagesTest} from '../../../fixtures/globalMenuPagesTest';
import {loginTest} from '../../../fixtures/loginTest';
import {workflowPagesTest} from '../../../fixtures/workflowPagesTest';
import {DataApiHelpers} from '../../../helpers/ApiHelpers';
import {addSpaceUser} from '../../../utils/addSpaceUser';
import {applyFDSSelectionFilter} from '../../../utils/applyFDSSelectionFilter';
import {clickAndExpectToBeVisible} from '../../../utils/clickAndExpectToBeVisible';
import dragAndDropElement from '../../../utils/dragAndDropElement';
import getRandomString from '../../../utils/getRandomString';
import {performUserSwitch} from '../../../utils/performLogin';
import {waitForAlert} from '../../../utils/waitForAlert';
import {SITE_CMS_SPACE_EXTERNAL_REFERENCE_CODE} from '../../setup/site-cms-site/constants/space';
import {cmsPagesTest} from '../../site-cms-site-initializer/main/fixtures/cmsPagesTest';
import {cmpPagesTest} from './fixtures/cmpPagesTest';
import {toDateString} from './utils/toDateString';

const test = mergeTests(
	cmpPagesTest,
	cmsPagesTest,
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-107678': {enabled: true},
	}),
	globalMenuPagesTest,
	loginTest(),
	workflowPagesTest
);

const governanceDashboardTest = mergeTests(
	test,
	featureFlagsTest({
		'LPD-82226': {enabled: true},
	})
);

const cmpProject = 'cmp/projects';
const cmpTask = 'cmp/tasks';
let project;
const tasks = [];
let taskNames: string[] = [];

async function addBasicWebContent(
	apiHelpers: DataApiHelpers,
	spaceName: string,
	title: string
) {
	return apiHelpers.objectEntry.postObjectEntry(
		{
			objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
			title,
		},
		'cms/basic-web-contents',
		spaceName
	);
}

async function addSpaceWithWorkflowTaskAssignedToMe(
	apiHelpers: DataApiHelpers,
	title: string
) {
	const space = await apiHelpers.headlessAssetLibrary.createSpace();

	const objectDefinition =
		await apiHelpers.objectAdmin.getObjectDefinitionByName(
			'CMSBasicWebContent'
		);

	const workflowDefinition =
		await apiHelpers.headlessAdminWorkflow.getWorkflowDefinitionByName(
			'Single Approver'
		);

	await apiHelpers.headlessAdminWorkflow.postWorkflowDefinitionLink(
		objectDefinition.className,
		space.siteId,
		workflowDefinition.id,
		workflowDefinition.name,
		Number(workflowDefinition.version)
	);

	const objectEntry = await addBasicWebContent(apiHelpers, space.name, title);

	let workflowTask;

	await expect(async () => {
		workflowTask =
			await apiHelpers.headlessAdminWorkflow.getWorkflowTaskByAsset(
				objectDefinition.className,
				String(objectEntry.id)
			);

		expect(workflowTask).toBeTruthy();
	}).toPass();

	const userAccount = await apiHelpers.headlessAdminUser.getMyUserAccount();

	await apiHelpers.headlessAdminWorkflow.postAssignTaskToUser(
		workflowTask.id,
		userAccount.id
	);

	return {space, workflowTask};
}

async function addSpaceWithOverdueWorkflowTask(
	apiHelpers: DataApiHelpers,
	title: string
) {
	const {space, workflowTask} = await addSpaceWithWorkflowTaskAssignedToMe(
		apiHelpers,
		title
	);

	await apiHelpers.headlessAdminWorkflow.postWorkflowTaskUpdateDueDate(
		workflowTask.id,
		new Date(Date.parse(workflowTask.dateCreated) + 1000)
	);

	return space;
}

/**
 * Formats a date as its long month name and year.
 * For example: getMonthYearLabel(new Date(2026, 5, 15)) // "June 2026"
 */
const getMonthYearLabel = (date: Date): string =>
	date.toLocaleDateString('en-US', {month: 'long', year: 'numeric'});

test.beforeEach(async ({apiHelpers}) => {
	taskNames = [getRandomString(), getRandomString(), getRandomString()];

	project = await apiHelpers.objectEntry.postObjectEntry(
		{
			title: getRandomString(),
		},
		cmpProject
	);

	for (const taskName of taskNames) {
		const task = await apiHelpers.objectEntry.postObjectEntry(
			{
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: taskName,
			},
			cmpTask,
			project.scopeKey
		);
		tasks.push(task);
	}
});

test.afterEach(async ({apiHelpers}) => {
	const bulkActionTasks = 'cms/bulk-action-tasks';

	const bulkTasks =
		await apiHelpers.objectEntry.getObjectDefinitionObjectEntries(
			bulkActionTasks
		);

	for (const bulkTask of bulkTasks.items) {
		await apiHelpers.objectEntry.deleteObjectEntry(
			bulkActionTasks,
			bulkTask.id
		);
	}
});

test.use({viewport: {height: 1080, width: 1920}});

test(
	'Bulk actions and selection are hidden for project members',
	{tag: ['@LPD-99451']},
	async ({apiHelpers, page, tasksPage}) => {
		const defaultSpace =
			await apiHelpers.headlessAssetLibrary.createSpace();

		const user = await addSpaceUser(
			apiHelpers,
			project.systemProperties.scope.externalReferenceCode,
			'Project Member'
		);

		await apiHelpers.headlessAssetLibrary.putAssetLibraryUserAccount(
			defaultSpace.externalReferenceCode,
			user.externalReferenceCode
		);

		await performUserSwitch(page, user.alternateName);

		await tasksPage.goto();

		await tasksPage.projectTasksTab.click();

		await expect(tasksPage.getItem(taskNames[0])).toBeVisible();
		await expect(tasksPage.getItemCheckbox(taskNames[0])).toBeHidden();

		await tasksPage.allTasksTab.click();

		await expect(tasksPage.getItem(taskNames[0])).toBeVisible();
		await expect(tasksPage.getItemCheckbox(taskNames[0])).toBeHidden();

		await performUserSwitch(page, 'test');
	}
);

test('Bulk delete tasks', {tag: ['@LPD-75299']}, async ({page, tasksPage}) => {
	await test.step('Select 2 task and delete them using the Bulk Action', async () => {
		await tasksPage.goto();

		await tasksPage.projectTasksTab.click();

		await tasksPage.getItemCheckbox(taskNames[0]).check();
		await tasksPage.getItemCheckbox(taskNames[1]).check();

		await tasksPage.execTreeBulkItemAction('Delete');

		await tasksPage.dialogDeleteButton.click();

		await waitForAlert(page, 'Info:Delete action started for 2 tasks.', {
			autoClose: true,
			type: 'info',
		});

		await expect(async () => {
			await tasksPage.goto();

			await expect(tasksPage.getItem(taskNames[0])).toBeHidden();
			await expect(tasksPage.getItem(taskNames[1])).toBeHidden();
			await expect(tasksPage.getItem(taskNames[2])).toBeVisible();
		}).toPass({timeout: 10000});
	});
});

test(
	'Bulk delete tasks except the ones unchecked after Select All',
	{tag: ['@LPD-107810']},
	async ({apiHelpers, page, tasksPage}) => {
		const title = getRandomString();

		await Promise.all(
			Array.from({length: 22}, (_, i) =>
				apiHelpers.objectEntry.postObjectEntry(
					{
						r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
						title: `${title} ${i}`,
					},
					cmpTask,
					project.scopeKey
				)
			)
		);

		await tasksPage.goto();

		await tasksPage.projectTasksTab.click();

		const searchInput = page.getByRole('searchbox', {name: 'Search'});

		await searchInput.fill(title);

		await searchInput.press('Enter');

		const items = tasksPage.getItem(title);

		await expect(items.first()).toBeVisible();

		await page.getByTitle('Select All', {exact: true}).check();

		await items.first().getByRole('checkbox').uncheck();

		await expect(
			page.getByText('21 of 22 Items Selected', {exact: true})
		).toBeVisible();

		await tasksPage.execTreeBulkItemAction('Delete');

		await expect(
			page.getByRole('heading', {name: 'Delete 21 Tasks'})
		).toBeVisible();

		await tasksPage.dialogDeleteButton.click();

		await waitForAlert(page, 'Info:Delete action started for 21', {
			autoClose: true,
			type: 'info',
		});

		await expect(items).toHaveCount(1);
	}
);

test(
	'Bulk update the assignee of an task',
	{tag: ['@LPD-75299']},
	async ({page, tasksPage}) => {
		await test.step('Select 2 task and update its assignee using the Bulk Action', async () => {
			await tasksPage.goto();

			await tasksPage.projectTasksTab.click();

			await tasksPage.getItemCheckbox(taskNames[0]).check();
			await tasksPage.getItemCheckbox(taskNames[1]).check();

			await tasksPage.execTreeBulkItemAction('Assign to...');

			await expect(tasksPage.assignTaskToDialog).toBeVisible();

			await page.getByPlaceholder('Unassigned').fill('Project Member');

			await page
				.getByRole('option', {
					name: 'Project Member',
				})
				.click();

			await tasksPage.saveButton.click();

			await expect(async () => {
				await tasksPage.goto();

				await expect(
					page.getByRole('row', {
						name: 'Project Member',
					})
				).toHaveCount(2, {timeout: 1000});
			}).toPass({timeout: 10000});
		});
	}
);

test(
	'Bulk update the due date of an task',
	{tag: ['@LPD-75299']},
	async ({page, tasksPage}) => {
		await test.step('Select 2 task and update its due date using the Bulk Action', async () => {
			await tasksPage.goto();

			await tasksPage.projectTasksTab.click();

			await tasksPage.getItemCheckbox(taskNames[0]).check();
			await tasksPage.getItemCheckbox(taskNames[1]).check();

			await tasksPage.execTreeBulkItemAction('Update Due Date');

			await expect(tasksPage.updateDueDateDialog).toBeVisible();

			const locale = await page.evaluate(() => {
				return Liferay.ThemeDisplay.getBCP47LanguageId();
			});

			const tomorrow = new Date();

			tomorrow.setDate(tomorrow.getDate() + 1);

			const dateString = tomorrow.toLocaleDateString(locale, {
				day: '2-digit',
				month: '2-digit',
				year: 'numeric',
			});

			await page.getByPlaceholder('MM/DD/YYYY').fill(dateString);

			await tasksPage.saveButton.click();

			await expect(async () => {
				await tasksPage.goto();

				const expectedDate = tomorrow.toLocaleDateString(locale, {
					day: 'numeric',
					month: 'short',
					year: 'numeric',
				});

				await expect(
					page.getByRole('row', {name: expectedDate})
				).toHaveCount(2);
			}).toPass({timeout: 10000});
		});
	}
);

test(
	'Bulk update the state of an task',
	{tag: ['@LPD-75299']},
	async ({page, tasksPage}) => {
		await test.step('Select 2 task and update its state using the Bulk Action', async () => {
			await tasksPage.goto();

			await tasksPage.projectTasksTab.click();

			await tasksPage.getItemCheckbox(taskNames[0]).check();
			await tasksPage.getItemCheckbox(taskNames[1]).check();

			await tasksPage.execTreeBulkItemAction('Update State');

			await expect(tasksPage.updateStateDialog).toBeVisible();

			await tasksPage.updateStateSelector.click();

			await page.getByRole('option', {name: 'Blocked'}).click();

			await tasksPage.saveButton.click();

			await expect(async () => {
				await tasksPage.goto();

				await expect(
					page.getByRole('row', {name: 'Blocked'})
				).toHaveCount(2);
			}).toPass({timeout: 10000});
		});
	}
);

test(
	'Bulk update the state of workflow tasks grouped by workflow and step',
	{tag: ['@LPD-103721']},
	async ({apiHelpers, page, tasksPage}) => {
		const blogTitles = [getRandomString(), getRandomString()];

		await test.step('Link Single Approver to the blog structure', async () => {
			const objectDefinition =
				await apiHelpers.objectAdmin.getObjectDefinitionByName(
					'CMSBlog'
				);

			const space = await apiHelpers.headlessAssetLibrary.getAssetLibrary(
				SITE_CMS_SPACE_EXTERNAL_REFERENCE_CODE
			);

			const workflowDefinition =
				await apiHelpers.headlessAdminWorkflow.getWorkflowDefinitionByName(
					'Single Approver'
				);

			await apiHelpers.headlessAdminWorkflow.postWorkflowDefinitionLink(
				objectDefinition.className,
				space.siteId,
				workflowDefinition.id,
				workflowDefinition.name,
				Number(workflowDefinition.version)
			);
		});

		await test.step('Create two CMS blog entries, each linked to a task', async () => {
			const linkedTask = await apiHelpers.objectEntry.postObjectEntry(
				{
					r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
					title: getRandomString(),
				},
				cmpTask,
				project.scopeKey
			);

			const objectDefinition =
				await apiHelpers.objectAdmin.getObjectDefinitionByName(
					'CMSBlog'
				);

			for (const title of blogTitles) {
				const blog = await apiHelpers.objectEntry.postObjectEntry(
					{
						objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
						title,
					},
					'cms/blogs',
					'Default'
				);

				await apiHelpers.objectEntry.postObjectEntry(
					{
						classExternalReferenceCode: blog.externalReferenceCode,
						className: objectDefinition.className,
						groupExternalReferenceCode:
							blog.systemProperties.scope.externalReferenceCode,
						r_cmpTaskToCMPTaskLinks_c_cmpTaskId: linkedTask.id,
					},
					'cmp/task-links',
					project.scopeKey
				);
			}
		});

		await test.step('Assign both workflow tasks to the current user', async () => {
			const myUserAccount =
				await apiHelpers.headlessAdminUser.getMyUserAccount();

			let blogWorkflowTasks: {id: number}[] = [];

			await expect(async () => {
				const {items} =
					await apiHelpers.headlessAdminWorkflow.getWorkflowTasksBySubmittingUser(
						myUserAccount.id,
						-1
					);

				blogWorkflowTasks = (items ?? []).filter(
					(workflowTask: {objectReviewed?: {assetTitle?: string}}) =>
						blogTitles.includes(
							workflowTask.objectReviewed?.assetTitle as string
						)
				);

				expect(blogWorkflowTasks).toHaveLength(blogTitles.length);
			}).toPass({timeout: 30000});

			for (const workflowTask of blogWorkflowTasks) {
				await apiHelpers.headlessAdminWorkflow.postAssignTaskToUser(
					workflowTask.id,
					myUserAccount.id
				);
			}
		});

		await test.step('Select both tasks and open the bulk update state modal', async () => {
			await expect(async () => {
				await tasksPage.goto();

				await tasksPage.workflowTasksTab.click();

				for (const title of blogTitles) {
					await expect(tasksPage.getItem(title)).toBeVisible({
						timeout: 2000,
					});
				}
			}).toPass({timeout: 30000});

			for (const title of blogTitles) {
				await tasksPage
					.getItem(title)
					.getByLabel('Select Item')
					.check();
			}

			await tasksPage.execBulkItemAction('Update State');

			await expect(tasksPage.bulkUpdateStateDialog).toBeVisible();
		});

		await test.step('The tasks are grouped under their workflow and current step', async () => {
			await expect(
				tasksPage.bulkUpdateStateDialog.getByText('Single Approver')
			).toBeVisible();

			await expect(
				tasksPage.bulkUpdateStateDialog.getByText('2 Tasks')
			).toBeVisible();

			await expect(
				tasksPage.bulkUpdateStateDialog.getByText(
					'Current Step: Review'
				)
			).toBeVisible();

			for (const title of blogTitles) {
				await expect(
					tasksPage.bulkUpdateStateDialog.getByRole('link', {
						name: title,
					})
				).toBeVisible();
			}
		});

		await test.step('Choosing a transition is required before the state can be updated', async () => {
			await expect(tasksPage.bulkUpdateStateButton).toBeDisabled();

			await tasksPage.getBulkUpdateStateSelector('review').click();

			await page.getByRole('option', {name: 'approve'}).click();

			await expect(tasksPage.bulkUpdateStateButton).toBeEnabled();
		});

		await test.step('The transition is applied once a comment is saved', async () => {
			await tasksPage.bulkUpdateStateButton.click();

			await expect(tasksPage.addCommentDialog).toBeVisible();

			await tasksPage.addCommentDialog
				.getByLabel('Comment')
				.fill('Approving both entries');

			await tasksPage.saveButton.click();

			await waitForAlert(
				page,
				'State was successfully updated for 2 tasks.',
				{autoClose: true, type: 'success'}
			);
		});

		await test.step('The transitioned tasks are marked completed', async () => {
			await expect(async () => {
				await tasksPage.goto();

				await tasksPage.workflowTasksTab.click();

				for (const title of blogTitles) {
					await expect(tasksPage.getItem(title)).toContainText(
						'Completed'
					);
				}
			}).toPass({timeout: 30000});
		});
	}
);

test(
	'Calendar view can drag tasks to update their due dates',
	{tag: ['@LPD-69885', '@LPD-93269']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const taskTitle = getRandomString();

		const rescheduledDate = new Date();

		rescheduledDate.setDate(18);

		const scheduledDate = new Date();

		scheduledDate.setDate(15);

		const unscheduledTaskDate = new Date();

		unscheduledTaskDate.setDate(20);

		const {calendarView} = tasksPage;

		await test.step('Create a task with a due date', async () => {
			await apiHelpers.objectEntry.postObjectEntry(
				{
					dueDate: `${toDateString(scheduledDate)}T00:00:00Z`,
					r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
					title: taskTitle,
				},
				cmpTask,
				project.scopeKey
			);
		});

		await test.step('View the project and open its calendar view', async () => {
			await projectsPage.goto();

			await projectsPage.getProject(project.title).click();

			await projectPage.tasksTab.click();

			await tasksPage.tableViewButton.click();

			await calendarView.viewOption.click();

			await expect(calendarView.title).toBeVisible();
		});

		await test.step('Dragging the task to another day updates its due date', async () => {
			const sourceCell = tasksPage.getCalendarDayCell(scheduledDate);
			const targetCell = tasksPage.getCalendarDayCell(rescheduledDate);

			await tasksPage.dragCalendarItemToDay(
				sourceCell.getByText(taskTitle, {exact: true}),
				targetCell
			);

			await waitForAlert(
				page,
				`${taskTitle} due date was successfully updated.`
			);

			await expect(
				targetCell.getByText(taskTitle, {exact: true})
			).toBeVisible();

			await expect(
				sourceCell.getByText(taskTitle, {exact: true})
			).toBeHidden();
		});

		await test.step('Dragging an unscheduled task into the calendar schedules it', async () => {
			await expect(calendarView.unscheduledTasksButton).toContainText(
				'3 Tasks With No Due Date'
			);

			await clickAndExpectToBeVisible({
				target: calendarView.unscheduledTasksPanel,
				trigger: calendarView.unscheduledTasksButton,
			});

			await tasksPage.dragCalendarItemToDay(
				calendarView.unscheduledTasksPanel.getByText(taskNames[0], {
					exact: true,
				}),
				tasksPage.getCalendarDayCell(unscheduledTaskDate)
			);

			await waitForAlert(
				page,
				`${taskNames[0]} due date was successfully updated.`
			);

			await expect(calendarView.unscheduledTasksPanel).toBeVisible();

			await expect(
				calendarView.unscheduledTasksPanel.getByText(taskNames[0], {
					exact: true,
				})
			).toBeHidden();

			await expect(calendarView.unscheduledTasksButton).toContainText(
				'2 Tasks With No Due Date'
			);
		});

		await test.step('The new due dates persist after the page reloads', async () => {
			await page.reload();

			await expect(calendarView.title).toBeVisible();

			await expect(
				tasksPage
					.getCalendarDayCell(rescheduledDate)
					.getByText(taskTitle, {exact: true})
			).toBeVisible();

			await expect(
				tasksPage
					.getCalendarDayCell(unscheduledTaskDate)
					.getByText(taskNames[0], {exact: true})
			).toBeVisible();

			await expect(calendarView.unscheduledTasksButton).toContainText(
				'2 Tasks With No Due Date'
			);
		});
	}
);

test(
	'Calendar view creates a task by clicking a day',
	{tag: ['@LPD-93258', '@LPD-97621']},
	async ({page, projectPage, projectsPage, tasksPage}) => {
		const taskTitle = getRandomString();

		const targetDate = new Date();

		targetDate.setDate(15);

		const dayCell = tasksPage.getCalendarDayCell(targetDate);

		await test.step('View the project and open its calendar view', async () => {
			await projectsPage.goto();

			await projectsPage.getProject(project.title).click();

			await projectPage.tasksTab.click();

			await tasksPage.tableViewButton.click();

			await tasksPage.calendarView.viewOption.click();

			await expect(tasksPage.calendarView.title).toBeVisible();
		});

		await test.step('Click the add task button to open the create task modal', async () => {
			const addTaskButton = dayCell.getByLabel('Add Task');

			await dayCell.hover();

			await clickAndExpectToBeVisible({
				target: tasksPage.titleInput,
				trigger: addTaskButton,
			});
		});

		await test.step('The clicked day is pre-filled as the due date', async () => {
			const locale = await page.evaluate(() =>
				Liferay.ThemeDisplay.getBCP47LanguageId()
			);

			const expectedDueDate = targetDate.toLocaleDateString(locale, {
				day: '2-digit',
				month: '2-digit',
				year: 'numeric',
			});

			await expect(
				page.getByLabel('Due Date', {exact: true})
			).toHaveValue(expectedDueDate);
		});

		await test.step('Fill in the title and save', async () => {
			await tasksPage.titleInput.fill(taskTitle);

			await tasksPage.saveButton.click();
		});

		await test.step('The new task appears on the clicked day', async () => {
			await expect(
				dayCell.getByText(taskTitle, {exact: true})
			).toBeVisible();
		});

		await test.step('Clicking a day slot opens the create task modal with that day pre-filled', async () => {
			const daySlotDate = new Date();

			daySlotDate.setDate(10);

			await clickAndExpectToBeVisible({
				target: tasksPage.titleInput,
				trigger: tasksPage.getCalendarDayCell(daySlotDate),
			});

			const locale = await page.evaluate(() =>
				Liferay.ThemeDisplay.getBCP47LanguageId()
			);

			await expect(
				page.getByLabel('Due Date', {exact: true})
			).toHaveValue(
				daySlotDate.toLocaleDateString(locale, {
					day: '2-digit',
					month: '2-digit',
					year: 'numeric',
				})
			);

			await page.getByRole('button', {name: 'Cancel'}).click();

			await expect(tasksPage.titleInput).toBeHidden();
		});

		await test.step('Saving from a day slot keeps the calendar on the navigated month', async () => {
			const nextMonthTaskTitle = getRandomString();

			const nextMonthDate = new Date();

			nextMonthDate.setDate(15);
			nextMonthDate.setMonth(nextMonthDate.getMonth() + 1);

			await tasksPage.calendarView.nextMonthButton.click();

			const nextMonthDayCell =
				tasksPage.getCalendarDayCell(nextMonthDate);

			await clickAndExpectToBeVisible({
				target: tasksPage.titleInput,
				trigger: nextMonthDayCell,
			});

			await tasksPage.titleInput.fill(nextMonthTaskTitle);

			await tasksPage.saveButton.click();

			await expect(
				nextMonthDayCell.getByText(nextMonthTaskTitle, {exact: true})
			).toBeVisible();
		});
	}
);

test(
	'Calendar view displays task actions',
	{tag: ['@LPD-69885', '@LPD-96185']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const scheduledTaskTitle = getRandomString();

		const targetDate = new Date();

		targetDate.setDate(15);

		const dueDate = toDateString(targetDate);

		const {calendarView} = tasksPage;

		const dayCell = tasksPage.getCalendarDayCell(targetDate);

		const kebab = dayCell.getByLabel('Actions');

		const taskEvent = dayCell.getByText(scheduledTaskTitle);

		await test.step('Create a task with a due date', async () => {
			await apiHelpers.objectEntry.postObjectEntry(
				{
					dueDate: `${dueDate}T00:00:00Z`,
					r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
					title: scheduledTaskTitle,
				},
				cmpTask,
				project.scopeKey
			);
		});

		await test.step('View the project and open its calendar view', async () => {
			await projectsPage.goto();

			await projectsPage.getProject(project.title).click();

			await projectPage.tasksTab.click();

			await tasksPage.tableViewButton.click();

			await calendarView.viewOption.click();

			await expect(calendarView.title).toBeVisible();
		});

		await test.step('Open the kebab and run an action without navigating away', async () => {
			await taskEvent.hover();

			await kebab.click();

			await expect(page).not.toHaveURL(/\/e\/task\//);

			await page.getByRole('menuitem', {name: 'Watch Task'}).click();

			await expect(page).not.toHaveURL(/\/e\/task\//);
		});

		await test.step('Check the unscheduled panel tasks display a kebab and clicking it shows the actions', async () => {
			await clickAndExpectToBeVisible({
				target: calendarView.unscheduledTasksPanel,
				trigger: calendarView.unscheduledTasksButton,
			});

			await clickAndExpectToBeVisible({
				target: page.getByRole('menuitem', {name: 'Delete'}),
				trigger: calendarView.unscheduledTasksPanel
					.getByLabel('Actions')
					.first(),
			});
		});
	}
);

test(
	'Calendar view properly displays tasks',
	{tag: ['@LPD-69885', '@LPD-96021']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const now = new Date();

		const currentLabel = getMonthYearLabel(now);
		const nextLabel = getMonthYearLabel(
			new Date(now.getFullYear(), now.getMonth() + 1, 1)
		);
		const previousLabel = getMonthYearLabel(
			new Date(now.getFullYear(), now.getMonth() - 1, 1)
		);
		const todayDate = toDateString(now);

		const tomorrow = new Date();

		tomorrow.setDate(tomorrow.getDate() + 1);

		const dueDate = toDateString(tomorrow);

		const taskTitleBase = getRandomString();

		const taskTitles = Array.from(
			{length: 5},
			(_, index) => `${taskTitleBase}-${index}`
		);

		const unscheduledTaskTitle = `${taskTitleBase}-unscheduled`;

		await test.step('Create three tasks on the same due date and one without a due date', async () => {
			for (const title of taskTitles) {
				await apiHelpers.objectEntry.postObjectEntry(
					{
						dueDate: `${dueDate}T00:00:00Z`,
						r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
						title,
					},
					cmpTask,
					project.scopeKey
				);
			}

			await apiHelpers.objectEntry.postObjectEntry(
				{
					r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
					title: unscheduledTaskTitle,
				},
				cmpTask,
				project.scopeKey
			);
		});

		const {calendarView} = tasksPage;

		await test.step('View the project and open its Tasks tab', async () => {
			await projectsPage.goto();

			await projectsPage.getProject(project.title).click();

			await projectPage.tasksTab.click();
		});

		await test.step('Calendar view is available and can be selected', async () => {
			await tasksPage.tableViewButton.click();

			await expect(calendarView.viewOption).toBeVisible();

			await calendarView.viewOption.click();
		});

		await test.step('Calendar shows the current month and year', async () => {
			await expect(calendarView.title).toBeVisible();

			await expect(calendarView.title).toContainText(currentLabel);
		});

		await test.step('Next and previous buttons change the title', async () => {
			await calendarView.nextMonthButton.click();

			await expect(calendarView.title).toContainText(nextLabel);

			await calendarView.previousMonthButton.click();
			await calendarView.previousMonthButton.click();

			await expect(calendarView.title).toContainText(previousLabel);
		});

		await test.step('Date picker jumps the calendar to the selected month', async () => {
			await calendarView.title.click();

			await expect(calendarView.datePickerMenu).toBeVisible();

			await calendarView.datePickerMenu
				.getByText('15', {exact: true})
				.click();

			await expect(calendarView.title).toContainText(currentLabel);
		});

		await test.step('Today button returns to the current month', async () => {
			await calendarView.previousMonthButton.click();

			await expect(calendarView.title).toContainText(previousLabel);

			await calendarView.todayButton.click();

			await expect(calendarView.title).toContainText(currentLabel);
		});

		await test.step('The current date is highlighted', async () => {
			await expect(page.locator('.fc-day-today')).toBeVisible();

			await expect(page.locator('.fc-day-today')).toHaveAttribute(
				'data-date',
				todayDate
			);
		});

		await test.step('The tasks appear on their due date', async () => {
			await expect(
				tasksPage
					.getCalendarDayCell(tomorrow)
					.getByText(taskTitles[0], {exact: true})
			).toBeVisible();
		});

		await test.step('Clicking a task opens its view page', async () => {
			await tasksPage
				.getCalendarDayCell(tomorrow)
				.getByText(taskTitles[0], {exact: true})
				.click();

			await expect(page).toHaveURL(/\/e\/task\//);

			await expect(
				page.getByText(taskTitles[0], {exact: true})
			).toBeVisible();

			await page.goBack();

			await expect(calendarView.title).toBeVisible();
		});

		await test.step('A More link reveals the tasks hidden in a dense day', async () => {
			const dayCell = tasksPage.getCalendarDayCell(tomorrow);

			await expect(
				dayCell.getByText(taskTitles[3], {exact: true})
			).toBeHidden();
			await expect(
				dayCell.getByText(taskTitles[4], {exact: true})
			).toBeHidden();

			await expect(calendarView.moreLinkButton).toBeVisible();

			await test.step('Check that the custom popover opens', async () => {
				await clickAndExpectToBeVisible({
					target: calendarView.moreLinkPopover,
					trigger: calendarView.moreLinkButton,
				});
			});

			await test.step('Check that the default FullCalendar popover does not open', async () => {
				await expect(page.locator('.fc-popover')).toBeHidden();
			});

			await expect(
				calendarView.moreLinkPopover.getByText(taskTitles[3], {
					exact: true,
				})
			).toBeVisible();
			await expect(
				calendarView.moreLinkPopover.getByText(taskTitles[4], {
					exact: true,
				})
			).toBeVisible();
		});

		await test.step('Clicking a task in the more popover opens its view page', async () => {
			await calendarView.moreLinkPopover
				.getByText(taskTitles[3], {exact: true})
				.click();

			await expect(page).toHaveURL(/\/e\/task\//);

			await expect(
				page.getByText(taskTitles[3], {exact: true})
			).toBeVisible();

			await page.goBack();

			await expect(calendarView.title).toBeVisible();
		});

		await test.step('The unscheduled tasks button shows the count', async () => {
			await expect(calendarView.unscheduledTasksButton).toBeVisible();

			await expect(calendarView.unscheduledTasksButton).toContainText(
				/\d+ Tasks? With No Due Date/
			);
		});

		await test.step('Opening the panel lists every unscheduled task', async () => {
			await clickAndExpectToBeVisible({
				target: calendarView.unscheduledTasksPanel,
				trigger: calendarView.unscheduledTasksButton,
			});

			for (const taskName of [...taskNames, unscheduledTaskTitle]) {
				await expect(
					calendarView.unscheduledTasksPanel.getByText(taskName, {
						exact: true,
					})
				).toBeVisible();
			}
		});

		await test.step('Switching to another view hides the panel', async () => {
			await tasksPage.viewSelectorButton.click();

			await tasksPage.dropdownTableViewButton.click();

			await expect(calendarView.unscheduledTasksPanel).toBeHidden();
		});
	}
);

test(
	'Calendar view switches between day, week, and month views',
	{tag: ['@LPD-69885', '@LPD-94174']},
	async ({page, projectPage, projectsPage, tasksPage}) => {
		const {calendarView} = tasksPage;

		await test.step('View the project and open its calendar view', async () => {
			await projectsPage.goto();

			await projectsPage.getProject(project.title).click();

			await projectPage.tasksTab.click();

			await tasksPage.tableViewButton.click();

			await calendarView.viewOption.click();

			await expect(calendarView.title).toBeVisible();
		});

		// The FDS view selector keeps focus after selecting Calendar and its
		// tooltip overlaps the view switcher, so blur it before clicking.

		await page.evaluate(() =>
			(document.activeElement as HTMLElement)?.blur()
		);

		await test.step('Switch to the week view', async () => {
			await calendarView.weekViewButton.click();

			await expect(page.locator('.fc-dayGridWeek-view')).toBeVisible();

			await expect(calendarView.weekViewButton).toHaveAttribute(
				'aria-pressed',
				'true'
			);
		});

		await test.step('Switch to the day view', async () => {
			await calendarView.dayViewButton.click();

			await expect(page.locator('.fc-dayGridDay-view')).toBeVisible();

			await expect(calendarView.dayViewButton).toHaveAttribute(
				'aria-pressed',
				'true'
			);
		});

		await test.step('Switch back to the month view', async () => {
			await calendarView.monthViewButton.click();

			await expect(page.locator('.fc-dayGridMonth-view')).toBeVisible();

			await expect(calendarView.monthViewButton).toHaveAttribute(
				'aria-pressed',
				'true'
			);
		});
	}
);

test(
	'Calendar view updates a task due date from the kebab menu',
	{tag: ['@LPD-69885', '@LPD-98671']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const taskTitle = getRandomString();

		const {calendarView} = tasksPage;

		const scheduledDate = new Date();

		scheduledDate.setDate(15);

		const rescheduledDate = new Date();

		rescheduledDate.setDate(20);

		const sourceCell = tasksPage.getCalendarDayCell(scheduledDate);
		const targetCell = tasksPage.getCalendarDayCell(rescheduledDate);

		await test.step('Create a task with a due date', async () => {
			await apiHelpers.objectEntry.postObjectEntry(
				{
					dueDate: `${toDateString(scheduledDate)}T00:00:00Z`,
					r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
					title: taskTitle,
				},
				cmpTask,
				project.scopeKey
			);
		});

		await test.step('View the project and open its calendar view', async () => {
			await projectsPage.goto();

			await projectsPage.getProject(project.title).click();

			await projectPage.tasksTab.click();

			await tasksPage.tableViewButton.click();

			await calendarView.viewOption.click();

			await expect(calendarView.title).toBeVisible();
		});

		const locale = await page.evaluate(() =>
			Liferay.ThemeDisplay.getBCP47LanguageId()
		);

		const toPickerString = (date: Date) =>
			date.toLocaleDateString(locale, {
				day: '2-digit',
				month: '2-digit',
				year: 'numeric',
			});

		await test.step('Open the Update Due Date modal from the task kebab', async () => {
			await sourceCell.getByText(taskTitle, {exact: true}).hover();

			await sourceCell.getByLabel('Actions').click();

			await page.getByRole('menuitem', {name: 'Update Due Date'}).click();

			await expect(tasksPage.updateDueDateDialog).toBeVisible();
		});

		await test.step('The modal is pre-filled with the current due date', async () => {
			await expect(page.getByPlaceholder('MM/DD/YYYY')).toHaveValue(
				toPickerString(scheduledDate)
			);
		});

		await test.step('Updating the date moves the task to the new day', async () => {
			await page
				.getByPlaceholder('MM/DD/YYYY')
				.fill(toPickerString(rescheduledDate));

			await tasksPage.updateDueDateDialog
				.getByRole('button', {exact: true, name: 'Update'})
				.click();

			await waitForAlert(
				page,
				`${taskTitle} due date was successfully updated.`
			);

			await expect(
				targetCell.getByText(taskTitle, {exact: true})
			).toBeVisible();

			await expect(
				sourceCell.getByText(taskTitle, {exact: true})
			).toBeHidden();
		});

		await test.step('Reopen the Update Due Date modal from the rescheduled task', async () => {
			await targetCell.getByText(taskTitle, {exact: true}).hover();

			await targetCell.getByLabel('Actions').click();

			await page.getByRole('menuitem', {name: 'Update Due Date'}).click();

			await expect(tasksPage.updateDueDateDialog).toBeVisible();
		});

		await test.step('Clearing the date moves the task to the unscheduled panel', async () => {
			await page.getByPlaceholder('MM/DD/YYYY').clear();

			await tasksPage.updateDueDateDialog
				.getByRole('button', {exact: true, name: 'Update'})
				.click();

			await waitForAlert(
				page,
				`${taskTitle} due date was successfully updated.`
			);

			await expect(
				targetCell.getByText(taskTitle, {exact: true})
			).toBeHidden();

			await clickAndExpectToBeVisible({
				target: calendarView.unscheduledTasksPanel,
				trigger: calendarView.unscheduledTasksButton,
			});

			await expect(
				calendarView.unscheduledTasksPanel.getByText(taskTitle, {
					exact: true,
				})
			).toBeVisible();
		});
	}
);

test(
	'Day view disables task dragging but still accepts drops',
	{tag: ['@LPD-69885', '@LPD-94176']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const {calendarView} = tasksPage;

		const todayDate = toDateString(new Date());

		const scheduledTaskTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				dueDate: `${todayDate}T00:00:00Z`,
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: scheduledTaskTitle,
			},
			cmpTask,
			project.scopeKey
		);

		await tasksPage.openProjectDayView(
			projectsPage,
			projectPage,
			project.title
		);

		const dayCell = page.locator(
			`.fc-daygrid-day[data-date="${todayDate}"]`
		);

		await test.step('The scheduled task is not draggable', async () => {
			await expect(
				dayCell.getByText(scheduledTaskTitle, {exact: true})
			).toBeVisible();

			await expect(page.locator('.fc-event-draggable')).toHaveCount(0);
		});

		await test.step('An unscheduled task can still be dropped onto the day', async () => {
			await clickAndExpectToBeVisible({
				target: calendarView.unscheduledTasksPanel,
				trigger: calendarView.unscheduledTasksButton,
			});

			await tasksPage.dragCalendarItemToDay(
				calendarView.unscheduledTasksPanel.getByText(taskNames[0], {
					exact: true,
				}),
				dayCell
			);

			await waitForAlert(
				page,
				`${taskNames[0]} due date was successfully updated.`
			);

			await expect(
				dayCell.getByText(taskNames[0], {exact: true})
			).toBeVisible();
		});
	}
);

test(
	'Day view navigates to the previous day, next day, and today',
	{tag: ['@LPD-69885', '@LPD-94175']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const {calendarView} = tasksPage;

		const todayDate = toDateString(new Date());

		const taskTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				dueDate: `${todayDate}T00:00:00Z`,
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: taskTitle,
			},
			cmpTask,
			project.scopeKey
		);

		await tasksPage.openProjectDayView(
			projectsPage,
			projectPage,
			project.title
		);

		const todayTask = page
			.locator(`[data-date="${todayDate}"]`)
			.getByText(taskTitle, {exact: true});

		await expect(todayTask).toBeVisible();

		await calendarView.nextDayButton.click();

		await expect(todayTask).toBeHidden();

		await calendarView.previousDayButton.click();

		await expect(todayTask).toBeVisible();

		await calendarView.nextDayButton.click();

		await expect(todayTask).toBeHidden();

		await calendarView.todayButton.click();

		await expect(todayTask).toBeVisible();
	}
);

test(
	'Day view shows a task on its due date with the expanded card',
	{tag: ['@LPD-69885', '@LPD-94175']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const todayDate = toDateString(new Date());

		const taskTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				dueDate: `${todayDate}T00:00:00Z`,
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: taskTitle,
			},
			cmpTask,
			project.scopeKey
		);

		await tasksPage.openProjectDayView(
			projectsPage,
			projectPage,
			project.title
		);

		const todayCell = page.locator(`[data-date="${todayDate}"]`);

		await expect(
			todayCell.getByText(taskTitle, {exact: true})
		).toBeVisible();

		await expect(
			todayCell.getByText('Not Started', {exact: true}).first()
		).toBeVisible();
	}
);

test(
	'Ensure that the "All Tasks" tab disables highlighted bulk actions and hides assign-to when project and workflow tasks are selected together',
	{tag: ['@LPD-88846']},
	async ({apiHelpers, assignWorkflowToAssetType, page, tasksPage}) => {
		await assignWorkflowToAssetType('Single Approver', 'Blog');

		const blogTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
				title: blogTitle,
			},
			'cms/blogs',
			'Default'
		);

		await tasksPage.goto();

		await tasksPage.allTasksTab.click();

		await tasksPage.getItemCheckbox(taskNames[0]).check();

		await tasksPage.getItemCheckbox(blogTitle).check();

		await expect(
			page.getByRole('button', {name: 'Update Due Date'})
		).toBeDisabled();
		await expect(
			page.getByRole('button', {name: 'Assign to...'})
		).toBeHidden();
		await expect(
			page.getByRole('button', {name: 'Update State'})
		).toBeDisabled();
		await expect(page.getByRole('button', {name: 'Delete'})).toBeDisabled();
	}
);

test(
	'Kanban view can drag tasks to update their state as a project manager',
	{tag: ['@LPD-112742']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const defaultSpace =
			await apiHelpers.headlessAssetLibrary.createSpace();

		const user = await addSpaceUser(
			apiHelpers,
			project.systemProperties.scope.externalReferenceCode,
			'Project Manager'
		);

		await apiHelpers.headlessAssetLibrary.putAssetLibraryUserAccount(
			defaultSpace.externalReferenceCode,
			user.externalReferenceCode
		);

		await performUserSwitch(page, user.alternateName);

		await test.step('View the project and open its kanban view', async () => {
			await projectsPage.goto();

			await projectsPage.getProject(project.title).click();

			await projectPage.tasksTab.click();

			await tasksPage.tableViewButton.click();

			await tasksPage.kanbanView.viewOption.click();

			await expect(
				tasksPage
					.getKanbanColumn('Not Started')
					.getByText(taskNames[0], {exact: true})
			).toBeVisible();
		});

		await test.step('Dragging the task to In Progress updates its state', async () => {
			await dragAndDropElement({
				dragTarget: tasksPage
					.getKanbanColumn('Not Started')
					.getByText(taskNames[0], {exact: true}),
				dropTarget: tasksPage.getKanbanColumn('In Progress'),
			});

			await waitForAlert(page, 'State was successfully updated.');

			await expect(
				tasksPage
					.getKanbanColumn('In Progress')
					.getByText(taskNames[0], {exact: true})
			).toBeVisible();
		});

		await performUserSwitch(page, 'test');
	}
);

test(
	'Table view updates a task due date from the kebab menu',
	{tag: ['@LPD-69885', '@LPD-98671']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const taskTitle = getRandomString();

		const scheduledDate = new Date();

		scheduledDate.setDate(15);

		const rescheduledDate = new Date();

		rescheduledDate.setDate(20);

		await test.step('Create a task with a due date', async () => {
			await apiHelpers.objectEntry.postObjectEntry(
				{
					dueDate: `${toDateString(scheduledDate)}T00:00:00Z`,
					r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
					title: taskTitle,
				},
				cmpTask,
				project.scopeKey
			);
		});

		await test.step('View the project and open its task table', async () => {
			await projectsPage.goto();

			await projectsPage.getProject(project.title).click();

			await projectPage.tasksTab.click();

			await expect(tasksPage.getItem(taskTitle)).toBeVisible();
		});

		const locale = await page.evaluate(() =>
			Liferay.ThemeDisplay.getBCP47LanguageId()
		);

		const toPickerString = (date: Date) =>
			date.toLocaleDateString(locale, {
				day: '2-digit',
				month: '2-digit',
				year: 'numeric',
			});

		const toDisplayString = (date: Date) =>
			date.toLocaleDateString(locale, {
				day: 'numeric',
				month: 'short',
				year: 'numeric',
			});

		await test.step('Open the Update Due Date modal from the row kebab', async () => {
			await tasksPage.execItemAction({
				action: 'Update Due Date',
				filter: taskTitle,
			});

			await expect(tasksPage.updateDueDateDialog).toBeVisible();
		});

		await test.step('The modal is pre-filled with the current due date', async () => {
			await expect(page.getByPlaceholder('MM/DD/YYYY')).toHaveValue(
				toPickerString(scheduledDate)
			);
		});

		await test.step('Updating the date shows the new due date on the row', async () => {
			await page
				.getByPlaceholder('MM/DD/YYYY')
				.fill(toPickerString(rescheduledDate));

			await tasksPage.updateDueDateDialog
				.getByRole('button', {exact: true, name: 'Update'})
				.click();

			await waitForAlert(
				page,
				`${taskTitle} due date was successfully updated.`
			);

			await expect(
				tasksPage
					.getItem(taskTitle)
					.getByText(toDisplayString(rescheduledDate))
			).toBeVisible();
		});

		await test.step('Clearing the date removes the due date from the row', async () => {
			await tasksPage.execItemAction({
				action: 'Update Due Date',
				filter: taskTitle,
			});

			await page.getByPlaceholder('MM/DD/YYYY').clear();

			await tasksPage.updateDueDateDialog
				.getByRole('button', {exact: true, name: 'Update'})
				.click();

			await waitForAlert(
				page,
				`${taskTitle} due date was successfully updated.`
			);

			await expect(
				tasksPage
					.getItem(taskTitle)
					.getByText(toDisplayString(rescheduledDate))
			).toBeHidden();
		});
	}
);

test(
	'Verify task visibility across Global Tasks tabs based on user permission',
	{tag: ['@LPD-88846']},
	async ({apiHelpers, assignWorkflowToAssetType, page, tasksPage}) => {
		await assignWorkflowToAssetType('Single Approver', 'Blog');

		const spaces =
			await apiHelpers.headlessAssetLibrary.getAssetLibrariesPage();

		const defaultSpace = spaces.find((space) => space.name === 'Default');

		const user = await addSpaceUser(
			apiHelpers,
			defaultSpace.externalReferenceCode,
			'Asset Library Administrator'
		);

		await apiHelpers.headlessAssetLibrary.putAssetLibraryUserAccount(
			project.systemProperties.scope.externalReferenceCode,
			user.externalReferenceCode
		);

		await apiHelpers.headlessAssetLibrary.putAssetLibraryUserAccountRoles(
			project.systemProperties.scope.externalReferenceCode,
			user.externalReferenceCode,
			['Asset Library Administrator']
		);

		const assignedBlogTitle = getRandomString();
		const unassignedBlogTitle = getRandomString();

		await test.step('Create two CMS Blog entries; both generate KaleoTaskInstanceTokens', async () => {
			await apiHelpers.objectEntry.postObjectEntry(
				{
					objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
					title: assignedBlogTitle,
				},
				'cms/blogs',
				'Default'
			);

			await apiHelpers.objectEntry.postObjectEntry(
				{
					objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
					title: unassignedBlogTitle,
				},
				'cms/blogs',
				'Default'
			);
		});

		await test.step('Assign a workflow tasks to admin user', async () => {
			await tasksPage.goto();

			await tasksPage
				.getItem(assignedBlogTitle)
				.getByRole('button')
				.click();

			await page.getByRole('menuitem', {name: 'Assign to Me'}).click();

			await tasksPage.saveButton.click();

			await page.reload();
		});

		await test.step('Admin sees tasks separated by tab regardless of assignment', async () => {
			await tasksPage.goto();

			await tasksPage.allTasksTab.click();

			await expect(tasksPage.getItem(taskNames[0])).toBeVisible();
			await expect(tasksPage.getItem(assignedBlogTitle)).toBeVisible();
			await expect(tasksPage.getItem(unassignedBlogTitle)).toBeVisible();

			await tasksPage.projectTasksTab.click();

			await expect(tasksPage.getItem(taskNames[0])).toBeVisible();
			await expect(tasksPage.getItem(assignedBlogTitle)).toBeHidden();
			await expect(tasksPage.getItem(unassignedBlogTitle)).toBeHidden();

			await tasksPage.workflowTasksTab.click();

			await expect(tasksPage.getItem(taskNames[0])).toBeHidden();
			await expect(tasksPage.getItem(assignedBlogTitle)).toBeVisible();
			await expect(tasksPage.getItem(unassignedBlogTitle)).toBeVisible();
		});

		await test.step('Space admin sees tasks separated by tab based on assignment', async () => {
			await performUserSwitch(page, user.alternateName);

			await tasksPage.goto();

			await tasksPage.allTasksTab.click();

			await expect(tasksPage.getItem(taskNames[0])).toBeVisible();
			await expect(tasksPage.getItem(assignedBlogTitle)).toBeHidden();
			await expect(tasksPage.getItem(unassignedBlogTitle)).toBeVisible();

			await tasksPage.projectTasksTab.click();

			await expect(tasksPage.getItem(taskNames[0])).toBeVisible();
			await expect(tasksPage.getItem(assignedBlogTitle)).toBeHidden();
			await expect(tasksPage.getItem(unassignedBlogTitle)).toBeHidden();

			await tasksPage.workflowTasksTab.click();

			await expect(tasksPage.getItem(taskNames[0])).toBeHidden();
			await expect(tasksPage.getItem(assignedBlogTitle)).toBeHidden();
			await expect(tasksPage.getItem(unassignedBlogTitle)).toBeVisible();
		});

		await performUserSwitch(page, 'test');
	}
);

test(
	'View selector is visible only on Project Tasks tab',
	{tag: ['@LPD-88846']},
	async ({apiHelpers, assignWorkflowToAssetType, tasksPage}) => {
		await assignWorkflowToAssetType('Single Approver', 'Blog');

		const blogTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				objectEntryFolderExternalReferenceCode: 'L_CONTENTS',
				title: blogTitle,
			},
			'cms/blogs',
			'Default'
		);

		await tasksPage.goto();

		await tasksPage.allTasksTab.click();

		await expect(tasksPage.viewSelectorButton).toBeHidden();

		await tasksPage.projectTasksTab.click();

		await expect(tasksPage.viewSelectorButton).toBeVisible();

		await tasksPage.workflowTasksTab.click();

		await expect(tasksPage.viewSelectorButton).toBeHidden();
	}
);

test(
	'Week view can drag tasks to update their due dates',
	{tag: ['@LPD-69885', '@LPD-94176']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const todayDate = toDateString(new Date());

		const taskTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				dueDate: `${todayDate}T00:00:00Z`,
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: taskTitle,
			},
			cmpTask,
			project.scopeKey
		);

		await tasksPage.openProjectWeekView(
			projectsPage,
			projectPage,
			project.title
		);

		const sourceCell = page.locator(
			`.fc-daygrid-day[data-date="${todayDate}"]`
		);

		// Reschedule to another day in the visible week, resolved from the DOM
		// so the test does not depend on the locale's first day of week.

		const targetDate = await page
			.locator('.fc-daygrid-day[data-date]')
			.evaluateAll(
				(cells, today) =>
					cells
						.map((cell) => cell.dataset.date)
						.find((date) => date && date !== today) ?? '',
				todayDate
			);

		const targetCell = page.locator(
			`.fc-daygrid-day[data-date="${targetDate}"]`
		);

		await tasksPage.dragCalendarItemToDay(
			sourceCell.getByText(taskTitle, {exact: true}),
			targetCell
		);

		await waitForAlert(
			page,
			`${taskTitle} due date was successfully updated.`
		);

		await expect(
			targetCell.getByText(taskTitle, {exact: true})
		).toBeVisible();

		await expect(
			sourceCell.getByText(taskTitle, {exact: true})
		).toBeHidden();
	}
);

test(
	'Week view navigates to the previous week, next week, and today',
	{tag: ['@LPD-69885', '@LPD-94174']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const {calendarView} = tasksPage;

		const todayDate = toDateString(new Date());

		const taskTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				dueDate: `${todayDate}T00:00:00Z`,
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: taskTitle,
			},
			cmpTask,
			project.scopeKey
		);

		await tasksPage.openProjectWeekView(
			projectsPage,
			projectPage,
			project.title
		);

		const todayTask = page
			.locator(`[data-date="${todayDate}"]`)
			.getByText(taskTitle, {exact: true});

		await expect(todayTask).toBeVisible();

		await calendarView.nextWeekButton.click();

		await expect(todayTask).toBeHidden();

		await calendarView.previousWeekButton.click();

		await expect(todayTask).toBeVisible();

		await calendarView.nextWeekButton.click();

		await expect(todayTask).toBeHidden();

		await calendarView.todayButton.click();

		await expect(todayTask).toBeVisible();
	}
);

test(
	'Week view schedules and unschedules a task',
	{tag: ['@LPD-69885', '@LPD-94174']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const {calendarView} = tasksPage;

		const todayDate = toDateString(new Date());

		const taskTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: taskTitle,
			},
			cmpTask,
			project.scopeKey
		);

		await tasksPage.openProjectWeekView(
			projectsPage,
			projectPage,
			project.title
		);

		const todayCell = page.locator(`[data-date="${todayDate}"]`);

		const unscheduledEntry = calendarView.unscheduledTasksPanel.getByText(
			taskTitle,
			{exact: true}
		);

		await test.step('Scheduling a task moves it onto its day', async () => {
			await calendarView.unscheduledTasksButton.click();

			await page
				.locator('[data-testid="calendarUnscheduledTasksSearch"]')
				.fill(taskTitle);

			await page
				.getByRole('button', {exact: true, name: 'Actions'})
				.click();

			await page.getByRole('menuitem', {name: 'Edit'}).click();

			await page.getByTestId('date-button').click();

			await page
				.getByRole('button', {name: 'Select Current Date'})
				.click();

			await page.keyboard.press('Escape');

			await tasksPage.saveButton.click();

			await waitForAlert(
				page,
				`Success:${taskTitle} was updated successfully.`
			);

			await projectPage.tasksTab.click();

			await tasksPage.tableViewButton.click();

			await calendarView.viewOption.click();

			await tasksPage.switchToWeekView();

			await expect(
				todayCell.getByText(taskTitle, {exact: true})
			).toBeVisible();

			await clickAndExpectToBeVisible({
				target: calendarView.unscheduledTasksPanel,
				trigger: calendarView.unscheduledTasksButton,
			});

			await expect(unscheduledEntry).toBeHidden();

			await calendarView.unscheduledTasksButton.click();

			await expect(calendarView.unscheduledTasksPanel).toBeHidden();
		});

		await test.step('Clearing the due date returns the task to the panel', async () => {
			await page.getByRole('button', {name: taskTitle}).hover();

			await page
				.getByRole('button', {exact: true, name: 'Actions'})
				.click();

			await page.getByRole('menuitem', {name: 'Edit'}).click();

			await page.getByRole('textbox', {name: 'Due Date'}).clear();

			await tasksPage.saveButton.click();

			await waitForAlert(
				page,
				`Success:${taskTitle} was updated successfully.`
			);

			await projectPage.tasksTab.click();

			await tasksPage.tableViewButton.click();

			await calendarView.viewOption.click();

			await tasksPage.switchToWeekView();

			await clickAndExpectToBeVisible({
				target: calendarView.unscheduledTasksPanel,
				trigger: calendarView.unscheduledTasksButton,
			});

			await expect(unscheduledEntry).toBeVisible();
		});
	}
);

test(
	'Week view shows a task on its due date with the expanded card',
	{tag: ['@LPD-69885', '@LPD-94174']},
	async ({apiHelpers, page, projectPage, projectsPage, tasksPage}) => {
		const todayDate = toDateString(new Date());

		const taskTitle = getRandomString();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				dueDate: `${todayDate}T00:00:00Z`,
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: taskTitle,
			},
			cmpTask,
			project.scopeKey
		);

		await tasksPage.openProjectWeekView(
			projectsPage,
			projectPage,
			project.title
		);

		const todayCell = page.locator(`[data-date="${todayDate}"]`);

		await expect(
			todayCell.getByText(taskTitle, {exact: true})
		).toBeVisible();

		await expect(
			todayCell.getByText('Not Started', {exact: true}).first()
		).toBeVisible();
	}
);

test(
	'Week view shows seven day columns',
	{tag: ['@LPD-69885', '@LPD-94174']},
	async ({page, projectPage, projectsPage, tasksPage}) => {
		await tasksPage.openProjectWeekView(
			projectsPage,
			projectPage,
			project.title
		);

		await expect(page.locator('.fc-daygrid-day')).toHaveCount(7);
	}
);

governanceDashboardTest(
	'Opens the workflow tasks of the selected space from the Overdue Tasks View All of the Governance dashboard',
	{tag: ['@LPD-109713']},
	async ({apiHelpers, page, tasksPage}) => {
		const overdueTitle = getRandomString();
		const otherSpaceOverdueTitle = getRandomString();

		const space = await addSpaceWithOverdueWorkflowTask(
			apiHelpers,
			overdueTitle
		);

		await addSpaceWithOverdueWorkflowTask(
			apiHelpers,
			otherSpaceOverdueTitle
		);

		await page.clock.install({time: Date.now() + 2 * 60 * 1000});

		await test.step('Open the overdue tasks of the space in the Governance dashboard', async () => {
			const overdueTasksCard = page.getByRole('button', {
				name: /^Overdue Tasks/,
			});

			await expect(async () => {
				await page.goto('/web/cms/dashboard');

				const searchInput = page.getByRole('textbox', {name: 'Search'});

				await page
					.getByRole('combobox', {name: 'Filter by Spaces'})
					.click();

				await searchInput.fill(space.name);

				await page.getByRole('option', {name: space.name}).click();

				await expect(overdueTasksCard).toContainText(
					'100% of 1 Workflow Tasks'
				);
			}).toPass();

			await overdueTasksCard.click();

			await page
				.getByRole('link', {name: 'View All Overdue Tasks'})
				.click();
		});

		await test.step('Show the overdue workflow tasks of the space', async () => {
			await expect(tasksPage.workflowTasksTab).toHaveAttribute(
				'aria-selected',
				'true'
			);

			for (const name of [
				`Space: ${space.name}`,
				'Status: Pending',
				/^Due Date: To /,
			]) {
				await expect(
					page.getByRole('tabpanel').getByRole('button', {name})
				).toBeVisible();
			}

			await expect(tasksPage.getItem(overdueTitle)).toBeVisible();
			await expect(
				tasksPage.getItem(otherSpaceOverdueTitle)
			).toBeHidden();
		});
	}
);

test(
	'Lists the workflow and CMP tasks assigned to the user in My Tasks of Home and opens them from View All',
	{tag: ['@LPD-116311', '@LPD-122790']},
	async ({apiHelpers, homePage, page, tasksPage}) => {
		const myCMPTaskTitle = getRandomString();
		const myWorkflowTaskTitle = getRandomString();
		const roleWorkflowTaskTitle = getRandomString();

		const userAccount =
			await apiHelpers.headlessAdminUser.getMyUserAccount();

		await apiHelpers.objectEntry.postObjectEntry(
			{
				assignTo: {
					externalReferenceCode: userAccount.externalReferenceCode,
					type: 'User',
				},
				r_cmpProjectToCMPTasks_c_cmpProjectId: project.id,
				title: myCMPTaskTitle,
			},
			cmpTask,
			project.scopeKey
		);

		const {space} = await addSpaceWithWorkflowTaskAssignedToMe(
			apiHelpers,
			myWorkflowTaskTitle
		);

		await addBasicWebContent(apiHelpers, space.name, roleWorkflowTaskTitle);

		await homePage.goto();

		await test.step('List the workflow and CMP tasks assigned to the user', async () => {
			const myTasksSection = page
				.locator('div.container-fluid-max')
				.filter({
					has: page.getByRole('heading', {
						exact: true,
						name: 'My Tasks',
					}),
				});

			await expect(
				myTasksSection
					.getByRole('row')
					.filter({hasText: myCMPTaskTitle})
			).toContainText(`${myCMPTaskTitle} in ${project.title}`);
			await expect(
				myTasksSection.getByRole('link', {name: myWorkflowTaskTitle})
			).toBeVisible();

			for (const title of [roleWorkflowTaskTitle, taskNames[0]]) {
				await expect(myTasksSection.getByText(title)).toBeHidden();
			}
		});

		await test.step('Open all the tasks assigned to the user from View All', async () => {
			await page.getByRole('link', {name: 'View All My Tasks'}).click();

			await expect(tasksPage.allTasksTab).toHaveAttribute(
				'aria-selected',
				'true'
			);

			await expect(
				page
					.getByRole('tabpanel')
					.getByRole('button', {name: /^Assignee: /})
			).toBeVisible();

			for (const title of [myCMPTaskTitle, myWorkflowTaskTitle]) {
				await expect(tasksPage.getItem(title)).toBeVisible();
			}

			for (const title of [roleWorkflowTaskTitle, taskNames[0]]) {
				await expect(tasksPage.getItem(title)).toBeHidden();
			}
		});
	}
);

test(
	'Filters all the tasks by space',
	{tag: ['@LPD-109713']},
	async ({apiHelpers, page, tasksPage}) => {
		const overdueTitle = getRandomString();
		const otherSpaceOverdueTitle = getRandomString();

		const space = await addSpaceWithOverdueWorkflowTask(
			apiHelpers,
			overdueTitle
		);

		await addSpaceWithOverdueWorkflowTask(
			apiHelpers,
			otherSpaceOverdueTitle
		);

		await tasksPage.goto();

		await tasksPage.allTasksTab.click();

		const itemsPerPageButton = page
			.getByRole('tabpanel')
			.getByLabel('Items Per Page');

		await itemsPerPageButton.click();

		await page.getByRole('option', {exact: true, name: '60 Items'}).click();

		await expect(tasksPage.getItem(overdueTitle)).toBeVisible();
		await expect(tasksPage.getItem(otherSpaceOverdueTitle)).toBeVisible();

		await applyFDSSelectionFilter(page, {
			filter: 'Space',
			value: space.name,
		});

		await expect(tasksPage.getItem(overdueTitle)).toBeVisible();
		await expect(tasksPage.getItem(otherSpaceOverdueTitle)).toBeHidden();
		await expect(tasksPage.getItem(taskNames[0])).toBeHidden();
	}
);

test(
	'Filters the workflow tasks with the Overdue card',
	{tag: ['@LPD-120628']},
	async ({apiHelpers, page, tasksPage}) => {
		const dueLaterTitle = getRandomString();
		const overdueTitle = getRandomString();

		const {workflowTask} = await addSpaceWithWorkflowTaskAssignedToMe(
			apiHelpers,
			dueLaterTitle
		);

		await apiHelpers.headlessAdminWorkflow.postWorkflowTaskUpdateDueDate(
			workflowTask.id,
			new Date(Date.now() + 60 * 60 * 1000)
		);

		await addSpaceWithOverdueWorkflowTask(apiHelpers, overdueTitle);

		await page.clock.install({time: Date.now() + 2 * 60 * 1000});

		await tasksPage.goto();

		await tasksPage.workflowTasksTab.click();

		await expect(tasksPage.getItem(dueLaterTitle)).toBeVisible();
		await expect(tasksPage.getItem(overdueTitle)).toBeVisible();

		const overdueCard = page
			.getByRole('tabpanel')
			.getByRole('button', {name: /^\d+\s*Overdue$/});

		await overdueCard.click();

		await expect(overdueCard).toHaveAttribute('aria-pressed', 'true');

		await expect(tasksPage.getItem(dueLaterTitle)).toBeHidden();
		await expect(tasksPage.getItem(overdueTitle)).toBeVisible();
	}
);
