/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, renderHook} from '@testing-library/react-hooks';

import {createCategorizationEventSource} from '../../../src/main/resources/META-INF/resources/js/Categorization/api';
import {ECategorizationAgent} from '../../../src/main/resources/META-INF/resources/js/Categorization/types';
import useCategorizationAgent from '../../../src/main/resources/META-INF/resources/js/Categorization/useCategorizationAgent';
import postAgentInstance from '../../../src/main/resources/META-INF/resources/js/utils/postAgentInstance';

jest.mock(
	'../../../src/main/resources/META-INF/resources/js/Categorization/api'
);
jest.mock(
	'../../../src/main/resources/META-INF/resources/js/utils/postAgentInstance'
);

const mockCreateEventSource =
	createCategorizationEventSource as jest.MockedFunction<
		typeof createCategorizationEventSource
	>;
const mockPostAgentInstance = postAgentInstance as jest.MockedFunction<
	typeof postAgentInstance
>;

const CANDIDATES = [
	{id: 39001, name: 'International', vocabulary: 'Travel'},
	{id: 39002, name: 'Roadtrip', vocabulary: 'Travel'},
];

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

async function renderAgent(agent: ECategorizationAgent) {
	const fakeEventSource = createFakeEventSource();

	mockCreateEventSource.mockResolvedValue(fakeEventSource as never);

	let result;

	await act(async () => {
		({result} = renderHook(() => useCategorizationAgent(agent)));
	});

	return {fakeEventSource, result: result as never};
}

describe('useCategorizationAgent', () => {
	beforeEach(() => {
		mockCreateEventSource.mockReset();
		mockPostAgentInstance.mockReset();
		mockPostAgentInstance.mockResolvedValue(undefined);
	});

	it('closes the channel after a result and opens a fresh one per run', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'Japan article',
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		await act(async () => {
			fakeEventSource.emit(
				'L_AUTO_CATEGORIZE',
				JSON.stringify({
					data: '{"suggestions":[{"id":39001,"confidence":0.9}]}',
					nodeName: 'llm',
				})
			);
		});

		expect(fakeEventSource.close).toHaveBeenCalledTimes(1);
		expect(mockCreateEventSource).toHaveBeenCalledTimes(1);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'Another article',
			});
		});

		expect(mockCreateEventSource).toHaveBeenCalledTimes(2);
	});

	it('defers the invoke until the subscribe event arrives', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.GENERATE_TAGS
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				content: 'x',
				scopeId: 48850,
			});
		});

		expect(mockPostAgentInstance).not.toHaveBeenCalled();

		await act(async () => {
			fakeEventSource.emit('Subscribe', 'sink-2');
		});

		expect(mockPostAgentInstance).toHaveBeenCalledWith(
			expect.objectContaining({
				agent: 'L_GENERATE_TAGS',
				context: expect.objectContaining({
					spaceId: 48850,
				}),
				sseEventSinkKey: 'sink-2',
			})
		);
	});

	it('excludes the applied categories when resolving explicit targets', async () => {
		const {result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		act(() => {
			(
				result as {current: {resolveTargets: Function}}
			).current.resolveTargets(
				{
					appliedCategoryIds: [39001],
					candidateCategories: [
						{
							id: 39001,
							name: 'International',
							vocabulary: 'Travel',
						},
						{id: 39002, name: 'Roadtrip', vocabulary: 'Travel'},
					],
					content: 'x',
				},
				['International', 'Roadtrip']
			);
		});

		expect(
			(result as {current: {suggestions: unknown[]}}).current.suggestions
		).toEqual([{id: 39002, name: 'Roadtrip'}]);
	});

	it('excludes the applied tags when resolving explicit targets', async () => {
		const {result} = await renderAgent(ECategorizationAgent.GENERATE_TAGS);

		act(() => {
			(
				result as {current: {resolveTargets: Function}}
			).current.resolveTargets(
				{
					appliedTags: ['japan'],
					content: 'x',
					existingTags: ['Japan'],
				},
				['Japan', 'kayaking']
			);
		});

		expect(
			(result as {current: {suggestions: unknown[]}}).current.suggestions
		).toEqual([{isNew: true, name: 'kayaking'}]);
	});

	it('invokes the agent when regenerating resolved targets', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		act(() => {
			(
				result as {current: {resolveTargets: Function}}
			).current.resolveTargets(
				{candidateCategories: CANDIDATES, content: 'x'},
				['International']
			);
		});

		await act(async () => {
			(result as {current: {regenerate: Function}}).current.regenerate([
				{id: 39001, name: 'International'},
			]);
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		expect(mockPostAgentInstance).toHaveBeenCalledWith(
			expect.objectContaining({
				context: expect.objectContaining({
					appliedCategories: JSON.stringify([39001]),
				}),
			})
		);
	});

	it('leaves out the space and the class name when they are not known', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				classNameId: -1,
				content: 'Japan article',
				scopeId: -1,
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		expect(mockPostAgentInstance).toHaveBeenCalledWith(
			expect.objectContaining({
				context: {
					appliedCategories: JSON.stringify([]),
					content: 'Japan article',
					count: 3,
				},
			})
		);
	});

	it('posts the space and the class name instead of the candidates and parses the suggestions', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				classNameId: 39164,
				content: 'Japan article',
				scopeId: 48850,
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		expect(mockPostAgentInstance).toHaveBeenCalledWith({
			agent: 'L_AUTO_CATEGORIZE',
			context: {
				appliedCategories: JSON.stringify([]),
				classNameId: 39164,
				content: 'Japan article',
				count: 3,
				spaceId: 48850,
			},
			sseEventSinkKey: 'sink-1',
		});

		expect((result as {current: {status: string}}).current.status).toBe(
			'loading'
		);

		await act(async () => {
			fakeEventSource.emit(
				'L_AUTO_CATEGORIZE',
				JSON.stringify({
					data: '```json\n{"suggestions":[{"id":39001,"name":"International","confidence":0.9}]}\n```',
					nodeName: 'llm',
				})
			);
		});

		expect(
			(result as {current: {status: string; suggestions: unknown[]}})
				.current
		).toMatchObject({
			status: 'ready',
			suggestions: [{id: 39001, name: 'International'}],
		});
	});

	it('regenerates without the categories of the previous rounds', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				content: 'Japan article',
				scopeId: 48850,
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		await act(async () => {
			(result as {current: {regenerate: Function}}).current.regenerate([
				{id: 39001, name: 'International'},
			]);
		});

		await act(async () => {
			(result as {current: {regenerate: Function}}).current.regenerate([
				{id: 39002, name: 'Roadtrip'},
			]);
		});

		expect(mockPostAgentInstance).toHaveBeenCalledTimes(3);
		expect(mockPostAgentInstance).toHaveBeenLastCalledWith(
			expect.objectContaining({
				context: expect.objectContaining({
					appliedCategories: JSON.stringify([39001, 39002]),
				}),
			})
		);

		await act(async () => {
			fakeEventSource.emit(
				'L_AUTO_CATEGORIZE',
				JSON.stringify({
					data: '{"suggestions":[{"id":39001,"name":"International"},{"id":39002,"name":"Roadtrip"},{"id":39003,"name":"Sightseeing"}]}',
					nodeName: 'llm',
				})
			);
		});

		expect(
			(result as {current: {suggestions: unknown[]}}).current.suggestions
		).toEqual([{id: 39003, name: 'Sightseeing'}]);
	});

	it('regenerates without the tags of the previous round regardless of case', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.GENERATE_TAGS
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				appliedTags: ['Japan'],
				content: 'x',
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		await act(async () => {
			(result as {current: {regenerate: Function}}).current.regenerate([
				{isNew: false, name: 'Culture'},
				{isNew: true, name: 'Kayaking'},
			]);
		});

		expect(mockPostAgentInstance).toHaveBeenLastCalledWith(
			expect.objectContaining({
				context: expect.objectContaining({
					appliedTags: JSON.stringify([
						'Japan',
						'Culture',
						'Kayaking',
					]),
				}),
			})
		);

		await act(async () => {
			fakeEventSource.emit(
				'L_GENERATE_TAGS',
				JSON.stringify({
					data: '{"suggestions":[{"name":"culture","isNew":false},{"name":"kayaking","isNew":true},{"name":"Travel","isNew":false}]}',
					nodeName: 'llm',
				})
			);
		});

		expect(
			(result as {current: {suggestions: unknown[]}}).current.suggestions
		).toEqual([{isNew: false, name: 'Travel'}]);
	});

	it('releases the connect latch and surfaces the error when the channel fails to open', async () => {
		const {result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		mockCreateEventSource.mockReset();
		mockCreateEventSource.mockRejectedValue(new Error('no channel'));

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'Japan article',
			});
		});

		expect(
			(result as {current: {error: string; status: string}}).current
		).toMatchObject({
			error: 'an-unexpected-error-occurred',
			status: 'error',
		});

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'Japan article',
			});
		});

		expect(mockCreateEventSource).toHaveBeenCalledTimes(2);
	});

	it('reports an empty status when nothing matches', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'unrelated',
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		await act(async () => {
			fakeEventSource.emit(
				'L_AUTO_CATEGORIZE',
				JSON.stringify({data: '{"suggestions":[]}', nodeName: 'llm'})
			);
		});

		expect((result as {current: {status: string}}).current.status).toBe(
			'empty'
		);
	});

	it('sends the applied tags and drops them from the suggestions regardless of case', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.GENERATE_TAGS
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				appliedTags: ['Japan'],
				content: 'x',
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		expect(mockPostAgentInstance).toHaveBeenCalledWith(
			expect.objectContaining({
				context: expect.objectContaining({
					appliedTags: JSON.stringify(['Japan']),
				}),
			})
		);

		await act(async () => {
			fakeEventSource.emit(
				'L_GENERATE_TAGS',
				JSON.stringify({
					data: '{"suggestions":[{"name":"japan","isNew":false},{"name":"Culture","isNew":false}]}',
					nodeName: 'llm',
				})
			);
		});

		expect(
			(result as {current: {suggestions: unknown[]}}).current.suggestions
		).toEqual([{isNew: false, name: 'Culture'}]);
	});

	it('sends the ids of the applied categories and drops them from the suggestions', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				appliedCategoryIds: [39001],
				content: 'Japan article',
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		expect(mockPostAgentInstance).toHaveBeenCalledWith(
			expect.objectContaining({
				context: expect.objectContaining({
					appliedCategories: JSON.stringify([39001]),
				}),
			})
		);

		await act(async () => {
			fakeEventSource.emit(
				'L_AUTO_CATEGORIZE',
				JSON.stringify({
					data: '{"suggestions":[{"id":39001,"name":"International","confidence":0.9},{"id":39002,"name":"Roadtrip","confidence":0.8}]}',
					nodeName: 'llm',
				})
			);
		});

		expect(
			(result as {current: {suggestions: unknown[]}}).current.suggestions
		).toEqual([{id: 39002, name: 'Roadtrip'}]);
	});

	it('stays stopped when the request fails after it was stopped', async () => {
		mockPostAgentInstance.mockRejectedValue(new Error('Request failed'));

		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'Japan article',
			});
		});

		act(() => {
			fakeEventSource.emit('Subscribe', 'sink-1');

			(result as {current: {stop: Function}}).current.stop();
		});

		await act(async () => {});

		expect((result as {current: {status: string}}).current).toMatchObject({
			status: 'stopped',
		});
	});

	it('surfaces an error when the stream fails', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'Japan article',
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		await act(async () => {
			fakeEventSource.emit('error', '');
		});

		expect((result as {current: {status: string}}).current).toMatchObject({
			status: 'error',
		});
		expect(fakeEventSource.close).toHaveBeenCalled();
	});

	it('surfaces the error when the channel is unavailable', async () => {
		const {result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		mockCreateEventSource.mockReset();
		mockCreateEventSource.mockResolvedValue(null);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'Japan article',
			});
		});

		expect(
			(result as {current: {error: string; status: string}}).current
		).toMatchObject({
			error: 'an-unexpected-error-occurred',
			status: 'error',
		});
	});

	it('surfaces the generic error on agent invocation failure', async () => {
		const {fakeEventSource, result} = await renderAgent(
			ECategorizationAgent.AUTO_CATEGORIZE
		);

		await act(async () => {
			(result as {current: {run: Function}}).current.run({
				candidateCategories: CANDIDATES,
				content: 'Japan article',
			});
		});

		act(() => fakeEventSource.emit('Subscribe', 'sink-1'));

		await act(async () => {
			fakeEventSource.emit(
				'Agent Invocation Failed',
				JSON.stringify({data: 'boom'})
			);
		});

		expect(
			(result as {current: {error: string; status: string}}).current
		).toMatchObject({
			error: 'an-unexpected-error-occurred',
			status: 'error',
		});
	});
});
