/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';

// eslint-disable-next-line
import {checkAccessibility} from '@liferay/layout-js-components-web/test/__lib__/index';
import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React, {useState} from 'react';

import CommentsPanel from '../../../../../src/main/resources/META-INF/resources/js/content_editor/components/panels/CommentsPanel';
import CommentService, {
	Comment,
} from '../../../../../src/main/resources/META-INF/resources/js/content_editor/services/CommentService';
import {mockFetch} from '../../../__mocks__/frontend-js-web';

jest.mock(
	'../../../../../src/main/resources/META-INF/resources/js/content_editor/services/CommentService',
	() => ({
		__esModule: true,
		default: {
			addComment: jest.fn(),
			deleteComment: jest.fn(),
			editComment: jest.fn(),
			getComments: jest.fn(),
		},
	})
);

jest.mock('@ckeditor/ckeditor5-react', () => {
	const {useEffect, useRef} = jest.requireActual('react');

	return {
		CKEditor: ({onChange, onReady}: any) => {
			const mockEditorRef = useRef({
				focus: jest.fn(),
				getData: jest.fn().mockReturnValue('mocked data'),
				on: jest.fn(),
				setData: jest.fn(),
				ui: {view: {}},
			});

			useEffect(() => {
				onReady(mockEditorRef.current);
			}, [onReady]);

			return (
				<input
					aria-label="Mocked CKEditor"
					onChange={(event) => {
						if (onChange) {
							onChange(event, mockEditorRef.current);
						}
					}}
				/>
			);
		},
	};
});

const initialComments: Comment[] = [
	{
		author: {
			fullName: 'Test User 1',
			portraitURL: '',
			userId: '1',
		},
		body: 'Parent comment',
		children: [
			{
				author: {
					fullName: 'Test User 2',
					portraitURL: '',
					userId: '2',
				},
				body: 'Child comment',
				children: [],
				className: 'Z7P6',
				commentId: '2',
				dateDescription: '55 Seconds Ago',
				edited: false,
				hasDeletePermission: true,
				hasUpdatePermission: true,
				negativeVotes: 0,
				positiveVotes: 0,
				ratingsClassName:
					'com.liferay.message.boards.model.MBDiscussion',
				rootComment: true,
				thumbDown: false,
				thumbUp: false,
			},
		],
		className: 'Z7P5',
		commentId: '1',
		dateDescription: '18 Seconds Ago',
		edited: false,
		hasDeletePermission: true,
		hasUpdatePermission: true,
		negativeVotes: 0,
		positiveVotes: 0,
		ratingsClassName: 'com.liferay.message.boards.model.MBDiscussion',
		rootComment: true,
		thumbDown: false,
		thumbUp: false,
	},
];

const renderComponent = (
	addCommentURL = 'addCommentURL',
	readOnly = false,
	comments = initialComments,
	emptyStateDescription?: string
) => {
	const Component = () => {
		const [currentComments, setCurrentComments] = useState(comments);

		return (
			<CommentsPanel
				addCommentURL={addCommentURL}
				comments={currentComments}
				deleteCommentURL="deleteCommentURL"
				editCommentURL="editCommentURL"
				editorConfig={{}}
				emptyStateDescription={emptyStateDescription}
				getCommentsURL="getCommentsURL"
				onUpdateComments={setCurrentComments}
				readOnly={readOnly}
			/>
		);
	};

	return render(<Component />);
};

const closeToast = async () => {
	await userEvent.click(screen.getByRole('button', {name: 'close'}));
};

describe('CommentsPanel', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('renders CommentsPanel', async () => {
		const {container} = renderComponent();

		await checkAccessibility({context: container});
	});

	it('hides the comment actions, reply, and ratings when read only', () => {
		renderComponent('addCommentURL', true);

		expect(screen.getByText('Parent comment')).toBeInTheDocument();
		expect(screen.getByText('Child comment')).toBeInTheDocument();

		expect(screen.queryByTitle('actions')).not.toBeInTheDocument();
		expect(screen.queryByText('delete')).not.toBeInTheDocument();
		expect(screen.queryByText('edit')).not.toBeInTheDocument();
		expect(screen.queryByText('reply')).not.toBeInTheDocument();
		expect(
			screen.queryByTitle('rate-this-as-good')
		).not.toBeInTheDocument();
		expect(screen.queryByTitle('rate-this-as-bad')).not.toBeInTheDocument();
	});

	it('tells that there are no comments with the description given by the caller', () => {
		renderComponent('', true, [], 'Comments are closed.');

		expect(screen.getByText('Comments are closed.')).toBeInTheDocument();
		expect(
			screen.getByText('there-are-no-comments-yet')
		).toBeInTheDocument();
	});

	it('tells only that there are no comments when read only without a description', () => {
		renderComponent('', true, []);

		expect(
			screen.queryByText('Sorry, there are no results found')
		).not.toBeInTheDocument();
		expect(
			screen.getByText('there-are-no-comments-yet')
		).toBeInTheDocument();
		expect(
			screen.queryByText('you-do-not-have-permission-to-add-comments')
		).not.toBeInTheDocument();
	});

	it('tells that there are no comments without the permission message when comments can be added', () => {
		renderComponent('addCommentURL', false, []);

		expect(screen.getByText('add-comment')).toBeInTheDocument();
		expect(
			screen.queryByText('Sorry, there are no results found')
		).not.toBeInTheDocument();
		expect(
			screen.getByText('there-are-no-comments-yet')
		).toBeInTheDocument();
		expect(
			screen.queryByText('you-do-not-have-permission-to-add-comments')
		).not.toBeInTheDocument();
	});

	it('does not tell that there are no comments when there are comments', () => {
		renderComponent();

		expect(screen.getByText('Parent comment')).toBeInTheDocument();
		expect(
			screen.queryByText('there-are-no-comments-yet')
		).not.toBeInTheDocument();
	});

	it('does not tell that there are no comments while they are loading', async () => {
		let resolveComments: (value: {data: Comment[]}) => void = () => {};

		(CommentService.getComments as jest.Mock).mockReturnValue(
			new Promise((resolve) => {
				resolveComments = resolve;
			})
		);

		render(
			<CommentsPanel
				addCommentURL="addCommentURL"
				deleteCommentURL="deleteCommentURL"
				editCommentURL="editCommentURL"
				editorConfig={{}}
				getCommentsURL="getCommentsURL"
			/>
		);

		expect(
			screen.queryByText('there-are-no-comments-yet')
		).not.toBeInTheDocument();

		resolveComments({data: []});

		expect(
			await screen.findByText('there-are-no-comments-yet')
		).toBeInTheDocument();
	});

	it('does not tell that there are no comments while the comments of another item are loading', async () => {
		(CommentService.getComments as jest.Mock).mockImplementation(
			({url}: {url: string}) =>
				url === 'getCommentsURL1'
					? Promise.resolve({data: []})
					: new Promise(() => {})
		);

		const props = {
			addCommentURL: 'addCommentURL',
			deleteCommentURL: 'deleteCommentURL',
			editCommentURL: 'editCommentURL',
			editorConfig: {},
		};

		const {rerender} = render(
			<CommentsPanel {...props} getCommentsURL="getCommentsURL1" />
		);

		expect(
			await screen.findByText('there-are-no-comments-yet')
		).toBeInTheDocument();

		rerender(<CommentsPanel {...props} getCommentsURL="getCommentsURL2" />);

		expect(
			screen.queryByText('there-are-no-comments-yet')
		).not.toBeInTheDocument();
	});

	it('does not show the comments of the previous item while the comments of another item are loading', async () => {
		(CommentService.getComments as jest.Mock).mockImplementation(
			({url}: {url: string}) =>
				url === 'getCommentsURL1'
					? Promise.resolve({data: initialComments})
					: new Promise(() => {})
		);

		const props = {
			addCommentURL: 'addCommentURL',
			deleteCommentURL: 'deleteCommentURL',
			editCommentURL: 'editCommentURL',
			editorConfig: {},
		};

		const {rerender} = render(
			<CommentsPanel {...props} getCommentsURL="getCommentsURL1" />
		);

		expect(await screen.findByText('Parent comment')).toBeInTheDocument();

		rerender(<CommentsPanel {...props} getCommentsURL="getCommentsURL2" />);

		expect(screen.queryByText('Parent comment')).not.toBeInTheDocument();
	});

	it('does not tell that there are no comments when they cannot be loaded', async () => {
		const error = 'Unexpected error loading the comments';

		(CommentService.getComments as jest.Mock).mockResolvedValue({
			data: null,
			error,
		});

		render(
			<CommentsPanel
				addCommentURL="addCommentURL"
				deleteCommentURL="deleteCommentURL"
				editCommentURL="editCommentURL"
				editorConfig={{}}
				getCommentsURL="getCommentsURL"
			/>
		);

		expect(await screen.findByText(error)).toBeInTheDocument();
		expect(
			screen.queryByText('there-are-no-comments-yet')
		).not.toBeInTheDocument();

		await closeToast();
	});

	it('tells that there are no comments after deleting the last one', async () => {
		(CommentService.deleteComment as jest.Mock).mockResolvedValue({
			data: {},
		});

		renderComponent('addCommentURL', false, [
			{...initialComments[0], children: []},
		]);

		expect(
			screen.queryByText('there-are-no-comments-yet')
		).not.toBeInTheDocument();

		await userEvent.click(screen.getByTitle('actions'));
		await userEvent.click(screen.getByText('delete'));

		expect(
			await screen.findByText('there-are-no-comments-yet')
		).toBeInTheDocument();
		expect(screen.queryByText('Parent comment')).not.toBeInTheDocument();

		await closeToast();
	});

	it('hides the edit action when the comment cannot be updated', async () => {
		renderComponent('addCommentURL', false, [
			{...initialComments[0], children: [], hasUpdatePermission: false},
		]);

		await userEvent.click(screen.getByTitle('actions'));

		expect(screen.getByText('delete')).toBeInTheDocument();
		expect(screen.queryByText('edit')).not.toBeInTheDocument();
	});

	it('deletes the child comment', async () => {
		(CommentService.deleteComment as jest.Mock).mockResolvedValue({
			data: {},
		});

		renderComponent();

		expect(screen.getByText('Parent comment')).toBeInTheDocument;
		expect(screen.getByText('Child comment')).toBeInTheDocument;

		await userEvent.click(screen.getAllByText('delete')[1]);

		await waitFor(() => {
			expect(CommentService.deleteComment).toHaveBeenCalledWith(
				expect.objectContaining({
					commentId: '2',
					url: 'deleteCommentURL',
				})
			);

			expect(
				screen.getByText('your-comment-has-been-deleted')
			).toBeInTheDocument();
		});

		await closeToast();

		expect(screen.getByText('Parent comment')).toBeInTheDocument;
		expect(screen.queryByText('Child comment')).not.toBeInTheDocument;
	});

	it('deletes the parent comment', async () => {
		(CommentService.deleteComment as jest.Mock).mockResolvedValue({
			data: {},
		});

		renderComponent();

		expect(screen.getByText('Parent comment')).toBeInTheDocument;
		expect(screen.getByText('Child comment')).toBeInTheDocument;

		await userEvent.click(screen.getAllByText('delete')[0]);

		await waitFor(() => {
			expect(CommentService.deleteComment).toHaveBeenCalledWith(
				expect.objectContaining({
					commentId: '1',
					url: 'deleteCommentURL',
				})
			);

			expect(
				screen.getByText('your-comment-has-been-deleted')
			).toBeInTheDocument();
		});

		await closeToast();

		expect(screen.queryByText('Parent comment')).not.toBeInTheDocument;
		expect(screen.queryByText('Child comment')).toBeInTheDocument;
	});

	it('shows a toast with the error when the request to delete a comment fails', async () => {
		const error = 'Unexpected error deleting a comment';

		(CommentService.deleteComment as jest.Mock).mockResolvedValue({
			error,
		});

		renderComponent();

		await userEvent.click(screen.getAllByText('delete')[0]);

		await waitFor(() => {
			expect(CommentService.deleteComment).toHaveBeenCalledWith(
				expect.objectContaining({
					commentId: '1',
					url: 'deleteCommentURL',
				})
			);

			expect(screen.getByText(error)).toBeInTheDocument();
		});

		await closeToast();
	});

	it('Votes when the thumb up button is pressed', async () => {
		renderComponent();

		const thumbUpButton = screen.getAllByTitle('rate-this-as-good')[0];

		await userEvent.click(thumbUpButton);

		expect(mockFetch).toHaveBeenCalledWith('/c/portal/rate_entry', {
			body: expect.objectContaining({score: 1}),
			method: 'POST',
		});
	});

	it('Votes when the thumb down button is pressed', async () => {
		renderComponent();

		const thumbDownButton = screen.getAllByTitle('rate-this-as-bad')[0];

		await userEvent.click(thumbDownButton);

		expect(mockFetch).toHaveBeenCalledWith('/c/portal/rate_entry', {
			body: expect.objectContaining({score: 0}),
			method: 'POST',
		});
	});

	it('Votes when the thumb down button is pressed on a comment rated by other users', async () => {
		renderComponent('addCommentURL', false, [
			{
				...initialComments[0],
				children: [],
				negativeVotes: 1,
				positiveVotes: 1,
				thumbDown: false,
				thumbUp: false,
			},
		]);

		const thumbDownButton = screen.getByTitle(/this-as-bad$/);

		expect(thumbDownButton).toHaveAttribute('aria-pressed', 'false');

		await userEvent.click(thumbDownButton);

		expect(mockFetch).toHaveBeenCalledWith('/c/portal/rate_entry', {
			body: expect.objectContaining({score: 0}),
			method: 'POST',
		});
	});

	it('Votes when the thumb up button is pressed on a comment rated by another user', async () => {
		renderComponent('addCommentURL', false, [
			{
				...initialComments[0],
				children: [],
				positiveVotes: 1,
				thumbDown: false,
				thumbUp: false,
			},
		]);

		const thumbUpButton = screen.getByTitle(/this-as-good$/);

		expect(thumbUpButton).toHaveAttribute('aria-pressed', 'false');

		await userEvent.click(thumbUpButton);

		expect(mockFetch).toHaveBeenCalledWith('/c/portal/rate_entry', {
			body: expect.objectContaining({
				className: 'com.liferay.message.boards.model.MBDiscussion',
				score: 1,
			}),
			method: 'POST',
		});
	});

	it('Removes the vote when the thumb up button is pressed on a comment rated by the current user', async () => {
		renderComponent('addCommentURL', false, [
			{
				...initialComments[0],
				children: [],
				positiveVotes: 1,
				thumbDown: false,
				thumbUp: true,
			},
		]);

		const thumbUpButton = screen.getByTitle(/this-as-good$/);

		expect(thumbUpButton).toHaveAttribute('aria-pressed', 'true');

		await userEvent.click(thumbUpButton);

		expect(mockFetch).toHaveBeenCalledWith('/c/portal/rate_entry', {
			body: expect.objectContaining({score: -1}),
			method: 'POST',
		});
	});

	describe('when the vote of the current user is notified', () => {
		let fireSpy: jest.SpyInstance;
		let onSpy: jest.SpyInstance;

		beforeEach(() => {
			const listeners = new Map<
				string | string[],
				(event?: unknown) => void
			>();

			fireSpy = jest
				.spyOn(Liferay, 'fire')
				.mockImplementation((type, context) =>
					listeners.get(type)?.(context)
				);
			onSpy = jest
				.spyOn(Liferay, 'on')
				.mockImplementation((events, callback) => {
					if (callback) {
						listeners.set(events, callback);
					}

					return {detach: () => 0};
				});
		});

		afterEach(() => {
			fireSpy.mockRestore();
			onSpy.mockRestore();
		});

		it('keeps the vote after opening and closing the reply editor', async () => {
			renderComponent('addCommentURL', false, [
				{...initialComments[0], children: []},
			]);

			await userEvent.click(screen.getByTitle('rate-this-as-good'));

			await userEvent.click(screen.getByText('reply'));

			await userEvent.click(
				within(screen.getByRole('article')).getByText('cancel')
			);

			const thumbUpButton = screen.getByTitle(/this-as-good$/);

			expect(thumbUpButton).toHaveAttribute('aria-pressed', 'true');
			expect(thumbUpButton).toHaveAttribute('value', '1');
		});

		it('keeps the vote of a reply after deleting its parent comment', async () => {
			(CommentService.deleteComment as jest.Mock).mockResolvedValue({
				data: {},
			});

			renderComponent();

			await userEvent.click(screen.getAllByTitle('rate-this-as-bad')[0]);

			await userEvent.click(screen.getAllByText('delete')[0]);

			await waitFor(() => {
				expect(
					screen.queryByText('Parent comment')
				).not.toBeInTheDocument();
			});

			await closeToast();

			const thumbDownButton = screen.getByTitle(/this-as-bad$/);

			expect(thumbDownButton).toHaveAttribute('aria-pressed', 'true');
			expect(thumbDownButton).toHaveAttribute('value', '1');
		});
	});

	it('Adds a new comment and fires the messagePosted event', async () => {
		const addCommentSpy = jest
			.spyOn(CommentService, 'addComment')
			.mockResolvedValue({
				data: {
					author: {
						fullName: 'Test User',
						portraitURL: '',
						userId: '1',
					},
					body: 'mocked data',
					children: [],
					className: 'com.liferay.portal.kernel.model.Comment',
					commentId: '345',
					dateDescription: 'Just now',
					edited: false,
					hasDeletePermission: true,
					hasUpdatePermission: true,
					negativeVotes: 0,
					positiveVotes: 0,
					ratingsClassName:
						'com.liferay.message.boards.model.MBDiscussion',
					rootComment: true,
					thumbDown: false,
					thumbUp: false,
				},
				error: null,
			});
		const addCommentURL = 'http://addCommentURL?classPK=123';
		const liferayFireSpy = jest.spyOn(Liferay, 'fire');

		renderComponent(addCommentURL);

		await userEvent.type(
			screen.getByLabelText('Mocked CKEditor'),
			'Test comment'
		);

		await userEvent.click(screen.getByRole('button', {name: /save/i}));

		await waitFor(() => {
			expect(addCommentSpy).toHaveBeenCalledWith(
				expect.objectContaining({
					content: 'mocked data',
					url: addCommentURL,
				})
			);

			expect(liferayFireSpy).toHaveBeenCalledWith(
				'messagePosted',
				expect.objectContaining({
					classPK: '123',
					commentId: 345,
					text: 'mocked data',
				})
			);
		});
	});

	it('fetches comments if they are not provided as props', async () => {
		(CommentService.getComments as jest.Mock).mockResolvedValue({
			data: initialComments,
		});

		render(
			<CommentsPanel
				addCommentURL="addCommentURL"
				deleteCommentURL="deleteCommentURL"
				editCommentURL="editCommentURL"
				editorConfig={{}}
				getCommentsURL="getCommentsURL"
			/>
		);

		await waitFor(() => {
			expect(CommentService.getComments).toHaveBeenCalledWith({
				url: 'getCommentsURL',
			});
		});

		expect(screen.getByText('Parent comment')).toBeInTheDocument();
		expect(screen.getByText('Child comment')).toBeInTheDocument();
	});

	it('tells that the highlighted comment is no longer available when it does not exist', async () => {
		render(
			<CommentsPanel
				addCommentURL="addCommentURL"
				comments={initialComments}
				deleteCommentURL="deleteCommentURL"
				editCommentURL="editCommentURL"
				editorConfig={{}}
				getCommentsURL="getCommentsURL"
				highlightedCommentId="3"
			/>
		);

		expect(screen.getByText('info')).toBeInTheDocument();
		expect(
			screen.getByText('this-comment-is-no-longer-available')
		).toBeInTheDocument();

		await userEvent.click(screen.getByRole('button', {name: 'Close'}));

		expect(
			screen.queryByText('this-comment-is-no-longer-available')
		).not.toBeInTheDocument();
	});

	it('shows a toast instead of telling that the highlighted comment is no longer available when the comments cannot be loaded', async () => {
		const error = 'Unexpected error loading the comments';

		(CommentService.getComments as jest.Mock).mockResolvedValue({
			data: null,
			error,
		});

		render(
			<CommentsPanel
				addCommentURL="addCommentURL"
				deleteCommentURL="deleteCommentURL"
				editCommentURL="editCommentURL"
				editorConfig={{}}
				getCommentsURL="getCommentsURL"
				highlightedCommentId="1"
			/>
		);

		await waitFor(() => {
			expect(screen.getByText(error)).toBeInTheDocument();
		});

		expect(
			screen.queryByText('this-comment-is-no-longer-available')
		).not.toBeInTheDocument();
	});

	it('does not tell that the highlighted comment is no longer available when it is a reply', () => {
		Element.prototype.scrollIntoView = jest.fn();

		render(
			<CommentsPanel
				addCommentURL="addCommentURL"
				comments={initialComments}
				deleteCommentURL="deleteCommentURL"
				editCommentURL="editCommentURL"
				editorConfig={{}}
				getCommentsURL="getCommentsURL"
				highlightedCommentId="2"
			/>
		);

		expect(
			screen.queryByText('this-comment-is-no-longer-available')
		).not.toBeInTheDocument();
	});
});
