/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {CategorizeEventPayload} from '../Categorization/events';
import {ContentType} from './components/ContentTypeSelectorMessageBalloon';
import {Space} from './services/getSpaces';

export interface HttpRequestAction {
	body?: Record<string, unknown>;
	href: string;
	method: string;
}

export interface AgentComponentOption {
	action: {'http-request': HttpRequestAction};
	icon?: string;
	label: string;
	selected?: boolean;
}

export interface AgentComponent {
	displayStyle?: 'checkbox';
	options: AgentComponentOption[];
	placeholder?: string;
	submitLabel?: string;
	title: string;
	type: 'multi-select' | 'quick-replies' | 'select';
}

export interface Message {
	agentDefinitionExternalReferenceCodes?: string[];
	categorization?: CategorizeEventPayload;
	component?: AgentComponent;
	contentTypes?: ContentType[];
	error?: boolean;
	images?: string[];
	sender: string;
	spaces?: Space[];
	text: string;
}

export interface ChatMessageSentData {
	agentDefinitionExternalReferenceCodes?: string[];
	component?: AgentComponent;
	data?: string;
	mimeType?: string;
	type?: string;
}
