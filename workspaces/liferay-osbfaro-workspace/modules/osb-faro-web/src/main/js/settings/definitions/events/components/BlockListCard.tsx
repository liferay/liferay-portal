import BLOCKED_CUSTOM_EVENT_DEFINITIONS_QUERY, {
	BlockedCustomEventDefinitionsData,
	BlockedCustomEventDefinitionsVariables,
	HideBlockedCustomEventDefinitions,
	HideBlockedCustomEventDefinitionsData,
	HideBlockedCustomEventDefinitionsVariables,
	UnhideBlockedCustomEventDefinitions,
	UnhideBlockedCustomEventDefinitionsData,
} from '../queries/BlockedCustomEventDefinitionsQuery';
import Card from 'shared/components/Card';
import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import ClayLink from '@clayui/link';
import CrossPageSelect from 'shared/hoc/CrossPageSelect';
import Nav from 'shared/components/Nav';
import NoResultsDisplay from 'shared/components/NoResultsDisplay';
import HideEventsModal from 'shared/components/modals/HideEventsModal';
import React, {useState} from 'react';
import RowActions from 'shared/components/RowActions';
import URLConstants from 'shared/util/url-constants';
import {removeAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {
	BlockCustomEventDefinitionsData,
	BlockCustomEventDefinitionsVariables,
	UnblockCustomEventDefinitions,
} from 'event-analysis/queries/CustomEventDefinitions';
import {BlockedCustomEvent} from 'event-analysis/utils/types';
import {compose} from 'redux';
import {connect, ConnectedProps} from 'react-redux';
import {
	createOrderIOMap,
	getSortFromOrderIOMap,
	NAME,
} from 'shared/util/pagination';
import {eventListColumns} from 'shared/util/table-columns';
import {get} from 'lodash';
import {LIMIT_REACHED_ALERT_ID} from './constants';
import {OrderedMap} from 'immutable';
import {RootState} from 'shared/store';
import {setUriQueryValues} from 'shared/util/url';
import {Sizes} from 'shared/util/constants';
import {sub} from 'shared/util/lang';
import {useModal} from '@clayui/modal';
import {useMutation, useQuery} from '@apollo/client';
import {useQueryPagination} from 'shared/hooks/useQueryPagination';
import {
	useSelectionContext,
	withSelectionProvider,
} from 'shared/context/selection';
import {usePageConfig} from 'shared/context/pageConfig';
import {addAlert} from 'shared/util/alerts';

const EVENT_LIMIT_REACHED =
	/Processing request will exceed custom event definition limit/;

const connector = connect(
	(store: RootState, {groupId}: {groupId: string}) => ({
		timeZoneId: store.getIn([
			'projects',
			groupId,
			'data',
			'timeZone',
			'timeZoneId',
		]),
	}),
	{removeAlert}
);

type PropsFromRedux = ConnectedProps<typeof connector>;

interface IBlockListCardProps extends PropsFromRedux {
	groupId: string;
	timeZoneId: string;
}

const BlockListCard: React.FC<IBlockListCardProps> = ({timeZoneId}) => {
	const {currentUser, eventDefinitionsURL} = usePageConfig();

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
		initialOrderIOMap: createOrderIOMap(NAME),
	});

	const {data, error, loading, refetch} = useQuery<
		BlockedCustomEventDefinitionsData,
		BlockedCustomEventDefinitionsVariables
	>(BLOCKED_CUSTOM_EVENT_DEFINITIONS_QUERY, {
		fetchPolicy: 'network-only',
		variables: {
			keyword: query,
			page: page - 1,
			size: delta,
			sort: getSortFromOrderIOMap(
				orderIOMap
			) as BlockedCustomEventDefinitionsVariables['sort'],
		},
	});

	const [unblockCustomEventDefinitions] = useMutation<
		BlockCustomEventDefinitionsData,
		BlockCustomEventDefinitionsVariables
	>(UnblockCustomEventDefinitions);

	const [hideEventDefinitions] = useMutation<
		HideBlockedCustomEventDefinitionsData,
		HideBlockedCustomEventDefinitionsVariables
	>(HideBlockedCustomEventDefinitions, {
		onCompleted: ({
			hideBlockedEventDefinitions,
		}: {
			hideBlockedEventDefinitions: BlockedCustomEvent[];
		}) => {
			if (!selectedItems.isEmpty()) {
				selectionDispatch?.({
					payload: {
						items: hideBlockedEventDefinitions,
					},
					type: 'add',
				});
			}
		},
	});

	const [unhideEventDefinitions] = useMutation<
		UnhideBlockedCustomEventDefinitionsData,
		HideBlockedCustomEventDefinitionsVariables
	>(UnhideBlockedCustomEventDefinitions, {
		onCompleted: ({
			unhideBlockedEventDefinitions,
		}: {
			unhideBlockedEventDefinitions: BlockedCustomEvent[];
		}) => {
			if (!selectedItems.isEmpty()) {
				selectionDispatch?.({
					payload: {
						items: unhideBlockedEventDefinitions,
					},
					type: 'add',
				});
			}
		},
	});

	const hideModal = useModal();

	const [eventsToHide, setEventsToHide] = useState<BlockedCustomEvent[]>([]);

	const handleHideEvents = (events: BlockedCustomEvent[] = []) => {
		setEventsToHide(events);

		hideModal.onOpenChange(true);
	};

	const handleUnhideEvents = (events: BlockedCustomEvent[] = []) => {
		const hiddenEvents = events.filter(({hidden}) => hidden);

		const hiddenEventsCount = hiddenEvents.length;

		unhideEventDefinitions({
			variables: {
				eventDefinitionIds: events.map(({id}) => id),
			},
		})
			.then(() => {
				addAlert({
					alertType: Alert.Types.Success,
					message:
						hiddenEventsCount > 1
							? sub(
									Liferay.Language.get(
										'x-events-have-been-set-to-show'
									),
									[hiddenEventsCount]
								)
							: sub(
									Liferay.Language.get(
										'x-has-been-set-to-show'
									),
									[hiddenEvents[0].name]
								),
				});
			})
			.catch(() =>
				addAlert({
					alertType: Alert.Types.Error,
					message: Liferay.Language.get(
						'there-was-an-error-processing-your-request.-please-try-again'
					),
					timeout: false,
				})
			);
	};

	const handleUnblockEvents = (events: BlockedCustomEvent[] = []) => {
		const eventsCount = events.length;

		unblockCustomEventDefinitions({
			variables: {
				eventDefinitionIds: events.map(({id}) => id),
			},
		})
			.then(() => {
				selectionDispatch?.({
					type: 'clear-all',
				});

				const updatedPage = eventsCount > 1 ? 1 : Number(page);

				if (updatedPage !== Number(page)) {
					const orderParams = orderIOMap.first();

					const {field, sortOrder} = orderParams;

					Liferay.Util.navigate(
						setUriQueryValues(
							{
								field,
								page: updatedPage,
								sortOrder,
							},
							setUriQueryValues(
								{
									tab: 'block-list',
								},
								eventDefinitionsURL
							)
						)
					);
				}
				else {
					refetch();
				}

				addAlert({
					alertType: Alert.Types.Success,
					message:
						eventsCount > 1
							? sub(
									Liferay.Language.get(
										'x-events-have-been-returned-to-the-custom-event-list'
									),
									[eventsCount]
								)
							: sub(
									Liferay.Language.get(
										'x-has-been-returned-to-the-custom-event-list'
									),
									[events[0].name]
								),
				});

				removeAlert(LIMIT_REACHED_ALERT_ID);
			})
			.catch((err) => {
				let messageHTML = Liferay.Util.escapeHTML(
					Liferay.Language.get(
						'there-was-an-error-processing-your-request.-please-try-again'
					)
				);

				if (EVENT_LIMIT_REACHED.test(err.message)) {
					messageHTML = sub(
						Liferay.Util.escapeHTML(
							Liferay.Language.get(
								'your-workspace-is-over-the-event-limit.-please-remove-some-events-from-the-allow-list-to-continue.-visit-our-x-to-learn-more'
							)
						),
						[
							`<a class="link-primary" href="${URLConstants.DocumentationLink}" target="_blank">${Liferay.Util.escapeHTML(
								Liferay.Language.get(
									'documentation'
								).toLowerCase()
							)}</a>`,
						]
					) as string;
				}

				addAlert({
					alertType: Alert.Types.Error,
					id: LIMIT_REACHED_ALERT_ID,
					messageHTML,
					timeout: false,
				});
			});
	};

	const renderRowActions = ({data}: {data: BlockedCustomEvent}) => {
		const {hidden} = data;

		return (
			<RowActions
				quickActions={[
					{
						iconSymbol: 'undo',
						label: Liferay.Language.get('unblock-event'),
						onClick: () => {
							handleUnblockEvents([data]);
						},
					},
					{
						iconSymbol: hidden ? 'view' : 'ac_hidden',
						label: hidden
							? Liferay.Language.get('set-to-show')
							: Liferay.Language.get('set-to-hide'),
						onClick: () => {
							const hideEventFn = hidden
								? handleUnhideEvents
								: handleHideEvents;

							hideEventFn([data]);
						},
					},
				]}
			/>
		);
	};

	const authorized = currentUser.isAdmin();

	const hasUnhiddenEvent = (events: OrderedMap<string, BlockedCustomEvent>) =>
		events.some((event) => !event?.hidden);

	return (
		<>
			<Card pageDisplay>
				<CrossPageSelect
					columns={[
						eventListColumns.name,
						eventListColumns.lastSeenURL,
						eventListColumns.getLastSeenDate(timeZoneId),
						eventListColumns.hidden,
					]}
					delta={delta}
					error={error}
					items={get(
						data,
						[
							'blockedCustomEventDefinitions',
							'blockedCustomEventDefinitions',
						],
						[]
					)}
					loading={loading}
					noResultsRenderer={
						<NoResultsDisplay
							description={
								<>
									{Liferay.Language.get(
										'to-block-events,-select-one-from-the-events-table'
									)}

									<ClayLink
										className="d-block mb-3"
										href={
											URLConstants.DefinitionsForEventsDocumentation
										}
										key="DOCUMENTATION"
										target="_blank"
									>
										{Liferay.Language.get(
											'access-our-documentation-to-learn-how-to-manage-custom-events'
										)}
									</ClayLink>
								</>
							}
							icon={{
								border: false,
								size: Sizes.XXXLarge,
								symbol: 'ac_satellite',
							}}
							title={Liferay.Language.get(
								'there-are-no-events-blocked'
							)}
						/>
					}
					onDeltaChange={onDeltaChange}
					onOrderIOMapChange={onOrderIOMapChange}
					onPageChange={onPageChange}
					onQueryChange={onQueryChange}
					orderIOMap={orderIOMap}
					page={page}
					query={query}
					refetch={refetch}
					renderNav={
						authorized && selectedItems.size
							? () => (
									<Nav>
										<Nav.Item>
											<ClayButton
												borderless
												className="button-root nav-btn"
												displayType="secondary"
												onClick={() => {
													handleUnblockEvents(
														selectedItems.toArray()
													);
												}}
											>
												<ClayIcon
													className="icon-root mr-2"
													symbol="undo"
												/>

												{Liferay.Language.get(
													'unblock-events'
												)}
											</ClayButton>

											<ClayButton
												borderless
												className="button-root nav-btn"
												displayType="secondary"
												onClick={() => {
													const hideEventFn =
														hasUnhiddenEvent(
															selectedItems
														)
															? handleHideEvents
															: handleUnhideEvents;

													hideEventFn(
														selectedItems.toArray()
													);
												}}
											>
												<ClayIcon
													className="icon-root mr-2"
													symbol={
														hasUnhiddenEvent(
															selectedItems
														)
															? 'ac_hidden'
															: 'view'
													}
												/>

												{hasUnhiddenEvent(selectedItems)
													? Liferay.Language.get(
															'hide'
														)
													: Liferay.Language.get(
															'show'
														)}
											</ClayButton>
										</Nav.Item>
									</Nav>
								)
							: null
					}
					renderRowActions={
						authorized && !selectedItems.size
							? renderRowActions
							: null
					}
					rowIdentifier="id"
					showCheckbox={authorized}
					total={get(
						data,
						['blockedCustomEventDefinitions', 'total'],
						0
					)}
				/>
			</Card>

			{hideModal.open && (
				<HideEventsModal
					eventName={({name}) => name}
					events={eventsToHide}
					hideEvents={(eventDefinitionIds) =>
						hideEventDefinitions({variables: {eventDefinitionIds}})
					}
					observer={hideModal.observer}
					onClose={() => hideModal.onOpenChange(false)}
				/>
			)}
		</>
	);
};

export default compose<any>(withSelectionProvider, connector)(BlockListCard);
