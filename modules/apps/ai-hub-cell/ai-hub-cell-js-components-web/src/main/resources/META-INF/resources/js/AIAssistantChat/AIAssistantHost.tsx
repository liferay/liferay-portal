/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayDropDown from '@clayui/drop-down';
import {ReactPortal} from '@liferay/frontend-js-react-web';
import React, {
	useCallback,
	useEffect,
	useId,
	useRef,
	useState,
	useSyncExternalStore,
} from 'react';

import ReportFeedbackModal from '../ReportFeedback/ReportFeedbackModal';
import {
	AIAssistantOpenCommand,
	close,
	getDefaultCommand,
	getDefaultCommandKey,
	getState,
	releaseHost,
	setExpanded,
	subscribe,
} from './AIAssistant';
import AIAssistantChatBody from './AIAssistantChatBody';
import AIAssistantPanelHeader from './components/AIAssistantPanelHeader';
import AIAssistantSidebar from './shells/AIAssistantSidebar';
import useAIChat from './useAIChat';

import './chat.scss';

const AIAssistantHost: React.FC = () => {
	const {command, expanded} = useSyncExternalStore(subscribe, getState);

	// Re-renders the host when the page's default command changes, so the
	// chat does not keep the context of a trigger that mounted earlier.

	useSyncExternalStore(subscribe, getDefaultCommandKey);

	const [lastCommand, setLastCommand] =
		useState<AIAssistantOpenCommand | null>(null);

	const [sessionCommand, setSessionCommand] =
		useState<AIAssistantOpenCommand | null>(null);

	const [openedByEvent, setOpenedByEvent] = useState<boolean>(false);

	const [anchorElement, setAnchorElement] = useState<HTMLElement | null>(
		null
	);

	const [containerElement, setContainerElement] =
		useState<HTMLElement | null>(null);

	// Drives Clay's SidePanel open prop. It starts false so the panel mounts
	// closed and then opens once mounted, letting Clay play its own
	// slide-in instead of appearing already open.

	const [sidebarMounted, setSidebarMounted] = useState<boolean>(false);

	const [sidebarOpen, setSidebarOpen] = useState<boolean>(false);

	const [bodyNode] = useState(() => {
		const element = document.createElement('div');

		element.style.display = 'contents';

		return element;
	});

	const [sessionKey, setSessionKey] = useState<number>(0);

	const sidebarId = useId();
	const anchorRef = useRef<HTMLElement | null>(null);
	const triggerElementRef = useRef<HTMLElement | null>(null);
	const sessionActiveRef = useRef<boolean>(false);

	useEffect(() => releaseHost, []);

	useEffect(() => {
		if (command) {
			if (command.newSession && sessionActiveRef.current) {
				setSessionKey((previousSessionKey) => previousSessionKey + 1);
			}
			if (command.newSession || !sessionActiveRef.current) {
				setSessionCommand(command);
			}
			sessionActiveRef.current = true;
			setLastCommand(command);
		}
		setOpenedByEvent(false);
	}, [command]);

	const activeCommand = command ?? (openedByEvent ? null : lastCommand);
	const anchorId = activeCommand?.anchorId;
	const containerId = activeCommand?.containerId;
	const startCommand = sessionCommand ?? command;
	const triggerId = activeCommand?.triggerId;

	const isOpen = command !== null || openedByEvent;

	const collapsible = activeCommand?.presentation === 'dropdown';
	const showDropdown = isOpen && collapsible && !expanded;
	const showSidebar = isOpen && !containerId && (!collapsible || expanded);

	useEffect(() => {
		const element = anchorId ? document.getElementById(anchorId) : null;

		anchorRef.current = element;

		setAnchorElement(element);
	}, [anchorId, showDropdown]);

	useEffect(() => {
		if (!containerId || !isOpen || showDropdown) {
			setContainerElement(null);

			return;
		}

		const element = document.getElementById(containerId);

		if (!element) {
			console.warn(`AI Assistant container ${containerId} was not found`);
		}

		setContainerElement(element);
	}, [containerId, isOpen, showDropdown]);

	useEffect(() => {
		triggerElementRef.current = triggerId
			? document.getElementById(triggerId)
			: null;
	}, [showDropdown, triggerId]);

	useEffect(() => {
		if (showSidebar) {
			setSidebarMounted(true);
		}
	}, [showSidebar]);

	useEffect(() => {
		setSidebarOpen(showSidebar && sidebarMounted);
	}, [showSidebar, sidebarMounted]);

	const handleClose = () => {
		setOpenedByEvent(false);

		close();
	};

	const handleExpand = () => setExpanded(true);

	const handleCollapse = () => setExpanded(false);

	const mountBodyNode = useCallback(
		(node: HTMLDivElement | null) => {
			node?.appendChild(bodyNode);
		},
		[bodyNode]
	);

	const chatCommand = activeCommand ?? getDefaultCommand();

	const chat = useAIChat({
		chatbotExternalReferenceCode: command?.chatbotExternalReferenceCode,
		context: chatCommand?.context,
		enableFreeFormCategorization: chatCommand?.enableFreeFormCategorization,
		getContext: chatCommand?.getContext,
		initialMessage: startCommand?.initialMessage,
		instructionDefinitionScope:
			chatCommand?.instructionDefinitionScope ?? '',
		onAction: chatCommand?.onAction,
		onCloseRequested: handleClose,
		onOpenRequested: () => setOpenedByEvent(true),
		sessionKey,
		triggerRef: anchorRef as React.RefObject<HTMLButtonElement | null>,
	});

	const chatBody = (
		<AIAssistantChatBody
			chat={chat}
			greeting={startCommand?.greeting}
			quickActions={activeCommand?.quickActions}
			showGreeting={!startCommand?.initialMessage}
		/>
	);

	const {reportContext} = chat;

	const reportFeedbackModal = reportContext !== null && (
		<ReportFeedbackModal
			agentDefinitionExternalReferenceCodes={
				reportContext.agentDefinitionExternalReferenceCodes
			}
			onClose={() => chat.setReportContext(null)}
			onSubmitted={() => chat.markFeedbackGiven(reportContext.index)}
			surface="aiAssistant"
		/>
	);

	return (
		<>
			{showDropdown && anchorElement && (
				<ClayDropDown.Menu
					active
					alignElementRef={anchorRef}
					className="ai-assistant-chat__panel cadmin"
					onActiveChange={(nextActive) => {
						if (!nextActive) {
							handleClose();
						}
					}}
					triggerRef={triggerElementRef}
				>
					<div className="ai-assistant ai-assistant-chat__dropdown-container">
						<AIAssistantPanelHeader
							onClose={handleClose}
							onToggleExpanded={handleExpand}
						/>

						<div
							className="ai-assistant-chat__body-slot"
							ref={mountBodyNode}
						/>
					</div>
				</ClayDropDown.Menu>
			)}

			{containerElement && (
				<ReactPortal container={containerElement} wrapper={false}>
					<div
						aria-label={Liferay.Language.get('ai-assistant')}
						className="ai-assistant ai-assistant-chat__embedded-container"
						role="complementary"
					>
						<AIAssistantPanelHeader
							expanded
							onClose={handleClose}
							onToggleExpanded={
								collapsible ? handleCollapse : undefined
							}
						/>

						<div
							className="ai-assistant-chat__body-slot"
							ref={mountBodyNode}
						/>
					</div>
				</ReactPortal>
			)}

			{sidebarMounted && (
				<AIAssistantSidebar
					active={showSidebar}
					behavior={activeCommand?.sidebarBehavior}
					bodyNode={bodyNode}
					id={sidebarId}
					onCollapse={collapsible ? handleCollapse : undefined}
					onOpenChange={(nextOpen) => {
						if (!nextOpen) {
							handleClose();
						}
					}}
					open={sidebarOpen}
					pushContainer={activeCommand?.pushContainer}
					triggerRef={anchorRef as React.RefObject<HTMLElement>}
				/>
			)}

			<ReactPortal container={bodyNode} wrapper={false}>
				{chatBody}
			</ReactPortal>

			{reportFeedbackModal}
		</>
	);
};

export default AIAssistantHost;
