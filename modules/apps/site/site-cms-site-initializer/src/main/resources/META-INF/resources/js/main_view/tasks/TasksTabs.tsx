/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayTabs from '@clayui/tabs';
import {FDS_EVENT, getConfigParamName} from '@liferay/frontend-data-set-web';
import {useSessionState} from 'frontend-js-components-web';
import React, {useEffect, useState} from 'react';

const TABS = [
	{
		fdsId: 'com.liferay.content.marketing.platform.web-all-tasks',
		label: Liferay.Language.get('all-tasks'),
		panelId: 'cmsAllTasksPanel',
	},
	{
		fdsId: 'com.liferay.content.marketing.platform.web-project-tasks',
		label: Liferay.Language.get('project-tasks'),
		panelId: 'cmsProjectTasksPanel',
	},
	{
		fdsId: 'com.liferay.content.marketing.platform.web-workflow-tasks',
		label: Liferay.Language.get('workflow-tasks'),
		panelId: 'cmsWorkflowTasksPanel',
	},
];

function getPanelIdFromURL(): string | null {
	const searchParams = new URLSearchParams(window.location.search);

	const tab = TABS.find(({fdsId}) =>
		searchParams.has(getConfigParamName(fdsId))
	);

	return tab ? tab.panelId : null;
}

export default function TasksTabs() {
	const [sessionPanelId, setSessionPanelId] = useSessionState<string>(
		'cmsTasksSelectedTab',
		TABS[0].panelId
	);

	const [urlPanelId, setURLPanelId] = useState(getPanelIdFromURL);

	const selectedPanelId = urlPanelId ?? sessionPanelId;

	const activeIndex = Math.max(
		0,
		TABS.findIndex(({panelId}) => panelId === selectedPanelId)
	);

	const selectedTab = TABS[activeIndex];

	useEffect(() => {
		for (const {panelId} of TABS) {
			document
				.getElementById(panelId)
				?.toggleAttribute('hidden', panelId !== selectedTab.panelId);
		}
	}, [selectedTab]);

	const onActiveChange = (index: number) => {
		const tab = TABS[index];

		setURLPanelId(null);
		setSessionPanelId(tab.panelId);

		Liferay.fire(FDS_EVENT.UPDATE_DISPLAY, {id: tab.fdsId});
	};

	return (
		<ClayTabs.List
			activation="manual"
			active={activeIndex}
			className="cms-fds-fluid"
			onActiveChange={onActiveChange}
		>
			{TABS.map(({label, panelId}) => (
				<ClayTabs.Item
					innerProps={{
						'aria-controls': panelId,
						'id': `${panelId}Tab`,
					}}
					key={panelId}
				>
					{label}
				</ClayTabs.Item>
			))}
		</ClayTabs.List>
	);
}
