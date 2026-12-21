import * as API from 'shared/api';
import BasePage from 'settings/components/base-page/BasePage';
import Card from 'shared/components/Card';
import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import ClayLink from '@clayui/link';
import CrossPageSelect from 'shared/hoc/CrossPageSelect';
import Nav from 'shared/components/Nav';
import NoResultsDisplay, {
	getFormattedTitle,
} from 'shared/components/NoResultsDisplay';
import ConfirmationModal from 'shared/components/ConfirmationModal';
import InterestTopicsModal from 'shared/components/modals/InterestTopicsModal';
import React, {useState} from 'react';
import URLConstants from 'shared/util/url-constants';
import {
	ActionTypes,
	useSelectionContext,
	withSelectionProvider,
} from 'shared/context/selection';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {compose} from 'shared/hoc';
import {CREATE_DATE, createOrderIOMap, KEYWORD} from 'shared/util/pagination';
import {formatDateToTimeZone, getCustomDateFormat} from 'shared/util/date';
import {getDefinitions} from 'shared/util/breadcrumbs';
import {partition} from 'lodash';
import {Sizes} from 'shared/util/constants';
import {sub} from 'shared/util/lang';
import {UNAUTHORIZED_ACCESS} from 'shared/util/request';
import {useModal} from '@clayui/modal';
import {useQueryPagination} from 'shared/hooks/useQueryPagination';
import {useRequest} from 'shared/hooks/useRequest';
import {useTimeZone} from 'shared/hooks/useTimeZone';
import {usePageConfig} from 'shared/context/pageConfig';

const INITIAL_PAGE = 1;

interface IInterestTopicsProps {
	groupId: string;
}

const InterestTopics: React.FC<IInterestTopicsProps> = ({groupId}) => {
	const config = usePageConfig();

	const {currentUser, interestTopicsURL, ldpEnabled} = config;
	const {timeZoneId} = useTimeZone();
	const {selectedItems, selectionDispatch} = useSelectionContext();

	const {
		delta,
		onDeltaChange,
		onOrderIOMapChange,
		onPageChange,
		onQueryChange,
		orderIOMap,
		page,
		query,
	} = useQueryPagination({
		initialOrderIOMap: createOrderIOMap(KEYWORD),
	});

	const {data, error, loading, refetch} = useRequest({
		dataSourceFn: API.blockedKeywords.search,
		variables: {
			delta,
			groupId,
			orderIOMap,
			page,
			query,
		},
	});

	const handleInsertModal = () => {
		insertModal.onOpenChange(true);
	};

	const handleAddKeywords = (keywords: string[]) => {
		API.blockedKeywords
			.insertMany({groupId, keywords})
			.then((response) => {
				const [duplicate, nonDuplicate] = partition(
					response.items,
					({duplicate}) => duplicate
				);

				if (duplicate.length) {
					addAlert({
						alertType: Alert.Types.Default,
						message: `${duplicate
							.map(({keyword}) => keyword)
							.join(', ')} ${Liferay.Language.get(
							'already-belong-to-the-blocklist'
						)}`,
					});
				}

				if (nonDuplicate.length) {
					const nonDuplicatedMessage =
						nonDuplicate.length > 1
							? Liferay.Language.get(
									'x-keywords-added-to-the-blocklist'
								)
							: Liferay.Language.get(
									'x-keyword-added-to-the-blocklist'
								);

					addAlert({
						alertType: Alert.Types.Success,
						messageHTML: sub(
							Liferay.Util.escapeHTML(nonDuplicatedMessage),
							[`<b>${nonDuplicate.length}</b>`]
						) as string,
					});
				}

				refetch();

				insertModal.onOpenChange(false);
			})
			.catch(() => {
				addAlert({
					alertType: Alert.Types.Error,
					message: Liferay.Language.get('error'),
				});
			});
	};

	const deleteModal = useModal();
	const insertModal = useModal();

	const [keywordIdsToDelete, setKeywordIdsToDelete] = useState<string[]>([]);

	const handleDeleteKeyword = (ids: string[]) => () => {
		setKeywordIdsToDelete(ids);

		deleteModal.onOpenChange(true);
	};

	const renderNav = () => {
		if (selectedItems.isEmpty()) {
			return (
				<Nav>
					<Nav.Item>
						<ClayButton
							className="button-root nav-btn"
							displayType="primary"
							onClick={handleInsertModal}
						>
							{Liferay.Language.get('add-keyword')}
						</ClayButton>
					</Nav.Item>
				</Nav>
			);
		}
		else {
			return (
				<Nav>
					<ClayButton
						aria-label={Liferay.Language.get('delete')}
						borderless
						className="button-root nav-btn"
						displayType="secondary"
						onClick={handleDeleteKeyword(
							selectedItems.keySeq().toArray()
						)}
						outline
					>
						<ClayIcon className="icon-root" symbol="trash" />
					</ClayButton>
				</Nav>
			);
		}
	};

	const renderNoResults = () => {
		const authorized = currentUser.isAdmin();

		const connectMessage = authorized ? (
			<>
				{Liferay.Language.get('add-a-keyword-to-be-blocked')}

				<ClayLink
					className="d-block mb-3"
					href={URLConstants.InterestTopicsDocumentation}
					key="DOCUMENTATION"
					target="_blank"
				>
					{Liferay.Language.get('learn-more-about-interest-topics')}
				</ClayLink>
			</>
		) : (
			Liferay.Language.get(
				'please-contact-your-site-administrator-to-add-keywords'
			)
		);

		return query ? (
			<NoResultsDisplay
				icon={{symbol: 'star-o'}}
				title={getFormattedTitle(Liferay.Language.get('keywords'))}
			/>
		) : page > INITIAL_PAGE ? (
			<NoResultsDisplay
				title={Liferay.Language.get('page-was-not-found')}
			>
				<ClayLink
					button
					className="button-root"
					displayType="secondary"
					href={interestTopicsURL}
				>
					{Liferay.Language.get('back-to-interest-topics')}
				</ClayLink>
			</NoResultsDisplay>
		) : (
			<NoResultsDisplay
				description={connectMessage}
				icon={{
					border: false,
					size: Sizes.XXXLarge,
					symbol: 'ac_satellite',
				}}
				primary
				title={Liferay.Language.get('no-keywords-were-found')}
			/>
		);
	};

	const renderInlineRowActions = ({
		data: {id},
		itemsSelected,
	}: {
		data: {id: string};
		itemsSelected: boolean;
	}) => (
		<ClayButton
			aria-label={Liferay.Language.get('delete')}
			borderless
			className="button-root"
			disabled={itemsSelected}
			displayType="secondary"
			onClick={handleDeleteKeyword([id])}
			size="sm"
		>
			<ClayIcon className="icon-root" symbol="trash" />
		</ClayButton>
	);

	const renderPageDescription = () => (
		<>
			<p>
				{Liferay.Language.get(
					'approximates-what-topics-individuals-are-interested-in-based-on-their-interactions-with-registered-touchpoints'
				)}
				<br />
				{ldpEnabled
					? Liferay.Language.get(
							'liferay-data-platform-automatically-associates-registered-touchpoints-with-keywords-based-on-their-meta-tags-titles-and-descriptions'
						)
					: Liferay.Language.get(
							'liferay-analytics-cloud-automatically-associates-registered-touchpoints-with-keywords-based-on-their-meta-tags-titles-and-descriptions'
						)}
			</p>

			<div className="h4">
				{Liferay.Language.get('keywords-blocklist')}
			</div>
			<p>
				{ldpEnabled
					? Liferay.Language.get(
							'keywords-can-be-excluded-by-adding-them-to-a-blocklist-manage-the-keywords-that-you-dont-want-listed-in-liferay-data-platform-and-dont-want-them-to-be-used-to-generate-content-recommendation-in-liferay-dxp'
						)
					: Liferay.Language.get(
							'keywords-can-be-excluded-by-adding-them-to-a-blocklist-manage-the-keywords-that-you-dont-want-listed-in-liferay-analytics-cloud-and-dont-want-them-to-be-used-to-generate-content-recommendation-in-liferay-dxp'
						)}
			</p>
		</>
	);

	return (
		<>
			<BasePage
				breadcrumbItems={[
					getDefinitions(config),
					{
						active: true,
						label: Liferay.Language.get('interest-topics'),
					},
				]}
				key="interestTopicsPage"
				pageDescription={renderPageDescription()}
				pageTitle={Liferay.Language.get('interest-topics')}
			>
				<Card pageDisplay>
					<CrossPageSelect
						columns={[
							{
								accessor: KEYWORD,
								className: 'table-cell-expand',
								label: Liferay.Language.get('keyword'),
								title: true,
							},
							{
								accessor: CREATE_DATE,
								dataFormatter: (date: string) =>
									formatDateToTimeZone(
										date,
										getCustomDateFormat(),
										timeZoneId
									),
								label: Liferay.Language.get('added'),
							},
						]}
						delta={delta}
						entityLabel={Liferay.Language.get('keywords')}
						error={error}
						items={data?.items}
						loading={loading}
						maxLength={900}
						noResultsRenderer={renderNoResults()}
						onDeltaChange={onDeltaChange}
						onOrderIOMapChange={onOrderIOMapChange}
						onPageChange={onPageChange}
						onQueryChange={onQueryChange}
						orderIOMap={orderIOMap}
						page={page}
						query={query}
						renderInlineRowActions={
							currentUser.isAdmin()
								? renderInlineRowActions
								: null
						}
						renderNav={currentUser.isAdmin() ? renderNav : null}
						rowIdentifier="id"
						showCheckbox={currentUser.isAdmin()}
						total={data?.total}
					/>
				</Card>
			</BasePage>

			{insertModal.open && (
				<InterestTopicsModal
					className="insert-keywords-modal"
					observer={insertModal.observer}
					onClose={() => insertModal.onOpenChange(false)}
					onSubmit={handleAddKeywords}
				/>
			)}

			{deleteModal.open && (
				<ConfirmationModal
					message={sub(
						Liferay.Language.get(
							'are-you-sure-you-want-to-delete-x-keywords'
						),
						[
							<b key="confirmDeleteCount">
								{keywordIdsToDelete.length}
							</b>,
						],
						false
					)}
					observer={deleteModal.observer}
					onClose={() => deleteModal.onOpenChange(false)}
					onSubmit={() =>
						API.blockedKeywords
							.delete({
								groupId,
								ids: keywordIdsToDelete,
							})
							.then(() => {
								const deletedMessage =
									keywordIdsToDelete.length > 1
										? Liferay.Language.get(
												'x-keywords-have-been-deleted'
											)
										: Liferay.Language.get(
												'x-keyword-have-been-deleted'
											);

								addAlert({
									alertType: Alert.Types.Success,
									messageHTML: sub(
										Liferay.Util.escapeHTML(deletedMessage),
										[`<b>${keywordIdsToDelete.length}</b>`]
									) as string,
								});

								selectionDispatch?.({
									type: ActionTypes.ClearAll,
								});

								refetch();
							})
							.catch((err) =>
								addAlert({
									alertType: Alert.Types.Error,
									message:
										err.message === UNAUTHORIZED_ACCESS
											? Liferay.Language.get(
													'unauthorized-access'
												)
											: Liferay.Language.get('error'),
									timeout: false,
								})
							)
					}
					title={Liferay.Language.get('delete-keyword')}
					type="warning"
				/>
			)}
		</>
	);
};

export default compose<React.ComponentType<any>>(withSelectionProvider)(
	InterestTopics
);
