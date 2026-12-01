/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAlert from '@clayui/alert';
import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import {ClayDropDownWithItems} from '@clayui/drop-down';
import ClayIcon from '@clayui/icon';
import Sticker from '@clayui/sticker';
import classNames from 'classnames';
import {
	CKEditor5BalloonEditor,
	LiferayEditorConfig,
	TEditor,
} from 'frontend-editor-ckeditor-web';
import {openToast} from 'frontend-js-components-web';
import {escapeHTML} from 'frontend-js-web';
import {Ratings} from 'ratings-taglib';
import React, {useEffect, useRef, useState} from 'react';

import CommentService, {Comment} from '../../services/CommentService';
import getCommentMentionConfig from '../../utils/getCommentMentionConfig';
import MentionUserPicker from './MentionUserPicker';

import '../../../../css/components/CommentsPanel.scss';

const EVENT_RATINGS_VOTE = 'ratings:vote';
const SCORE_DOWN = 0;
const SCORE_UP = 1;

type Status = 'default' | 'edit' | 'reply';

export default function CommentsPanel({
	addCommentURL,
	comments: initialComments,
	deleteCommentURL,
	editCommentURL,
	editorConfig,
	getCommentsURL,
	getMentionUsersURL,
	highlightedCommentId,
	onUpdateComments,
	readOnly = false,
}: {
	addCommentURL: string;
	comments?: Comment[];
	deleteCommentURL: string;
	editCommentURL: string;
	editorConfig: LiferayEditorConfig;
	getCommentsURL: string;
	getMentionUsersURL?: string;
	highlightedCommentId?: string;
	onUpdateComments?: React.Dispatch<React.SetStateAction<Comment[]>>;
	readOnly?: boolean;
}) {
	const [fetchedComments, setFetchedComments] = useState<Comment[]>([]);
	const [commentNoLongerAvailable, setCommentNoLongerAvailable] = useState(
		() =>
			!!initialComments &&
			isCommentNoLongerAvailable(initialComments, highlightedCommentId)
	);

	const comments = initialComments ?? fetchedComments;
	const hasInitialComments = !!initialComments;
	const setComments = onUpdateComments ?? setFetchedComments;

	useEffect(() => {
		if (hasInitialComments) {
			return;
		}

		CommentService.getComments({
			url: getCommentsURL,
		}).then(({data, error}) => {
			if (error) {
				openToast({
					message: escapeHTML(error),
					type: 'danger',
				});

				return;
			}

			const comments = data ?? [];

			setFetchedComments(comments);
			setCommentNoLongerAvailable(
				isCommentNoLongerAvailable(comments, highlightedCommentId)
			);
		});
	}, [getCommentsURL, hasInitialComments, highlightedCommentId]);

	useEffect(() => {
		const handleVote = ({
			className,
			classPK,
			score,
		}: {
			className: string;
			classPK: string;
			score: number;
		}) => {
			const updateVote = (comments: Comment[]): Comment[] =>
				comments.map((comment) => {
					if (
						comment.commentId !== classPK ||
						comment.ratingsClassName !== className
					) {
						return comment.children?.length
							? {
									...comment,
									children: updateVote(comment.children),
								}
							: comment;
					}

					const thumbDown = score === SCORE_DOWN;
					const thumbUp = score === SCORE_UP;

					return {
						...comment,
						negativeVotes:
							comment.negativeVotes +
							Number(thumbDown) -
							Number(comment.thumbDown),
						positiveVotes:
							comment.positiveVotes +
							Number(thumbUp) -
							Number(comment.thumbUp),
						thumbDown,
						thumbUp,
					};
				});

			setComments(updateVote);
		};

		Liferay.on(EVENT_RATINGS_VOTE, handleVote);

		return () => Liferay.detach(EVENT_RATINGS_VOTE, handleVote);
	}, [setComments]);

	const deleteComment = async (
		commentId: string,
		parentCommentId?: string
	) => {
		const {error} = await CommentService.deleteComment({
			commentId,
			url: deleteCommentURL,
		});

		if (error) {
			openToast({
				message: error,
				type: 'danger',
			});

			return;
		}

		const filterComments = (comments: Comment[]) =>
			comments.filter((comment) => comment.commentId !== commentId);

		setComments((comments) => {
			if (parentCommentId) {
				return comments.map((comment) =>
					comment.commentId === parentCommentId
						? {
								...comment,
								children: filterComments(comment.children),
							}
						: comment
				);
			}
			else {
				const deletedComment = comments.find(
					(comment) => comment.commentId === commentId
				)!;

				let promotedChildren = deletedComment?.children ?? [];

				promotedChildren = promotedChildren.map(
					(children: Comment) => ({...children, rootComment: true})
				);

				return [...filterComments(comments), ...promotedChildren];
			}
		});

		openToast({
			message: Liferay.Language.get('your-comment-has-been-deleted'),
			type: 'success',
		});
	};

	const saveComment = async ({
		commentId = null,
		content,
		editor,
		parentCommentId = null,
		status = 'default',
	}: {
		commentId?: string | null;
		content: string;
		editor: TEditor;
		parentCommentId?: string | null;
		status?: Status;
	}) => {
		let errorMessage = null;
		let successMessage = Liferay.Language.get(
			'your-comment-has-been-posted'
		);

		if (status !== 'edit') {
			const {data, error} = await CommentService.addComment({
				content,
				parentCommentId,
				url: addCommentURL,
			});

			if (data) {
				setComments((comments) =>
					parentCommentId
						? comments.map((comment) =>
								comment.commentId === parentCommentId
									? {
											...comment,
											children: [
												...(comment?.children || []),
												data,
											],
										}
									: comment
							)
						: [...comments, data]
				);

				try {
					const classPK = new URL(
						addCommentURL,
						window.location.origin
					).searchParams.get('classPK');

					if (classPK) {
						Liferay.fire('messagePosted', {
							className: data.className,
							classPK,
							commentId: Number(data.commentId),
							externalReferenceCode: '',
							text: content,
						});
					}
				}
				catch (error) {}
			}
			else if (error) {
				errorMessage = error;
			}
		}
		else if (commentId) {
			const {data, error} = await CommentService.editComment({
				commentId,
				content,
				url: editCommentURL,
			});

			if (data) {
				const updateComments = (comments: Comment[]) =>
					comments.map((comment) =>
						comment.commentId === commentId
							? {
									...data,
									children: comment.children,
								}
							: comment
					);

				setComments((comments) =>
					parentCommentId
						? comments.map((comment) =>
								comment.commentId === parentCommentId
									? {
											...comment,
											children: updateComments(
												comment.children
											),
										}
									: comment
							)
						: updateComments(comments)
				);

				successMessage = Liferay.Language.get(
					'your-comment-has-been-edited'
				);
			}
			else if (error) {
				errorMessage = error;
			}
		}

		if (errorMessage) {
			openToast({
				message: errorMessage,
				type: 'danger',
			});
		}
		else {
			openToast({message: successMessage, type: 'success'});

			editor.setData('');
		}
	};

	return (
		<>
			{addCommentURL && (
				<div
					className={classNames('pb-2 px-3', {
						'border-bottom': comments.length,
					})}
				>
					<label>{Liferay.Language.get('add-comment')}</label>

					<CommentEditor
						editorConfig={editorConfig}
						getMentionUsersURL={getMentionUsersURL}
						onSave={(content, editor) =>
							saveComment({content, editor})
						}
					/>
				</div>
			)}

			{commentNoLongerAvailable && (
				<ClayAlert
					className="mx-3 my-3"
					displayType="info"
					onClose={() => setCommentNoLongerAvailable(false)}
					title={Liferay.Language.get('info')}
				>
					{Liferay.Language.get(
						'this-comment-is-no-longer-available'
					)}
				</ClayAlert>
			)}

			{comments.length ? (
				<ul className="p-0">
					{comments.map((comment, index) => (
						<CommentNode
							comment={comment}
							editorConfig={editorConfig}
							getMentionUsersURL={getMentionUsersURL}
							highlightedCommentId={highlightedCommentId}
							isLast={index === comments.length - 1}
							key={comment.commentId}
							onDeleteComment={deleteComment}
							onSaveComment={saveComment}
							readOnly={readOnly}
						/>
					))}
				</ul>
			) : null}
		</>
	);
}

function CommentNode({
	comment,
	editorConfig,
	getMentionUsersURL,
	highlightedCommentId,
	isLast,
	onDeleteComment,
	onSaveComment,
	parentCommentId,
	readOnly = false,
}: {
	comment: Comment;
	editorConfig: LiferayEditorConfig;
	getMentionUsersURL?: string;
	highlightedCommentId?: string;
	isLast: boolean;
	onDeleteComment: (
		commentId: string,
		parentCommentId?: string
	) => Promise<void>;
	onSaveComment: ({
		commentId,
		content,
		editor,
		parentCommentId,
		status,
	}: {
		commentId?: string;
		content: string;
		editor: TEditor;
		parentCommentId?: string;
		status: Status;
	}) => Promise<void>;
	parentCommentId?: string;
	readOnly?: boolean;
}) {
	const [highlighted, setHighlighted] = useState(
		String(comment.commentId) === highlightedCommentId
	);
	const [status, setStatus] = useState<Status>('default');
	const articleRef = useRef<HTMLElement>(null);
	const contentRef = useRef<HTMLDivElement>(null);

	useEffect(() => {
		if (!highlighted) {
			return;
		}

		contentRef.current?.scrollIntoView({block: 'center'});
		articleRef.current?.focus({preventScroll: true});

		const timeout = setTimeout(() => setHighlighted(false), 5000);

		return () => clearTimeout(timeout);
	}, [highlighted]);

	return (
		<>
			<li
				className={classNames('list-unstyled pl-3', {
					'border-bottom': comment.rootComment && !isLast,
					'pr-3 py-3': comment.rootComment,
				})}
			>
				<article
					aria-current={highlighted || undefined}
					className="comments-panel__comment"
					onKeyDown={(event) => {
						if (
							event.key === 'Tab' &&
							event.target === event.currentTarget
						) {
							event.stopPropagation();
						}
					}}
					ref={articleRef}
					tabIndex={-1}
				>
					<div
						className={classNames({
							'comments-panel__comment--highlighted ml-n3 pl-3':
								highlighted,
							'mr-n3 pr-3': highlighted && comment.rootComment,
						})}
						ref={contentRef}
					>
						<div className="autofit-padded autofit-row mb-1 pt-2">
							<div className="autofit-col pl-0">
								<Sticker shape="user-icon">
									{comment.author.portraitURL ? (
										<Sticker.Image
											alt=""
											src={comment.author.portraitURL}
										/>
									) : (
										<ClayIcon symbol="user" />
									)}
								</Sticker>
							</div>

							<header className="autofit-col autofit-col-expand">
								<span className="list-group-title">
									{comment.author.fullName}
								</span>

								<time className="list-group-text text-3">
									{comment.dateDescription}
								</time>
							</header>

							{!readOnly &&
								(comment.hasDeletePermission ||
									comment.hasUpdatePermission) && (
									<ClayDropDownWithItems
										items={[
											...(comment.hasUpdatePermission
												? [
														{
															label: Liferay.Language.get(
																'edit'
															),
															onClick: () =>
																setStatus(
																	'edit'
																),
															symbolLeft:
																'pencil',
														},
													]
												: []),
											...(comment.hasDeletePermission
												? [
														{
															label: Liferay.Language.get(
																'delete'
															),
															onClick: () =>
																onDeleteComment(
																	comment.commentId,
																	parentCommentId
																),
															symbolLeft: 'trash',
														},
													]
												: []),
										]}
										menuWidth="shrink"
										trigger={
											<ClayButtonWithIcon
												borderless
												displayType="secondary"
												monospaced
												size="xs"
												symbol="ellipsis-v"
												title={Liferay.Language.get(
													'actions'
												)}
											/>
										}
									/>
								)}
						</div>

						{status === 'edit' ? (
							<CommentEditor
								editorConfig={editorConfig!}
								getMentionUsersURL={getMentionUsersURL}
								initialData={comment.body}
								onCancel={() => setStatus('default')}
								onSave={async (content, editor) => {
									await onSaveComment({
										commentId: comment.commentId,
										content,
										editor,
										parentCommentId,
										status,
									});

									setStatus('default');
								}}
								status={status}
							/>
						) : (
							<div
								className="comments-panel__content text-3"
								dangerouslySetInnerHTML={{__html: comment.body}}
							/>
						)}
					</div>

					{comment.children?.length ? (
						<ul className="border-left border-secondary pl-0">
							{comment.children.map((child: Comment, index) => (
								<CommentNode
									comment={child}
									editorConfig={editorConfig}
									getMentionUsersURL={getMentionUsersURL}
									highlightedCommentId={highlightedCommentId}
									isLast={
										index === comment.children.length - 1
									}
									key={child.commentId}
									onDeleteComment={onDeleteComment}
									onSaveComment={onSaveComment}
									parentCommentId={comment.commentId}
									readOnly={readOnly}
								/>
							))}
						</ul>
					) : null}

					{!readOnly &&
						(status === 'reply' ? (
							<CommentEditor
								editorConfig={editorConfig}
								getMentionUsersURL={getMentionUsersURL}
								onCancel={() => setStatus('default')}
								onSave={async (content, editor) => {
									await onSaveComment({
										commentId: comment.commentId,
										content,
										editor,
										parentCommentId: comment.commentId,
										status,
									});

									setStatus('default');
								}}
								parentCommentId={comment.commentId}
								status={status}
							/>
						) : (
							<div
								className={classNames('d-flex ratings', {
									'mt-3': comment.children,
									'pb-2': !comment.rootComment,
								})}
							>
								{comment.rootComment ? (
									<ClayButton
										borderless
										displayType="secondary"
										onClick={() => setStatus('reply')}
										size="xs"
									>
										{Liferay.Language.get('reply')}
									</ClayButton>
								) : null}

								<Ratings
									className={comment.ratingsClassName}
									classPK={comment.commentId}
									enabled
									initialNegativeVotes={comment.negativeVotes}
									initialPositiveVotes={comment.positiveVotes}
									signedIn
									size="xs"
									thumbDown={comment.thumbDown}
									thumbUp={comment.thumbUp}
									type="thumbs"
								/>
							</div>
						))}
				</article>
			</li>
		</>
	);
}

function CommentEditor({
	editorConfig,
	getMentionUsersURL,
	initialData = '',
	onCancel,
	onSave,
	parentCommentId = null,
	status = 'default',
}: {
	editorConfig: LiferayEditorConfig;
	getMentionUsersURL?: string;
	initialData?: string;
	onCancel?: () => void;
	onSave: (content: string, editor: TEditor, status: Status) => Promise<void>;
	parentCommentId?: string | null;
	status?: Status;
}) {
	const [content, setContent] = useState<string>();
	const [disabled, setDisabled] = useState<boolean>(false);
	const [editor, setEditor] = useState<TEditor | null>(null);

	return (
		<>
			<CKEditor5BalloonEditor
				className="comments-panel__content form-control form-control-sm"
				config={{
					...(getMentionUsersURL
						? getCommentMentionConfig(editorConfig)
						: editorConfig),
					initialData,
					label: Liferay.Language.get('add-comment'),
					placeholder: Liferay.Language.get('type-your-comment-here'),
				}}
				onChange={(_, editor) => {
					setContent(editor.getData());
				}}
				onReady={(editor) => {
					setEditor(editor);

					if (parentCommentId) {
						editor.focus();
					}
				}}
			/>

			{editor && getMentionUsersURL && (
				<MentionUserPicker
					editor={editor}
					getMentionUsersURL={getMentionUsersURL}
				/>
			)}

			<div className="my-3">
				<ClayButton
					disabled={disabled}
					onClick={async () => {
						if (!content || !editor) {
							return;
						}

						setDisabled(true);

						await onSave(content, editor, status);

						setDisabled(false);
					}}
					size="sm"
				>
					{Liferay.Language.get('save')}
				</ClayButton>

				<ClayButton
					borderless
					className="ml-1"
					displayType="secondary"
					onClick={() => {
						editor?.setData('');

						onCancel?.();
					}}
					size="sm"
				>
					{Liferay.Language.get('cancel')}
				</ClayButton>
			</div>
		</>
	);
}

function isCommentAvailable(comments: Comment[], commentId: string): boolean {
	return comments.some(
		(comment) =>
			String(comment.commentId) === commentId ||
			isCommentAvailable(comment.children ?? [], commentId)
	);
}

function isCommentNoLongerAvailable(comments: Comment[], commentId?: string) {
	return !!commentId && !isCommentAvailable(comments, commentId);
}
