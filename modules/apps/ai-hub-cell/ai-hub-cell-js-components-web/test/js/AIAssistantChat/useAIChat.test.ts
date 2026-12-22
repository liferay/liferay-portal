/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, renderHook, waitFor} from '@testing-library/react';

import {
	createEventSource,
	postChatByExternalReferenceCodeMessage,
} from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/api';
import useAIChat from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/useAIChat';
import postAgentInstance from '../../../src/main/resources/META-INF/resources/js/utils/postAgentInstance';

jest.mock(
	'../../../src/main/resources/META-INF/resources/js/AIAssistantChat/api',
	() => ({
		createEventSource: jest.fn(() => Promise.resolve(null)),
		postChatByExternalReferenceCodeMessage: jest.fn(() =>
			Promise.resolve()
		),
	})
);

jest.mock(
	'../../../src/main/resources/META-INF/resources/js/utils/postAgentInstance',
	() => jest.fn(() => Promise.resolve())
);

const mockCreateEventSource = createEventSource as jest.MockedFunction<
	typeof createEventSource
>;
const mockPostAgentInstance = postAgentInstance as jest.MockedFunction<
	typeof postAgentInstance
>;
const mockPostChat =
	postChatByExternalReferenceCodeMessage as jest.MockedFunction<
		typeof postChatByExternalReferenceCodeMessage
	>;

describe('useAIChat', () => {
	beforeEach(() => {
		mockCreateEventSource.mockReset();
		mockCreateEventSource.mockResolvedValue(null as never);
		mockPostAgentInstance.mockReset();
		mockPostAgentInstance.mockResolvedValue(undefined as never);
		mockPostChat.mockReset();
		mockPostChat.mockResolvedValue(undefined as never);
	});

	function getLiferayHandler(name: string) {
		return (Liferay.on as jest.Mock).mock.calls
			.filter(([eventName]) => eventName === name)
			.at(-1)?.[1];
	}

	async function renderSubscribed() {
		const listeners: Record<string, (event: {data: string}) => void> = {};

		const fakeEventSource = {
			addEventListener: jest.fn(
				(type: string, handler: (event: {data: string}) => void) => {
					listeners[type] = handler;
				}
			),
			close: jest.fn(),
			emit(type: string, data: string) {
				listeners[type]?.({data});
			},
		};

		mockCreateEventSource.mockResolvedValue(fakeEventSource as never);

		const {result} = renderHook(() =>
			useAIChat({instructionDefinitionScope: ''})
		);

		await act(async () => {});

		await act(async () => {
			fakeEventSource.emit('Subscribe', 'reference-1');
		});

		return {fakeEventSource, result};
	}

	it('answers a message sent with no connection with an error', async () => {
		const {result} = renderHook(() =>
			useAIChat({instructionDefinitionScope: ''})
		);

		await act(async () => {});

		let sent;

		await act(async () => {
			sent = await result.current.sendMessage('Tag this article');
		});

		expect(sent).toBe(false);
		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'Tag this article'},
			expect.objectContaining({error: true, sender: 'assistant'}),
		]);
		expect(result.current.isGenerating).toBe(false);
		expect(Liferay.Util.openToast).toHaveBeenCalledWith(
			expect.objectContaining({type: 'danger'})
		);
		expect(mockPostChat).not.toHaveBeenCalled();
	});

	it('answers a message with an error when the request fails', async () => {
		mockPostChat.mockRejectedValue(new Error('Request failed'));

		const {result} = await renderSubscribed();

		let sent;

		await act(async () => {
			sent = await result.current.sendMessage('Tag this article');
		});

		expect(sent).toBe(false);
		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'Tag this article'},
			expect.objectContaining({error: true, sender: 'assistant'}),
		]);
		expect(result.current.isGenerating).toBe(false);
	});

	it('answers an open request with no connection with an error', async () => {
		const {result} = renderHook(() =>
			useAIChat({instructionDefinitionScope: ''})
		);

		await act(async () => {});

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 3, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
				message: 'add-categories',
			});
		});

		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'add-categories'},
			expect.objectContaining({error: true, sender: 'assistant'}),
		]);
		expect(result.current.isGenerating).toBe(false);
		expect(mockPostAgentInstance).not.toHaveBeenCalled();
	});

	it('closes a subscription that opens after it was replaced', async () => {
		const fakeEventSource1 = createFakeEventSource();
		const fakeEventSource2 = createFakeEventSource();

		let resolveEventSource1: (value: never) => void = () => {};

		mockCreateEventSource
			.mockReturnValueOnce(
				new Promise((resolve) => {
					resolveEventSource1 = resolve;
				})
			)
			.mockResolvedValueOnce(fakeEventSource2 as never);

		const {rerender} = renderWithChatbot();

		rerender({chatbotExternalReferenceCode: 'chatbot-1'});

		await act(async () => {});

		await act(async () => {
			resolveEventSource1(fakeEventSource1 as never);
		});

		expect(fakeEventSource1.close).toHaveBeenCalled();
		expect(fakeEventSource1.addEventListener).not.toHaveBeenCalled();
		expect(fakeEventSource2.close).not.toHaveBeenCalled();
	});

	it('keeps the generating indicator until every balloon has finished', async () => {
		const {result} = renderHook(() =>
			useAIChat({instructionDefinitionScope: ''})
		);

		await act(async () => {});

		act(() => {
			result.current.setBalloonGenerating('balloon-1', true);
			result.current.setBalloonGenerating('balloon-2', true);
		});

		expect(result.current.isGenerating).toBe(true);

		act(() => {
			result.current.setBalloonGenerating('balloon-1', false);
		});

		expect(result.current.isGenerating).toBe(true);

		act(() => {
			result.current.setBalloonGenerating('balloon-2', false);
		});

		expect(result.current.isGenerating).toBe(false);
	});

	it('keeps the generating indicator until every started agent answers', async () => {
		const {fakeEventSource, result} = await renderSubscribed();

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 3, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
			});
			handleOpen({
				agentContext: {count: 5, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_TAG_CONTENT',
			});
		});

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({
					agentDefinitionExternalReferenceCodes: [
						'L_CATEGORIZE_CONTENT',
					],
					data: 'Select the categories to add',
				})
			);
		});

		expect(result.current.isGenerating).toBe(true);

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({
					agentDefinitionExternalReferenceCodes: ['L_TAG_CONTENT'],
					data: 'Select the tags to add',
				})
			);
		});

		await waitFor(() => {
			expect(result.current.isGenerating).toBe(false);
		});
	});

	function createFakeEventSource() {
		const listeners: Record<string, (event: {data: string}) => void> = {};

		return {
			addEventListener: jest.fn(
				(type: string, handler: (event: {data: string}) => void) => {
					listeners[type] = handler;
				}
			),
			close: jest.fn(),
			emit(type: string, data: string) {
				listeners[type]?.({data});
			},
		};
	}

	function renderWithChatbot(chatbotExternalReferenceCode?: string) {
		return renderHook(
			(props: {chatbotExternalReferenceCode?: string}) =>
				useAIChat({
					chatbotExternalReferenceCode:
						props.chatbotExternalReferenceCode,
					instructionDefinitionScope: '',
				}),
			{initialProps: {chatbotExternalReferenceCode}}
		);
	}

	it('keeps the generating indicator while another agent works after a question is answered', async () => {
		const {fakeEventSource, result} = await renderSubscribed();

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 3, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
			});
			handleOpen({
				agentContext: {count: 5, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_TAG_CONTENT',
			});
		});

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({
					agentDefinitionExternalReferenceCodes: ['L_TAG_CONTENT'],
					data: 'Select the tags to add',
				})
			);
		});

		act(() => {
			result.current.setIsGenerating(true);
		});

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({
					agentDefinitionExternalReferenceCodes: ['L_TAG_CONTENT'],
					data: 'I have added 5 tags to your content',
				})
			);
		});

		expect(result.current.isGenerating).toBe(true);

		act(() => {
			result.current.setIsGenerating(false);
		});

		expect(result.current.isGenerating).toBe(true);

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({
					agentDefinitionExternalReferenceCodes: [
						'L_CATEGORIZE_CONTENT',
					],
					data: 'Select the categories to add',
				})
			);
		});

		await waitFor(() => {
			expect(result.current.isGenerating).toBe(false);
		});
	});

	it('keeps the subscription when the chatbot changes after a message is sent', async () => {
		const fakeEventSource = createFakeEventSource();

		mockCreateEventSource.mockResolvedValue(fakeEventSource as never);

		const {rerender, result} = renderWithChatbot('chatbot-1');

		await act(async () => {});

		await act(async () => {
			fakeEventSource.emit('Subscribe', 'reference-1');
		});

		await act(async () => {
			await result.current.sendMessage('Hello');
		});

		rerender({chatbotExternalReferenceCode: 'chatbot-2'});

		await act(async () => {});

		expect(mockCreateEventSource).toHaveBeenCalledTimes(1);
		expect(fakeEventSource.close).not.toHaveBeenCalled();
	});

	it('keeps the subscription when the chatbot is cleared', async () => {
		const fakeEventSource = createFakeEventSource();

		mockCreateEventSource.mockResolvedValue(fakeEventSource as never);

		const {rerender} = renderWithChatbot('chatbot-1');

		await act(async () => {});

		rerender({chatbotExternalReferenceCode: undefined});

		await act(async () => {});

		expect(mockCreateEventSource).toHaveBeenCalledTimes(1);
		expect(fakeEventSource.close).not.toHaveBeenCalled();
	});

	it('reports success when the request is accepted', async () => {
		const {result} = await renderSubscribed();

		let sent;

		await act(async () => {
			sent = await result.current.sendMessage('Tag this article');
		});

		expect(sent).toBe(true);
		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'Tag this article'},
		]);
	});

	describe('revealed answers', () => {
		beforeEach(() => {
			jest.useFakeTimers();
		});

		afterEach(() => {
			jest.restoreAllMocks();
			jest.useRealTimers();
		});

		function emitAnswer(
			fakeEventSource: {emit: (type: string, data: string) => void},
			data: object
		) {
			act(() => {
				fakeEventSource.emit('Chat Message Sent', JSON.stringify(data));
			});
		}

		function reveal() {
			act(() => {
				jest.advanceTimersByTime(5000);
			});
		}

		function tick() {
			act(() => {
				jest.advanceTimersByTime(67);
			});
		}

		it('replaces the revealed text with the error when the request fails', async () => {
			const {fakeEventSource, result} = await renderSubscribed();

			emitAnswer(fakeEventSource, {data: 'Here are your blogs'});

			tick();

			act(() => {
				fakeEventSource.emit(
					'Agent Invocation Failed',
					JSON.stringify({data: 'Something went wrong'})
				);
			});

			expect(result.current.messages).toEqual([
				{
					error: true,
					sender: 'assistant',
					text: 'Something went wrong',
				},
			]);
			expect(result.current.revealingAnswer).toBeNull();
		});

		it('reveals an answer gradually and completes it when the reveal ends', async () => {
			const {fakeEventSource, result} = await renderSubscribed();

			await act(async () => {
				await result.current.sendMessage('Generate two blogs');
			});

			emitAnswer(fakeEventSource, {data: 'Here are your blogs'});

			expect(result.current.isGenerating).toBe(true);
			expect(result.current.messages).toHaveLength(1);
			expect(result.current.revealingAnswer).toEqual({text: ''});

			tick();

			expect(result.current.isGenerating).toBe(true);
			expect(result.current.messages).toHaveLength(1);
			expect(result.current.revealingAnswer).not.toBeNull();

			reveal();

			expect(result.current.isGenerating).toBe(false);
			expect(result.current.messages.at(-1)?.text).toBe(
				'Here are your blogs'
			);
			expect(result.current.revealingAnswer).toBeNull();
		});

		it('shows a component answer whole', async () => {
			const {fakeEventSource, result} = await renderSubscribed();

			emitAnswer(fakeEventSource, {
				component: {options: [], type: 'select'},
				type: 'component',
			});

			expect(result.current.messages).toHaveLength(1);
			expect(result.current.revealingAnswer).toBeNull();
		});

		it.each([
			[
				'content drafts',
				{
					data: '- [A blog](http://localhost:8080/c/cms/edit_content_item?externalReferenceCode=a-blog)',
				},
			],
			[
				'field values',
				{
					agentDefinitionExternalReferenceCodes: [
						'L_GENERATE_FIELD_VALUE',
					],
					data: '{"title": "A title"}',
				},
			],
			[
				'fragment code',
				{
					agentDefinitionExternalReferenceCodes: ['L_EDIT_FRAGMENT'],
					data: '{"html": "<div></div>", "summary": "A summary"}',
				},
			],
		])('shows the %s answer whole', async (_, answer) => {
			const {fakeEventSource, result} = await renderSubscribed();

			emitAnswer(fakeEventSource, answer);

			expect(result.current.messages).toHaveLength(1);
			expect(result.current.revealingAnswer).toBeNull();
		});

		it('shows the answer whole when another answer arrives', async () => {
			const {fakeEventSource, result} = await renderSubscribed();

			emitAnswer(fakeEventSource, {data: 'The first answer'});

			tick();

			emitAnswer(fakeEventSource, {data: 'The second answer'});

			expect(
				result.current.messages.map((message) => message.text)
			).toEqual(['The first answer']);
			expect(result.current.revealingAnswer).toEqual({text: ''});

			reveal();

			expect(
				result.current.messages.map((message) => message.text)
			).toEqual(['The first answer', 'The second answer']);
		});

		it('shows the answer whole while the tab is hidden', async () => {
			const {fakeEventSource, result} = await renderSubscribed();

			jest.spyOn(document, 'hidden', 'get').mockReturnValue(true);

			emitAnswer(fakeEventSource, {data: 'Here are your blogs'});

			tick();

			expect(result.current.messages.at(-1)?.text).toBe(
				'Here are your blogs'
			);
			expect(result.current.revealingAnswer).toBeNull();
		});
	});

	it('shows no progress message when the event cannot be read', async () => {
		const {fakeEventSource, result} = await renderSubscribed();

		await act(async () => {
			await result.current.sendMessage('Generate two blogs');
		});

		await act(async () => {
			fakeEventSource.emit('Progress Updated', 'invalid');
		});

		expect(result.current.isGenerating).toBe(true);
		expect(result.current.progressMessage).toBeNull();
	});

	it('shows the progress message of the running node until the answer arrives', async () => {
		const {fakeEventSource, result} = await renderSubscribed();

		await act(async () => {
			await result.current.sendMessage('Generate two blogs');
		});

		await act(async () => {
			fakeEventSource.emit(
				'Progress Updated',
				JSON.stringify({data: 'Get Taxonomy Categories'})
			);
		});

		expect(result.current.progressMessage).toBe('Get Taxonomy Categories');

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({data: 'Here are your blogs'})
			);
		});

		expect(result.current.progressMessage).toBeNull();
	});

	it('starts the agent of an open request on the chat subscription', async () => {
		const {result} = await renderSubscribed();

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 3, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
				message: 'add-categories',
			});
		});

		expect(mockPostAgentInstance).toHaveBeenCalledWith({
			agent: 'L_CATEGORIZE_CONTENT',
			context: {count: 3, entries: '[{"id": 30}]'},
			sseEventSinkKey: 'reference-1',
		});
		expect(mockPostChat).not.toHaveBeenCalled();
		expect(result.current.isGenerating).toBe(true);
		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'add-categories'},
		]);
	});

	it('starts the agent of an open request without a message and adds no user message', async () => {
		const {result} = await renderSubscribed();

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 5, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
			});
		});

		expect(mockPostAgentInstance).toHaveBeenCalledWith({
			agent: 'L_CATEGORIZE_CONTENT',
			context: {count: 5, entries: '[{"id": 30}]'},
			sseEventSinkKey: 'reference-1',
		});
		expect(result.current.isGenerating).toBe(true);
		expect(result.current.messages).toEqual([]);
	});

	it('stops the generating indicator at a message that names no agent', async () => {
		const {fakeEventSource, result} = await renderSubscribed();

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 3, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
			});
			handleOpen({
				agentContext: {count: 5, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_TAG_CONTENT',
			});
		});

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({data: 'An unexpected error occurred'})
			);
		});

		await waitFor(() => {
			expect(result.current.isGenerating).toBe(false);
		});
	});

	it('stops the generating indicator at the answer of an agent started after a failed one', async () => {
		const {fakeEventSource, result} = await renderSubscribed();

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		mockPostAgentInstance.mockRejectedValueOnce(
			new Error('Request failed')
		);

		await act(async () => {
			handleOpen({
				agentContext: {count: 3, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
			});
		});

		await act(async () => {
			handleOpen({
				agentContext: {count: 5, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_TAG_CONTENT',
			});
		});

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({
					agentDefinitionExternalReferenceCodes: ['L_TAG_CONTENT'],
					data: 'Select the tags to add',
				})
			);
		});

		await waitFor(() => {
			expect(result.current.isGenerating).toBe(false);
		});
	});

	it('subscribes again when the chatbot changes before a message is sent', async () => {
		const fakeEventSource1 = createFakeEventSource();
		const fakeEventSource2 = createFakeEventSource();

		mockCreateEventSource
			.mockResolvedValueOnce(fakeEventSource1 as never)
			.mockResolvedValueOnce(fakeEventSource2 as never);

		const {rerender, result} = renderWithChatbot();

		await act(async () => {});

		await act(async () => {
			fakeEventSource1.emit('Subscribe', 'reference-1');
		});

		rerender({chatbotExternalReferenceCode: 'chatbot-1'});

		await act(async () => {});

		expect(mockCreateEventSource).toHaveBeenLastCalledWith('chatbot-1');
		expect(fakeEventSource1.close).toHaveBeenCalled();

		await act(async () => {
			fakeEventSource2.emit('Subscribe', 'reference-2');
		});

		await act(async () => {
			await result.current.sendMessage('Hello');
		});

		expect(mockPostChat).toHaveBeenCalledWith(
			expect.objectContaining({
				chatbotExternalReferenceCode: 'chatbot-1',
				eventSourceReference: 'reference-2',
			})
		);
	});

	it('subscribes with the chatbot', async () => {
		renderWithChatbot('chatbot-1');

		await act(async () => {});

		expect(mockCreateEventSource).toHaveBeenCalledTimes(1);
		expect(mockCreateEventSource).toHaveBeenCalledWith('chatbot-1');
	});
});
