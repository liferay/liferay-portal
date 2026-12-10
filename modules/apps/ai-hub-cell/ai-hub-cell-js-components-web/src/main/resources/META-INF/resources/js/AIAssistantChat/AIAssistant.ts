/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render} from '@liferay/frontend-js-react-web';

import AIAssistantHost from './AIAssistantHost';
import {AIAssistantActionOutcome, ChatContext} from './api';

export type AIAssistantPresentation = 'dropdown' | 'sidebar';

export interface AIAssistantOpenCommand {
	anchorId?: string;
	chatbotExternalReferenceCode?: string;
	containerId?: string;
	context?: ChatContext;

	// Setting it, even to false, remembers the user's choice per trigger

	defaultExpanded?: boolean;
	enableFreeFormCategorization?: boolean;
	getContext?: () => ChatContext;
	greeting?: string;
	initialMessage?: string;
	instructionDefinitionScope: string;
	newSession?: boolean;
	onAction?: (outcome: AIAssistantActionOutcome) => void;
	presentation?: AIAssistantPresentation;
	pushContainer?: string;
	quickActions?: string[];
	sidebarBehavior?: 'overlay' | 'push';
	triggerId: string;
}

interface AIAssistantState {
	command: AIAssistantOpenCommand | null;
	expanded: boolean;
}

type Listener = (state: AIAssistantState) => void;

interface AIAssistantSingleton {
	defaultCommands: Map<string, AIAssistantOpenCommand>;
	eventBound: boolean;
	expandedPreferences: Map<string, boolean>;
	hostMounted: boolean;
	listeners: Set<Listener>;
	state: AIAssistantState;
}

const HOST_CONTAINER_ID = 'ai-assistant-host-root';

const GLOBAL_KEY = '__LIFERAY_AI_ASSISTANT_SINGLETON__';

// The singleton state lives on a global, not in module scope, so that every
// copy of this module shares it. A page loads the module more than once -- the
// main bundle for imported triggers and the renderAIAssistantTrigger submodule
// chunk for fragment triggers -- and each copy would otherwise have its own
// state, host, and listeners. The global collapses them into one.

function getSingleton(): AIAssistantSingleton {
	const globalScope = window as unknown as Record<
		string,
		AIAssistantSingleton | undefined
	>;

	let singleton = globalScope[GLOBAL_KEY];

	if (!singleton) {
		singleton = {
			defaultCommands: new Map(),
			eventBound: false,
			expandedPreferences: new Map(),
			hostMounted: false,
			listeners: new Set(),
			state: {command: null, expanded: false},
		};

		globalScope[GLOBAL_KEY] = singleton;
	}

	return singleton;
}

function emit(): void {
	const {listeners, state} = getSingleton();

	listeners.forEach((listener) => listener(state));
}

export function ensureHost(): void {
	const singleton = getSingleton();

	let container = document.getElementById(HOST_CONTAINER_ID);

	if (container && singleton.hostMounted) {
		return;
	}

	if (!container) {
		container = document.createElement('div');

		container.id = HOST_CONTAINER_ID;

		document.body.appendChild(container);
	}

	singleton.hostMounted = true;

	render(AIAssistantHost, {}, container);
}

export function releaseHost(): void {
	const singleton = getSingleton();

	singleton.hostMounted = false;
	singleton.state = {command: null, expanded: false};
}

export function close(): void {
	const singleton = getSingleton();

	if (!singleton.state.command) {
		return;
	}

	singleton.state = {...singleton.state, command: null};

	emit();
}

export function getDefaultCommandKey(): string {
	return getDefaultCommand()?.triggerId ?? '';
}

export function getDefaultCommand(): AIAssistantOpenCommand | null {
	const commands = Array.from(getSingleton().defaultCommands.values());

	return (
		commands
			.reverse()
			.find(({context, getContext}) => context || getContext) ??
		commands[0] ??
		null
	);
}

export function getState(): AIAssistantState {
	return getSingleton().state;
}

export function open(command: AIAssistantOpenCommand): void {
	const singleton = getSingleton();

	const {defaultExpanded = false, triggerId} = command;

	singleton.state = {
		command,
		expanded:
			singleton.expandedPreferences.get(triggerId) ?? defaultExpanded,
	};

	ensureHost();

	emit();
}

export function registerDefaultCommand(command: AIAssistantOpenCommand): void {
	const previousKey = getDefaultCommandKey();

	getSingleton().defaultCommands.set(command.triggerId, command);

	if (getDefaultCommandKey() !== previousKey) {
		emit();
	}
}

export function setExpanded(expanded: boolean): void {
	const singleton = getSingleton();

	const {command} = singleton.state;

	if (command && command.defaultExpanded !== undefined) {
		singleton.expandedPreferences.set(command.triggerId, expanded);
	}

	singleton.state = {...singleton.state, expanded};

	emit();
}

export function unregisterDefaultCommand(triggerId: string): void {
	getSingleton().defaultCommands.delete(triggerId);
}

export function subscribe(listener: Listener): () => void {
	const {listeners} = getSingleton();

	listeners.add(listener);

	return () => {
		listeners.delete(listener);
	};
}

const singleton = getSingleton();

if (!singleton.eventBound) {
	singleton.eventBound = true;

	Liferay.on('aiAssistant:command', (command: AIAssistantOpenCommand) => {
		open(command);
	});
}

export default {close, ensureHost, getState, open, setExpanded, subscribe};
