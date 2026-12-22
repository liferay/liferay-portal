/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {EventSource} from 'eventsource';
import {
	useCallback,
	useEffect,
	useLayoutEffect,
	useMemo,
	useRef,
	useState,
} from 'react';

import {
	CATEGORIZE_EVENT,
	CategorizeEventPayload,
	REQUEST_CATEGORIZE_EVENT,
} from '../Categorization/events';
import {classifyCategorizationIntent} from '../Categorization/services/classifyCategorizationIntent';
import {ECategorizationAgent} from '../Categorization/types';
import submitPositiveReportFeedback from '../ReportFeedback/submitPositiveReportFeedback';
import postAgentInstance from '../utils/postAgentInstance';
import {RequestTooLargeError} from '../utils/throwIfRequestTooLarge';
import {
	AIAssistantActionOutcome,
	ChatContext,
	createEventSource,
	postChatByExternalReferenceCodeMessage,
} from './api';
import {
	PAGE_BUILDER_AGENT_EXTERNAL_REFERENCE_CODE,
	SITE_BUILDER_AGENT_EXTERNAL_REFERENCE_CODE,
	TRANSLATE_CONTENT_AGENT_EXTERNAL_REFERENCE_CODE,
} from './constants';
import {
	APPLY_FRAGMENT_CODE_EVENT,
	EDIT_FRAGMENT_AGENT_EXTERNAL_REFERENCE_CODE,
	GENERATE_FIELD_VALUE_AGENT_EXTERNAL_REFERENCE_CODE,
} from './events';
import {subscribeToServerEvents} from './serverEvents';
import {ChatMessageSentData, Message} from './types';
import useReveal, {finishRevealing} from './useReveal';
import addAssistantMessage from './utils/addAssistantMessage';
import buildAssistantMessage from './utils/buildAssistantMessage';
import {getFragmentCode} from './utils/resolveMessage';

const STRUCTURED_ANSWER_AGENT_EXTERNAL_REFERENCE_CODES = [
	EDIT_FRAGMENT_AGENT_EXTERNAL_REFERENCE_CODE,
	GENERATE_FIELD_VALUE_AGENT_EXTERNAL_REFERENCE_CODE,
	PAGE_BUILDER_AGENT_EXTERNAL_REFERENCE_CODE,
	SITE_BUILDER_AGENT_EXTERNAL_REFERENCE_CODE,
	TRANSLATE_CONTENT_AGENT_EXTERNAL_REFERENCE_CODE,
];

function isRevealable(message: Message) {
	return (
		!!message.text &&
		!message.component &&
		!message.images &&
		!message.agentDefinitionExternalReferenceCodes?.some(
			(agentDefinitionExternalReferenceCode) =>
				STRUCTURED_ANSWER_AGENT_EXTERNAL_REFERENCE_CODES.includes(
					agentDefinitionExternalReferenceCode
				)
		)
	);
}

function isRevealed(message: Message) {
	return message.revealedCharacters === undefined;
}

const USER_SCROLL_EVENT_NAMES = ['keydown', 'mousedown', 'touchmove', 'wheel'];

export interface AIChatReportContext {
	agentDefinitionExternalReferenceCodes: string[];
	index: number;
}

export interface AIChat {
	contextRef: React.MutableRefObject<ChatContext | undefined>;
	feedbackGiven: Record<number, boolean>;
	fileUploadSelectorRef: React.MutableRefObject<string | undefined>;
	getContextRef: React.MutableRefObject<(() => ChatContext) | undefined>;
	giveThumbsUp: (index: number, item: Message) => void;
	isGenerating: boolean;
	lastMessageRef: React.RefObject<HTMLDivElement>;
	markFeedbackGiven: (index: number) => void;
	message: string;
	messages: Message[];
	messagesContainerRef: React.RefObject<HTMLDivElement>;
	onAction: (outcome: AIAssistantActionOutcome) => void;
	progressMessage: string | null;
	reportContext: AIChatReportContext | null;
	revealingAnswer: {text: string} | null;
	revealingAnswerRef: React.RefObject<HTMLDivElement>;
	runtimeContextRef: React.MutableRefObject<ChatContext>;
	scrollToBottom: () => void;
	sendMessage: (text: string) => Promise<boolean>;
	setBalloonGenerating: (key: string, generating: boolean) => void;
	setIsGenerating: React.Dispatch<React.SetStateAction<boolean>>;
	setMessage: (message: string) => void;
	setReportContext: (reportContext: AIChatReportContext | null) => void;
	sourceLanguageIdRef: React.MutableRefObject<string>;
}

interface UseAIChatProps {
	chatbotExternalReferenceCode?: string;
	context?: ChatContext;
	enableFreeFormCategorization?: boolean;
	getContext?: () => ChatContext;
	initialMessage?: string;
	instructionDefinitionScope: string;
	onAction?: (outcome: AIAssistantActionOutcome) => void;
	onCloseRequested?: () => void;
	onOpenRequested?: (options?: {expanded?: boolean}) => void;
	sessionKey?: number;
	triggerRef?: React.RefObject<HTMLButtonElement | null>;
}

export default function useAIChat({
	chatbotExternalReferenceCode,
	context,
	enableFreeFormCategorization = false,
	getContext,
	initialMessage,
	instructionDefinitionScope,
	onAction: onActionProp,
	onCloseRequested,
	onOpenRequested,
	sessionKey,
	triggerRef,
}: UseAIChatProps): AIChat {
	const [feedbackGiven, setFeedbackGiven] = useState<Record<number, boolean>>(
		{}
	);
	const [generatingAgents, setGeneratingAgents] = useState<string[]>([]);
	const [generatingBalloons, setGeneratingBalloons] = useState<string[]>([]);
	const [isGenerating, setIsGenerating] = useState<boolean>(false);
	const [message, setMessage] = useState<string>('');
	const [allMessages, setMessages] = useState<Message[]>([]);
	const [progressMessage, setProgressMessage] = useState<string | null>(null);
	const [reportContext, setReportContext] =
		useState<AIChatReportContext | null>(null);

	const firstRenderRef = useRef<boolean>(true);
	const enableFreeFormCategorizationRef = useRef<boolean>(
		enableFreeFormCategorization
	);
	const eventSourceRef = useRef<EventSource | null>(null);
	const eventSourceReference = useRef<string | null>(null);
	const contextRef = useRef<ChatContext | undefined>(context);
	const getContextRef = useRef<(() => ChatContext) | undefined>(getContext);
	const runtimeContextRef = useRef<ChatContext>({});
	const initialMessageRef = useRef<string | undefined>(initialMessage);
	const initialMessageSentRef = useRef<boolean>(false);
	const instructionDefinitionScopeRef = useRef<string>(
		instructionDefinitionScope
	);
	const chatbotExternalReferenceCodeRef = useRef<string | undefined>(
		chatbotExternalReferenceCode
	);
	const chatMessageSentRef = useRef<boolean>(false);
	const connectionIdRef = useRef<number>(0);
	const subscribedChatbotExternalReferenceCodeRef = useRef<
		string | undefined
	>(undefined);
	const lastMessageRef = useRef<HTMLDivElement | null>(null);
	const messagesContainerRef = useRef<HTMLDivElement | null>(null);
	const sourceLanguageIdRef = useRef<string>(
		Liferay.ThemeDisplay.getLanguageId()
	);
	const fileUploadSelectorRef = useRef<string | undefined>(undefined);
	const revealingAnswerRef = useRef<HTMLDivElement | null>(null);
	const revealingScrollPausedRef = useRef<boolean>(false);
	const wasRevealingRef = useRef<boolean>(false);
	const onActionRef = useRef<
		((outcome: AIAssistantActionOutcome) => void) | undefined
	>(onActionProp);
	const onCloseRequestedRef = useRef<(() => void) | undefined>(
		onCloseRequested
	);
	const onOpenRequestedRef = useRef<
		((options?: {expanded?: boolean}) => void) | undefined
	>(onOpenRequested);

	const revealing = useReveal(allMessages, setMessages);

	const messages = useMemo(
		() => allMessages.filter(isRevealed),
		[allMessages]
	);

	const revealingAnswer = useMemo(() => {
		const revealingMessage = allMessages.find(
			(message) => !isRevealed(message)
		);

		if (!revealingMessage) {
			return null;
		}

		return {
			text: revealingMessage.text.slice(
				0,
				revealingMessage.revealedCharacters
			),
		};
	}, [allMessages]);

	useEffect(() => {
		if (firstRenderRef.current) {
			firstRenderRef.current = false;

			return;
		}

		setMessages([]);
		setFeedbackGiven({});
		setGeneratingAgents([]);
		setGeneratingBalloons([]);
		setMessage('');
		setReportContext(null);
		setIsGenerating(false);
		setProgressMessage(null);
		chatMessageSentRef.current = false;
		contextRef.current = undefined;
		initialMessageSentRef.current = false;
		eventSourceReference.current = null;
		runtimeContextRef.current = {};
	}, [sessionKey]);

	useEffect(() => {
		chatbotExternalReferenceCodeRef.current = chatbotExternalReferenceCode;

		if (context !== undefined) {
			contextRef.current = context;
		}

		enableFreeFormCategorizationRef.current = enableFreeFormCategorization;
		getContextRef.current = getContext;
		instructionDefinitionScopeRef.current = instructionDefinitionScope;
		onActionRef.current = onActionProp;
		onCloseRequestedRef.current = onCloseRequested;
		onOpenRequestedRef.current = onOpenRequested;
	}, [
		chatbotExternalReferenceCode,
		context,
		enableFreeFormCategorization,
		getContext,
		instructionDefinitionScope,
		onActionProp,
		onCloseRequested,
		onOpenRequested,
		sessionKey,
	]);

	const onAction = useCallback((outcome: AIAssistantActionOutcome) => {
		onActionRef.current?.(outcome);
	}, []);

	useEffect(() => {
		const fieldId = triggerRef?.current
			?.closest('[data-ai-assistant-field-id]')
			?.getAttribute('data-ai-assistant-field-id');

		fileUploadSelectorRef.current = fieldId
			? `[data-ai-assistant-field-id="${fieldId}"]`
			: '[data-ai-assistant-field-id]';
	}, [triggerRef]);

	const setBalloonGenerating = useCallback(
		(key: string, generating: boolean) => {
			setGeneratingBalloons((previousGeneratingBalloons) =>
				generating
					? [...previousGeneratingBalloons, key]
					: previousGeneratingBalloons.filter(
							(generatingKey) => generatingKey !== key
						)
			);
		},
		[]
	);

	const scrollToBottom = useCallback(() => {
		const container = messagesContainerRef.current;

		container?.scrollTo?.({
			behavior: 'smooth',
			top: container.scrollHeight,
		});
	}, []);

	const scrollToMessage = useCallback((element?: Element | null) => {
		const container = messagesContainerRef.current;

		if (!container || !element) {
			return;
		}

		container.scrollTo?.({
			behavior: 'smooth',
			top:
				element.getBoundingClientRect().top -
				container.getBoundingClientRect().top +
				container.scrollTop,
		});
	}, []);

	useEffect(() => {
		if (revealing) {
			wasRevealingRef.current = true;

			return;
		}

		if (wasRevealingRef.current) {
			wasRevealingRef.current = false;

			return;
		}

		const lastMessage = messages.at(-1);

		if (
			isGenerating ||
			generatingAgents.length ||
			generatingBalloons.length ||
			!lastMessage ||
			lastMessage.sender === 'user'
		) {
			scrollToBottom();

			return;
		}

		if (lastMessage.images?.length) {
			const previousMessage = messages.at(-2);

			if (previousMessage?.sender === 'user' || !previousMessage?.text) {
				scrollToBottom();

				return;
			}

			scrollToMessage(lastMessageRef.current?.previousElementSibling);

			return;
		}

		scrollToMessage(lastMessageRef.current);
	}, [
		generatingAgents,
		generatingBalloons,
		isGenerating,
		messages,
		scrollToBottom,
		scrollToMessage,
		revealing,
	]);

	useEffect(() => {
		const container = messagesContainerRef.current;

		if (!container || !revealing) {
			return;
		}

		revealingScrollPausedRef.current = false;

		const onUserScroll = () => {
			revealingScrollPausedRef.current = true;
		};

		USER_SCROLL_EVENT_NAMES.forEach((userScrollEventName) =>
			container.addEventListener(userScrollEventName, onUserScroll)
		);

		return () => {
			USER_SCROLL_EVENT_NAMES.forEach((userScrollEventName) =>
				container.removeEventListener(userScrollEventName, onUserScroll)
			);
		};
	}, [revealing]);

	useLayoutEffect(() => {
		const container = messagesContainerRef.current;
		const element = revealingAnswerRef.current;

		if (!container || !element || revealingScrollPausedRef.current) {
			return;
		}

		container.scrollTo?.({
			top: Math.min(
				element.getBoundingClientRect().top -
					container.getBoundingClientRect().top +
					container.scrollTop,
				container.scrollHeight - container.clientHeight
			),
		});
	}, [revealingAnswer]);

	useEffect(() => {
		const onLocaleChanged = ({languageId}: {languageId: string}) => {
			sourceLanguageIdRef.current = languageId;
		};

		Liferay.on('localizationSelect:localeChanged', onLocaleChanged);

		return () => {
			Liferay.detach('localizationSelect:localeChanged', onLocaleChanged);
		};
	}, []);

	const reportSendFailure = useCallback((message?: string) => {
		const text =
			message ?? Liferay.Language.get('an-unexpected-error-occurred');

		setGeneratingAgents([]);
		setIsGenerating(false);
		setProgressMessage(null);

		setMessages((previousMessages) => [
			...previousMessages.filter(isRevealed),
			{
				error: true,
				sender: 'assistant',
				text,
			},
		]);

		Liferay.Util.openToast({
			message: text,
			type: 'danger',
		});
	}, []);

	const finishGenerating = useCallback(
		(agentDefinitionExternalReferenceCodes: string[] = []) => {
			setGeneratingAgents((previousGeneratingAgents) =>
				agentDefinitionExternalReferenceCodes.length
					? previousGeneratingAgents.filter(
							(generatingAgent) =>
								!agentDefinitionExternalReferenceCodes.includes(
									generatingAgent
								)
						)
					: []
			);
			setIsGenerating(false);
			setProgressMessage(null);
		},
		[]
	);

	const sendMessage = useCallback(
		async (text: string) => {
			if (!text.trim()) {
				return false;
			}

			setMessages((previousMessages) => [
				...previousMessages,
				{sender: 'user', text},
			]);

			setMessage('');

			if (!eventSourceReference.current) {
				reportSendFailure();

				return false;
			}

			setIsGenerating(true);

			chatMessageSentRef.current = true;

			const postToChat = () =>
				postChatByExternalReferenceCodeMessage({
					chatContext: {
						siteId: Liferay.ThemeDisplay.getScopeGroupId?.(),
						...contextRef.current,
						...getContextRef.current?.(),
						...runtimeContextRef.current,
					},
					chatbotExternalReferenceCode:
						chatbotExternalReferenceCodeRef.current,
					eventSourceReference:
						eventSourceReference.current as string,
					instructionDefinitionScope:
						instructionDefinitionScopeRef.current,
					message: text,
				})
					.then(() => true)
					.catch((error) => {
						if (error instanceof RequestTooLargeError) {
							setMessage(text);

							reportSendFailure(error.message);
						}
						else {
							reportSendFailure();
						}

						return false;
					});

			if (!enableFreeFormCategorizationRef.current) {
				return postToChat();
			}

			return classifyCategorizationIntent(text)
				.then((verdict) => {
					if (verdict.passthrough || !verdict.actions.length) {
						return postToChat();
					}

					setIsGenerating(false);
					setProgressMessage(null);

					Liferay.fire(REQUEST_CATEGORIZE_EVENT, {
						actions: verdict.actions,
					});

					return true;
				})
				.catch(() => postToChat());
		},
		[reportSendFailure]
	);

	const startAgent = useCallback(
		async ({
			agentContext,
			agentDefinitionExternalReferenceCode,
			text,
		}: {
			agentContext: Record<string, unknown>;
			agentDefinitionExternalReferenceCode: string;
			text: string;
		}) => {
			if (text) {
				setMessages((previousMessages) => [
					...previousMessages,
					{sender: 'user', text},
				]);
			}

			if (!eventSourceReference.current) {
				reportSendFailure();

				return;
			}

			setGeneratingAgents((previousGeneratingAgents) => [
				...previousGeneratingAgents,
				agentDefinitionExternalReferenceCode,
			]);
			setIsGenerating(true);

			chatMessageSentRef.current = true;

			try {
				await postAgentInstance({
					agent: agentDefinitionExternalReferenceCode,
					context: agentContext,
					sseEventSinkKey: eventSourceReference.current,
				});
			}
			catch (error) {
				reportSendFailure(
					error instanceof RequestTooLargeError
						? error.message
						: undefined
				);
			}
		},
		[reportSendFailure]
	);

	useEffect(() => {
		initialMessageRef.current = initialMessage;

		if (
			initialMessage &&
			!initialMessageSentRef.current &&
			eventSourceReference.current
		) {
			initialMessageSentRef.current = true;

			sendMessage(initialMessage);
		}
	}, [initialMessage, sendMessage]);

	const giveThumbsUp = useCallback(
		(index: number, item: Message) => {
			if (feedbackGiven[index]) {
				return;
			}

			setFeedbackGiven((previousFeedbackGiven) => ({
				...previousFeedbackGiven,
				[index]: true,
			}));

			submitPositiveReportFeedback({
				agentDefinitionExternalReferenceCodes:
					item.agentDefinitionExternalReferenceCodes ?? [],
				surface: 'aiAssistant',
			});
		},
		[feedbackGiven]
	);

	const markFeedbackGiven = useCallback((index: number) => {
		setFeedbackGiven((previousFeedbackGiven) => ({
			...previousFeedbackGiven,
			[index]: true,
		}));
	}, []);

	const openAIAssistantChatConnection = useCallback(() => {
		const connectionId = ++connectionIdRef.current;

		subscribedChatbotExternalReferenceCodeRef.current =
			chatbotExternalReferenceCodeRef.current;

		const eventSourcePromise = createEventSource(
			subscribedChatbotExternalReferenceCodeRef.current
		);

		eventSourcePromise.then((eventSource) => {
			if (!eventSource) {
				return;
			}

			if (connectionId !== connectionIdRef.current) {
				eventSource.close();

				return;
			}

			eventSourceRef.current = eventSource;

			subscribeToServerEvents(eventSource);

			eventSourceRef.current.addEventListener(
				'Chat Message Sent',
				(event) => {
					let agentDefinitionExternalReferenceCodes:
						| string[]
						| undefined;

					try {
						const dataJSON: ChatMessageSentData = JSON.parse(
							event.data
						);

						agentDefinitionExternalReferenceCodes =
							dataJSON.agentDefinitionExternalReferenceCodes;

						const assistantMessage =
							buildAssistantMessage(dataJSON);

						const fragmentCode = getFragmentCode(assistantMessage);

						if (fragmentCode) {
							Liferay.fire(
								APPLY_FRAGMENT_CODE_EVENT,
								fragmentCode
							);
						}

						if (isRevealable(assistantMessage)) {
							setMessages((previousMessages) => [
								...previousMessages.map(finishRevealing),
								{...assistantMessage, revealedCharacters: 0},
							]);
						}
						else {
							wasRevealingRef.current = false;

							setMessages((previousMessages) =>
								addAssistantMessage(
									previousMessages.map(finishRevealing),
									assistantMessage
								)
							);
						}

						setMessage('');
					}
					catch {
						setMessages((previousMessages) => [
							...previousMessages.filter(isRevealed),
							{error: true, sender: 'assistant', text: ''},
						]);

						return;
					}
					finally {
						finishGenerating(agentDefinitionExternalReferenceCodes);
					}
				}
			);

			eventSourceRef.current.addEventListener(
				'Progress Updated',
				(event) => {
					try {
						setProgressMessage(JSON.parse(event.data)['data']);
					}
					catch {
						setProgressMessage(null);
					}
				}
			);

			eventSourceRef.current.addEventListener('Subscribe', (event) => {
				eventSourceReference.current = event.data;

				if (
					initialMessageRef.current &&
					!initialMessageSentRef.current
				) {
					initialMessageSentRef.current = true;

					sendMessage(initialMessageRef.current);
				}
			});

			eventSourceRef.current.addEventListener(
				'Agent Invocation Failed',
				(event) => {
					let text = '';

					try {
						text = JSON.parse(event.data)['data'];
					}
					catch {
						text = '';
					}

					setMessages((previousMessages) => [
						...previousMessages.filter(isRevealed),
						{
							error: true,
							sender: 'assistant',
							text,
						},
					]);

					finishGenerating();
				}
			);
		});
	}, [finishGenerating, sendMessage]);

	const closeAIAssistantChatConnection = useCallback(() => {
		connectionIdRef.current++;

		eventSourceRef.current?.close();

		eventSourceRef.current = null;
	}, []);

	useEffect(() => {
		openAIAssistantChatConnection();

		return () => {
			closeAIAssistantChatConnection();
		};
	}, [
		closeAIAssistantChatConnection,
		openAIAssistantChatConnection,
		sessionKey,
	]);

	useEffect(() => {
		if (
			!chatbotExternalReferenceCode ||
			chatbotExternalReferenceCode ===
				subscribedChatbotExternalReferenceCodeRef.current ||
			chatMessageSentRef.current
		) {
			return;
		}

		closeAIAssistantChatConnection();

		eventSourceReference.current = null;

		openAIAssistantChatConnection();
	}, [
		chatbotExternalReferenceCode,
		closeAIAssistantChatConnection,
		openAIAssistantChatConnection,
	]);

	useEffect(() => {
		const handleOpen = (payload: {
			agentContext?: Record<string, unknown>;
			agentDefinitionExternalReferenceCode?: string;
			context?: ChatContext;
			expanded?: boolean;
			message?: string;
		}) => {
			onOpenRequestedRef.current?.({
				expanded: payload?.expanded ?? true,
			});

			runtimeContextRef.current = payload?.context ?? {};

			if (payload?.context) {
				contextRef.current = {
					...contextRef.current,
					...payload.context,
				};
			}

			if (payload?.agentDefinitionExternalReferenceCode) {
				startAgent({
					agentContext: payload.agentContext ?? {},
					agentDefinitionExternalReferenceCode:
						payload.agentDefinitionExternalReferenceCode,
					text: payload.message ?? '',
				});
			}
			else if (payload?.message) {
				sendMessage(payload.message);
			}
		};

		Liferay.on('openAIAssistantChat', handleOpen);

		return () => {
			Liferay.detach('openAIAssistantChat', handleOpen);
		};
	}, [sendMessage, startAgent]);

	useEffect(() => {
		const handleCategorize = (payload: CategorizeEventPayload) => {
			onOpenRequestedRef.current?.();

			setMessages((previousMessages) => {
				const categorizationMessage = {
					categorization: payload,
					sender: 'assistant',
					text: '',
				};

				if (payload.suppressUserMessage) {
					return [...previousMessages, categorizationMessage];
				}

				return [
					...previousMessages,
					{
						sender: 'user',
						text:
							payload.agent ===
							ECategorizationAgent.AUTO_CATEGORIZE
								? Liferay.Language.get('add-categories')
								: Liferay.Language.get('generate-tags'),
					},
					categorizationMessage,
				];
			});
		};

		Liferay.on(CATEGORIZE_EVENT, handleCategorize);

		return () => {
			Liferay.detach(CATEGORIZE_EVENT, handleCategorize);
		};
	}, []);

	return {
		contextRef,
		feedbackGiven,
		fileUploadSelectorRef,
		getContextRef,
		giveThumbsUp,
		isGenerating:
			isGenerating ||
			!!generatingAgents.length ||
			!!generatingBalloons.length ||
			revealing,
		lastMessageRef,
		markFeedbackGiven,
		message,
		messages,
		messagesContainerRef,
		onAction,
		progressMessage,
		reportContext,
		revealingAnswer,
		revealingAnswerRef,
		runtimeContextRef,
		scrollToBottom,
		sendMessage,
		setBalloonGenerating,
		setIsGenerating,
		setMessage,
		setReportContext,
		sourceLanguageIdRef,
	};
}
