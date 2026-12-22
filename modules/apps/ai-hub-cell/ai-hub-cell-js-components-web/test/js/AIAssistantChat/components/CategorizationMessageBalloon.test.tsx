/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, fireEvent, render, screen} from '@testing-library/react';
import React from 'react';

import '@testing-library/jest-dom';

import CategorizationMessageBalloon from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/components/CategorizationMessageBalloon';
import {CATEGORIZE_EVENT} from '../../../../src/main/resources/META-INF/resources/js/Categorization/events';
import {getCandidateCategories} from '../../../../src/main/resources/META-INF/resources/js/Categorization/services/getCandidateCategories';
import {getExistingTags} from '../../../../src/main/resources/META-INF/resources/js/Categorization/services/getExistingTags';
import {ECategorizationAgent} from '../../../../src/main/resources/META-INF/resources/js/Categorization/types';

jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/Categorization/services/getCandidateCategories'
);
jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/Categorization/services/getExistingTags'
);

const mockGetCandidateCategories =
	getCandidateCategories as jest.MockedFunction<
		typeof getCandidateCategories
	>;
const mockGetExistingTags = getExistingTags as jest.MockedFunction<
	typeof getExistingTags
>;

function fireCategorizeEvent(payload: {agent: string; targets?: string[]}) {
	const detachedHandlers = (Liferay.detach as jest.Mock).mock.calls.map(
		([, handler]) => handler
	);

	(Liferay.on as jest.Mock).mock.calls
		.filter(
			([name, handler]) =>
				name === CATEGORIZE_EVENT && !detachedHandlers.includes(handler)
		)
		.forEach(([, handler]) => handler(payload));
}

function mockPendingExistingTags() {
	let resolveExistingTags!: (existingTags: string[]) => void;

	mockGetExistingTags.mockReturnValue(
		new Promise((resolve) => {
			resolveExistingTags = resolve;
		})
	);

	return resolveExistingTags;
}

describe('CategorizationMessageBalloon', () => {
	let setBalloonGenerating: jest.Mock;

	beforeEach(() => {
		mockGetCandidateCategories.mockReset();
		mockGetExistingTags.mockReset();

		setBalloonGenerating = jest.fn();

		(Liferay.detach as jest.Mock).mockClear();
		(Liferay.fire as jest.Mock).mockClear();
		(Liferay.on as jest.Mock).mockClear();
	});

	afterEach(() => {
		(Liferay.Language.get as jest.Mock).mockImplementation(
			(key: string) => key
		);
	});

	it('clears the shared state when it unmounts while loading', async () => {
		mockPendingExistingTags();

		let unmount!: () => void;

		await act(async () => {
			unmount = render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Culture']}
				/>
			).unmount;
		});

		expect(setBalloonGenerating).toHaveBeenLastCalledWith(
			expect.any(String),
			true
		);

		act(() => {
			unmount();
		});

		expect(setBalloonGenerating).toHaveBeenLastCalledWith(
			expect.any(String),
			false
		);
	});

	it('counts only the suggestions left after dismissing in the confirmation', async () => {
		(Liferay.Language.get as jest.Mock).mockImplementation((key: string) =>
			key === 'great-i-have-added-x-tags-to-your-content'
				? 'Great! I have added {0} tags to your content.'
				: key
		);

		mockGetExistingTags.mockResolvedValue([]);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Culture', 'Tradition']}
				/>
			);
		});

		fireEvent.click(screen.getAllByRole('button', {name: 'remove'})[0]);

		expect(screen.queryByText('Culture')).not.toBeInTheDocument();

		fireEvent.click(screen.getByRole('button', {name: 'add-tags'}));

		expect(
			screen.getByText(/Great! I have added 1 tags/)
		).toBeInTheDocument();
	});

	it('counts only the tags not already on the content in the confirmation', async () => {
		(Liferay.Language.get as jest.Mock).mockImplementation((key: string) =>
			key === 'great-i-have-added-x-tags-to-your-content'
				? 'Great! I have added {0} tags to your content.'
				: key
		);

		mockGetExistingTags.mockResolvedValue(['Japan']);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					currentTagNames={['Japan']}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Japan', 'Culture', 'Tradition']}
				/>
			);
		});

		expect(screen.queryByText('Japan')).not.toBeInTheDocument();

		fireEvent.click(screen.getByRole('button', {name: 'add-tags'}));

		expect(
			screen.getByText(/Great! I have added 2 tags/)
		).toBeInTheDocument();
		expect(screen.queryByText(/added 3 tags/)).not.toBeInTheDocument();
	});

	it('excludes already-attached categories from the confirmation count', async () => {
		(Liferay.Language.get as jest.Mock).mockImplementation((key: string) =>
			key === 'great-i-have-added-x-categories-to-your-content'
				? 'Great! I have added {0} categories to your content.'
				: key
		);

		mockGetCandidateCategories.mockResolvedValue([
			{id: 39001, name: 'International', vocabulary: 'Travel'},
			{id: 39002, name: 'Roadtrip', vocabulary: 'Travel'},
		]);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.AUTO_CATEGORIZE}
					cmsGroupId={20124}
					currentCategoryIds={[39001]}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['International', 'Roadtrip']}
				/>
			);
		});

		expect(screen.queryByText('International')).not.toBeInTheDocument();

		fireEvent.click(screen.getByRole('button', {name: 'add-categories'}));

		expect(
			screen.getByText(/Great! I have added 1 categories/)
		).toBeInTheDocument();
	});

	it('fires the commit event with the resolved categories', async () => {
		mockGetCandidateCategories.mockResolvedValue([
			{id: 39001, name: 'International', vocabulary: 'Travel'},
		]);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.AUTO_CATEGORIZE}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['International']}
				/>
			);
		});

		fireEvent.click(screen.getByRole('button', {name: 'add-categories'}));

		expect(Liferay.fire).toHaveBeenCalledWith(
			'cms:aiAssistant:commit',
			expect.objectContaining({
				agent: 'L_AUTO_CATEGORIZE',
				scopeId: 555,
				suggestions: [{id: 39001, name: 'International'}],
			})
		);
	});

	it('ignores case when counting new tags in the confirmation', async () => {
		(Liferay.Language.get as jest.Mock).mockImplementation((key: string) =>
			key === 'great-i-have-added-x-tags-to-your-content'
				? 'Great! I have added {0} tags to your content.'
				: key
		);

		mockGetExistingTags.mockResolvedValue(['japan']);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					currentTagNames={['japan']}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Japan', 'Culture']}
				/>
			);
		});

		fireEvent.click(screen.getByRole('button', {name: 'add-tags'}));

		expect(
			screen.getByText(/Great! I have added 1 tags/)
		).toBeInTheDocument();
	});

	it('keeps a loading balloon when the new call is for the other agent', async () => {
		mockPendingExistingTags();

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Culture']}
				/>
			);
		});

		await act(async () => {
			fireCategorizeEvent({
				agent: 'L_AUTO_CATEGORIZE',
				targets: ['Travel'],
			});
		});

		expect(setBalloonGenerating).toHaveBeenLastCalledWith(
			expect.any(String),
			true
		);
		expect(
			screen.queryByText('this-request-was-replaced-by-a-newer-one')
		).not.toBeInTheDocument();
	});

	it('keeps a loading balloon when the new call names no targets', async () => {
		mockPendingExistingTags();

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Culture']}
				/>
			);
		});

		await act(async () => {
			fireCategorizeEvent({agent: 'L_GENERATE_TAGS'});
		});

		expect(setBalloonGenerating).toHaveBeenLastCalledWith(
			expect.any(String),
			true
		);
		expect(
			screen.queryByText('this-request-was-replaced-by-a-newer-one')
		).not.toBeInTheDocument();
	});

	it('keeps the suggestions of a balloon that already answered', async () => {
		mockGetExistingTags.mockResolvedValue([]);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Culture']}
				/>
			);
		});

		await act(async () => {
			fireCategorizeEvent({
				agent: 'L_GENERATE_TAGS',
				targets: ['Temples'],
			});
		});

		expect(screen.getByText('Culture')).toBeInTheDocument();
	});

	it('leaves the shared state alone when it unmounts after loading', async () => {
		mockGetExistingTags.mockResolvedValue([]);

		let unmount!: () => void;

		await act(async () => {
			unmount = render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Culture']}
				/>
			).unmount;
		});

		setBalloonGenerating.mockClear();

		act(() => {
			unmount();
		});

		expect(setBalloonGenerating).not.toHaveBeenCalled();
	});

	it('marks unknown tag targets as new and known ones as existing', async () => {
		mockGetExistingTags.mockResolvedValue(['japan']);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['kayaking', 'Japan']}
				/>
			);
		});

		expect(screen.getByText('kayaking')).toBeInTheDocument();
		expect(screen.getByText('japan')).toBeInTheDocument();
		expect(screen.queryByText('Japan')).not.toBeInTheDocument();
		expect(
			screen.getByText('i-found-x-existing-tags-and-suggest-x-new-tags')
		).toBeInTheDocument();
	});

	it('reports a replaced request when a new call to the same agent opens', async () => {
		const resolveExistingTags = mockPendingExistingTags();

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Culture']}
				/>
			);
		});

		await act(async () => {
			fireCategorizeEvent({
				agent: 'L_GENERATE_TAGS',
				targets: ['Temples'],
			});
		});

		expect(
			screen.getByText('this-request-was-replaced-by-a-newer-one')
		).toBeInTheDocument();
		expect(setBalloonGenerating).toHaveBeenLastCalledWith(
			expect.any(String),
			false
		);

		await act(async () => {
			resolveExistingTags([]);
		});

		expect(
			screen.getByText('this-request-was-replaced-by-a-newer-one')
		).toBeInTheDocument();
		expect(screen.queryByText('Culture')).not.toBeInTheDocument();
	});

	it('reports loading through the shared state instead of its own indicator', async () => {
		const resolveExistingTags = mockPendingExistingTags();

		let container!: HTMLElement;

		await act(async () => {
			({container} = render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.GENERATE_TAGS}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Culture']}
				/>
			));
		});

		expect(container).toBeEmptyDOMElement();
		expect(setBalloonGenerating).toHaveBeenLastCalledWith(
			expect.any(String),
			true
		);

		await act(async () => {
			resolveExistingTags([]);
		});

		expect(screen.getByText('Culture')).toBeInTheDocument();
		expect(setBalloonGenerating).toHaveBeenLastCalledWith(
			expect.any(String),
			false
		);
	});

	it('resolves a named category target regardless of case', async () => {
		mockGetCandidateCategories.mockResolvedValue([
			{id: 39001, name: 'Fishing', vocabulary: 'Topic'},
			{id: 39002, name: 'Travel', vocabulary: 'Topic'},
		]);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.AUTO_CATEGORIZE}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['fishing']}
				/>
			);
		});

		expect(screen.getByText('Fishing')).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: 'add-categories'})
		).toBeInTheDocument();
	});

	it('shows the empty state when a category target does not match', async () => {
		mockGetCandidateCategories.mockResolvedValue([
			{id: 39002, name: 'Travel', vocabulary: 'Topic'},
		]);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.AUTO_CATEGORIZE}
					cmsGroupId={20124}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['Fishing']}
				/>
			);
		});

		expect(
			screen.getByText(
				'i-have-not-found-any-matching-categories-what-would-you-like-to-do'
			)
		).toBeInTheDocument();
	});

	it('shows the empty state when the targets name only applied categories', async () => {
		mockGetCandidateCategories.mockResolvedValue([
			{id: 39001, name: 'International', vocabulary: 'Travel'},
			{id: 39002, name: 'Roadtrip', vocabulary: 'Travel'},
		]);

		await act(async () => {
			render(
				<CategorizationMessageBalloon
					agent={ECategorizationAgent.AUTO_CATEGORIZE}
					cmsGroupId={20124}
					currentCategoryIds={[39001, 39002]}
					scopeId={555}
					setBalloonGenerating={setBalloonGenerating}
					targets={['International', 'Roadtrip']}
				/>
			);
		});

		expect(
			screen.getByText(
				'i-have-not-found-any-matching-categories-what-would-you-like-to-do'
			)
		).toBeInTheDocument();
		expect(
			screen.queryByRole('button', {name: 'add-categories'})
		).not.toBeInTheDocument();
	});
});
