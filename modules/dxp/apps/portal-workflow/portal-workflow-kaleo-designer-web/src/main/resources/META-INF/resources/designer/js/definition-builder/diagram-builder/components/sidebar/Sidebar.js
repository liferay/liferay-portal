/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import classNames from 'classnames';
import React, {useContext, useEffect, useLayoutEffect, useState} from 'react';
import {isEdge, isNode} from 'react-flow-renderer';

import {DefinitionBuilderContext} from '../../../DefinitionBuilderContext';
import {defaultLanguageId} from '../../../constants';
import {isAIHubInstance} from '../../../util/isAIHubInstance';
import {DiagramBuilderContext} from '../../DiagramBuilderContext';
import {nodeDescription} from '../nodes/utils';
import {DefinitionInfo} from './DefinitionInfo/DefinitionInfo';
import SidebarBody from './SidebarBody';
import SidebarHeader from './SidebarHeader';
import sectionComponents from './sections/sectionComponents';

export const contents = {
	'actions': {
		backButton: (setContentName, selectedItemType) => () =>
			setContentName(selectedItemType),
		deleteFunction: (setSelectedItem) => () =>
			setSelectedItem((previousValue) => ({
				...previousValue,
				data: {
					...previousValue.data,
					actions: null,
				},
			})),
		sections: ['actions'],
		showDeleteButton: true,
		title: Liferay.Language.get('actions'),
	},
	'assignments': {
		backButton: (setContentName) => () => setContentName('task'),
		deleteFunction: (setSelectedItem) => () =>
			setSelectedItem((previousValue) => ({
				...previousValue,
				data: {
					...previousValue.data,
					assignments: null,
				},
			})),
		sections: ['assignments'],
		showDeleteButton: true,
		title: Liferay.Language.get('assignments'),
	},
	'condition': {
		icon: 'diamond',
		nodeTypeClassName: 'condition-node',
		sections: ['nodeInformation', 'notificationsSummary', 'actionsSummary'],
		showDeleteButton: true,
		title: Liferay.Language.get('condition-node'),
	},
	'end': {
		icon: 'flag-full',
		nodeTypeClassName: 'end-node',
		sections: ['nodeInformation', 'notificationsSummary', 'actionsSummary'],
		showDeleteButton: true,
		title: Liferay.Language.get('end'),
	},
	'fork': {
		icon: 'arrow-split',
		nodeTypeClassName: 'fork-node',
		sections: ['nodeInformation', 'notificationsSummary', 'actionsSummary'],
		showDeleteButton: true,
		title: Liferay.Language.get('fork-node'),
	},
	'join': {
		icon: 'radio-button',
		nodeTypeClassName: 'join-node',
		sections: ['nodeInformation', 'notificationsSummary', 'actionsSummary'],
		showDeleteButton: true,
		title: Liferay.Language.get('join-node'),
	},
	'join-xor': {
		icon: 'arrow-xor',
		nodeTypeClassName: 'join-xor-node',
		sections: ['nodeInformation', 'notificationsSummary', 'actionsSummary'],
		showDeleteButton: true,
		title: Liferay.Language.get('join-xor-node'),
	},
	'notifications': {
		backButton: (setContentName, selectedItemType) => () =>
			setContentName(selectedItemType),
		deleteFunction: (setSelectedItem) => () =>
			setSelectedItem((previousValue) => ({
				...previousValue,
				data: {
					...previousValue.data,
					notifications: null,
				},
			})),
		sections: ['notifications'],
		showDeleteButton: true,
		title: Liferay.Language.get('notifications'),
	},
	'scripted-assignment': {
		backButton: (setContentName) => () => setContentName('assignments'),
		sections: ['sourceCode'],
		showDeleteButton: false,
		title: Liferay.Language.get('scripted-assignment'),
	},
	'scripted-reassignment': {
		backButton: (setContentName) => () => setContentName('timers'),
		sections: ['timerSourceCode'],
		showDeleteButton: false,
		title: Liferay.Language.get('scripted-reassignment'),
	},
	'start': {
		icon: 'play',
		nodeTypeClassName: 'start-node',
		sections: ['nodeInformation', 'notificationsSummary', 'actionsSummary'],
		showDeleteButton: true,
		title: Liferay.Language.get('start'),
	},
	'state': {
		icon: 'circle',
		nodeTypeClassName: 'state-node',
		sections: ['nodeInformation', 'notificationsSummary', 'actionsSummary'],
		showDeleteButton: true,
		title: Liferay.Language.get('state'),
	},
	'task': {
		icon: 'check-circle-full',
		nodeTypeClassName: 'task-node',
		sections: [
			'nodeInformation',
			'assignmentsSummary',
			'notificationsSummary',
			'actionsSummary',
			'timersSummary',
		],
		showDeleteButton: true,
		title: Liferay.Language.get('task'),
	},
	'timers': {
		backButton: (setContentName) => () => setContentName('task'),
		deleteFunction: (setSelectedItem) => () =>
			setSelectedItem((previousValue) => ({
				...previousValue,
				data: {
					...previousValue.data,
					taskTimers: null,
				},
			})),
		sections: ['timers'],
		showDeleteButton: true,
		title: Liferay.Language.get('timers'),
	},
	'transition': {
		sections: ['edgeInformation'],
		showDeleteButton: true,
		title: Liferay.Language.get('transition'),
	},
};

if (Liferay.FeatureFlags['LPD-62272']) {
	contents['ai-hub-agent'] = {
		icon: 'chip',
		nodeTypeClassName: 'ai-hub-agent-node',
		sections: [
			'nodeInformation',
			'aiHubAgentDefinition',
			...(isAIHubInstance() && Liferay.FeatureFlags['LPD-115774']
				? ['variables']
				: []),
			'connectionTimeout',
		],
		showDeleteButton: true,
		title: Liferay.Language.get('ai-hub-agent'),
	};

	if (isAIHubInstance()) {
		contents['ai-decision'] = {
			icon: 'diamond',
			nodeTypeClassName: 'ai-decision',
			sections: [
				'nodeInformation',
				...(Liferay.FeatureFlags['LPD-65213'] ? ['mcpServers'] : []),
				'promptSummary',
				...(Liferay.FeatureFlags['LPD-69628']
					? ['modelSummary', 'parametersSummary']
					: []),
				'ragSummary',
				'toolsSummary',
			],
			showDeleteButton: true,
			title: Liferay.Language.get('ai-decision'),
		};

		if (Liferay.FeatureFlags['LPD-115774']) {
			contents['ask-a-human'] = {
				icon: 'user',
				nodeTypeClassName: 'ask-a-human-node',
				sections: ['nodeInformation', 'question', 'variables'],
				showDeleteButton: true,
				title: Liferay.Language.get('ask-a-human'),
			};
		}

		contents['http-request'] = {
			icon: 'globe',
			nodeTypeClassName: 'http-request-node',
			sections: [
				'nodeInformation',
				'httpEndpoint',
				'payload',
				'variables',
				'connectionTimeout',
				'authentication',
			],
			showDeleteButton: true,
			title: Liferay.Language.get('http-request'),
		};
		contents['llm'] = {
			icon: 'stars',
			nodeTypeClassName: 'llm-node',
			sections: [
				'nodeInformation',
				...(Liferay.FeatureFlags['LPD-65213'] ? ['mcpServers'] : []),
				'promptSummary',
				...(Liferay.FeatureFlags['LPD-69628']
					? ['modelSummary', 'parametersSummary']
					: []),
				'ragSummary',
				'toolsSummary',
			],
			showDeleteButton: true,
			title: Liferay.Language.get('llm-node'),
		};
		contents['service'] = {
			icon: 'cog',
			nodeTypeClassName: 'service-node',
			sections: ['nodeInformation', 'serviceConfiguration', 'variables'],
			showDeleteButton: true,
			title: Liferay.Language.get('service-node'),
		};
	}
}

const errorsDefaultValues = {
	id: false,
	label: false,
};

export default function Sidebar() {
	const {
		definitionTitle,
		selectedLanguageId,
		setBlockingError,
		showDefinitionInfo,
	} = useContext(DefinitionBuilderContext);

	const {
		selectedItem,
		setSelectedItem,
		setSelectedItemNewId,
		setSelectedTransitionNewName,
	} = useContext(DiagramBuilderContext);
	const [contentName, setContentName] = useState('');
	const [errors, setErrors] = useState(errorsDefaultValues);

	const clearErrors = () => {
		setErrors(errorsDefaultValues);
	};

	const defaultBackButton = () => {
		setSelectedItem(null);
		setSelectedItemNewId(null);
		setSelectedTransitionNewName(null);
		clearErrors();
	};

	useEffect(() => {
		setBlockingError(() => {
			if (errors?.label === true || errors?.id?.empty === true) {
				return {
					errorMessage: Liferay.Language.get(
						'please-fill-out-the-fields-before-saving-or-publishing'
					),
					errorType: 'emptyField',
				};
			}
			else if (errors?.id?.duplicated === true) {
				return {
					errorMessage: Liferay.Language.get(
						'please-rename-this-with-another-words'
					),
					errorType: 'duplicated',
				};
			}
			else {
				return {errorType: ''};
			}
		});

		// eslint-disable-next-line react-hooks/exhaustive-deps
	}, [errors]);

	useLayoutEffect(() => {
		clearErrors();

		let contentKey = '';

		if (selectedItem?.id) {
			if (isNode(selectedItem)) {
				setSelectedItemNewId(null);
				contentKey = selectedItem?.type;
			}
			else if (isEdge(selectedItem)) {
				setSelectedTransitionNewName(null);
				contentKey = 'transition';
			}
		}

		setContentName(contentKey);

		// eslint-disable-next-line react-hooks/exhaustive-deps
	}, [selectedItem?.id, setSelectedItemNewId, setSelectedTransitionNewName]);

	const content = contents[contentName];
	const title = content?.title ?? Liferay.Language.get('nodes');

	const isNodeProperties =
		!!content && contentName !== 'transition' && !showDefinitionInfo;
	const isNodeContent = !!content?.icon && !showDefinitionInfo;
	const nodeLabel =
		selectedItem?.data?.label?.[selectedLanguageId] ||
		selectedItem?.data?.label?.[defaultLanguageId] ||
		title;

	return (
		<div
			className={classNames('sidebar', {
				'sidebar-node-properties': isNodeProperties,
			})}
		>
			<SidebarHeader
				backButtonFunction={
					content?.backButton?.(setContentName, selectedItem?.type) ||
					defaultBackButton
				}
				contentName={contentName}
				deleteButtonFunction={
					content?.deleteFunction?.(setSelectedItem) || null
				}
				node={
					isNodeContent
						? {
								className: content.nodeTypeClassName,
								description: nodeDescription[contentName],
								icon: content.icon,
								label: nodeLabel,
							}
						: null
				}
				showBackButton={!!content && !showDefinitionInfo}
				showDeleteButton={
					content?.showDeleteButton && !showDefinitionInfo
				}
				title={!showDefinitionInfo ? title : definitionTitle}
			/>

			<SidebarBody
				displayDefaultContent={!content && !showDefinitionInfo}
			>
				{!showDefinitionInfo ? (
					content?.sections?.map((sectionKey) => {
						const SectionComponent = sectionComponents[sectionKey];

						return (
							<SectionComponent
								errors={errors}
								key={sectionKey}
								sections={content?.sections || []}
								setContentName={setContentName}
								setErrors={setErrors}
							/>
						);
					})
				) : (
					<DefinitionInfo />
				)}
			</SidebarBody>
		</div>
	);
}
