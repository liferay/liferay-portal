/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

// eslint-disable-next-line @liferay/portal/no-cross-module-deep-import
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';

import TasksTabs from '../../../../src/main/resources/META-INF/resources/js/main_view/tasks/TasksTabs';

function getTab(label: string) {
	return screen.getByRole('tab', {name: label});
}

function renderTasksTabs() {
	document.body.innerHTML = `
		<div aria-labelledby="cmsAllTasksPanelTab" hidden id="cmsAllTasksPanel" role="tabpanel">All tasks content</div>
		<div aria-labelledby="cmsProjectTasksPanelTab" hidden id="cmsProjectTasksPanel" role="tabpanel">Project tasks content</div>
		<div aria-labelledby="cmsWorkflowTasksPanelTab" hidden id="cmsWorkflowTasksPanel" role="tabpanel">Workflow tasks content</div>
	`;

	return render(<TasksTabs />);
}

describe('TasksTabs', () => {
	afterEach(() => {
		jest.restoreAllMocks();

		window.history.pushState({}, '', '/');
		window.sessionStorage.clear();
	});

	it('shows the first tab by default', () => {
		renderTasksTabs();

		expect(getTab('all-tasks')).toHaveAttribute('aria-selected', 'true');
		expect(screen.getByText('All tasks content')).toBeVisible();
		expect(screen.getByText('Project tasks content')).not.toBeVisible();
		expect(screen.getByText('Workflow tasks content')).not.toBeVisible();
	});

	it('links each tab to its panel', () => {
		renderTasksTabs();

		expect(getTab('all-tasks')).toHaveAttribute(
			'aria-controls',
			'cmsAllTasksPanel'
		);
		expect(getTab('project-tasks')).toHaveAttribute(
			'aria-controls',
			'cmsProjectTasksPanel'
		);
		expect(getTab('workflow-tasks')).toHaveAttribute(
			'aria-controls',
			'cmsWorkflowTasksPanel'
		);
	});

	it('restores the tab whose FDS config is in the URL', () => {
		window.history.pushState(
			{},
			'',
			'/?com.liferay.content.marketing.platform.web-workflow-tasks_fdsConfig=(q:x)'
		);

		renderTasksTabs();

		expect(getTab('workflow-tasks')).toHaveAttribute(
			'aria-selected',
			'true'
		);
		expect(screen.getByText('Workflow tasks content')).toBeVisible();
	});

	it('shows the clicked tab over the one restored from the URL', async () => {
		window.history.pushState(
			{},
			'',
			'/?com.liferay.content.marketing.platform.web-workflow-tasks_fdsConfig=(q:x)'
		);

		renderTasksTabs();

		await userEvent.click(getTab('all-tasks'));

		expect(getTab('all-tasks')).toHaveAttribute('aria-selected', 'true');
		expect(getTab('workflow-tasks')).toHaveAttribute(
			'aria-selected',
			'false'
		);
		expect(screen.getByText('All tasks content')).toBeVisible();
		expect(screen.getByText('Workflow tasks content')).not.toBeVisible();
	});

	it('shows the clicked tab and refreshes its FDS', async () => {
		const fire = jest.spyOn(Liferay, 'fire');

		renderTasksTabs();

		await userEvent.click(getTab('project-tasks'));

		expect(getTab('project-tasks')).toHaveAttribute(
			'aria-selected',
			'true'
		);
		expect(getTab('all-tasks')).toHaveAttribute('aria-selected', 'false');
		expect(screen.getByText('Project tasks content')).toBeVisible();
		expect(screen.getByText('All tasks content')).not.toBeVisible();
		expect(fire).toHaveBeenCalledWith('fds-update-display', {
			id: 'com.liferay.content.marketing.platform.web-project-tasks',
		});
	});

	it('keeps the selected tab when the page is rendered again', async () => {
		const {unmount} = renderTasksTabs();

		await userEvent.click(getTab('workflow-tasks'));

		unmount();

		renderTasksTabs();

		expect(getTab('workflow-tasks')).toHaveAttribute(
			'aria-selected',
			'true'
		);
		expect(screen.getByText('Workflow tasks content')).toBeVisible();
	});

	it('has no accessibility violations', async () => {
		const {container} = renderTasksTabs();

		await checkAccessibility({bestPractices: true, context: container});
	});
});
