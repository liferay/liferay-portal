import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import CrossPageSelect from 'shared/hoc/CrossPageSelect';
import EventDefinitionsQuery, {
	EventDefinitionsData,
	EventDefinitionsVariables,
	HideEventDefinitions,
	HideEventDefinitionsData,
	HideEventDefinitionsVariables,
	UnhideEventDefinitions,
	UnhideEventDefinitionsData,
} from 'event-analysis/queries/EventDefinitionsQuery';
import Nav from 'shared/components/Nav';
import NoResultsDisplay from 'shared/components/NoResultsDisplay';
import HideEventsModal from 'shared/components/modals/HideEventsModal';
import React, {useState} from 'react';
import RowActions from 'shared/components/RowActions';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {
	createOrderIOMap,
	getSortFromOrderIOMap,
	NAME,
} from 'shared/util/pagination';
import {Event, EventTypes} from 'event-analysis/utils/types';
import {eventListColumns} from 'shared/util/table-columns';
import {get} from 'lodash';
import {OrderedMap} from 'immutable';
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

interface IEventListProps {}

const EventList: React.FC<IEventListProps> = () => {
	const config = usePageConfig();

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
		EventDefinitionsData,
		EventDefinitionsVariables
	>(EventDefinitionsQuery, {
		fetchPolicy: 'network-only',
		variables: {
			eventType: EventTypes.Default,
			keyword: query,
			page: page - 1,
			size: delta,
			sort: getSortFromOrderIOMap(
				orderIOMap
			) as EventDefinitionsVariables['sort'],
		},
	});

	const [hideEventDefinitions] = useMutation<
		HideEventDefinitionsData,
		HideEventDefinitionsVariables
	>(HideEventDefinitions, {
		onCompleted: ({
			hideEventDefinitions,
		}: {
			hideEventDefinitions: Event[];
		}) => {
			if (!selectedItems.isEmpty()) {
				selectionDispatch?.({
					payload: {
						items: hideEventDefinitions,
					},
					type: 'add',
				});
			}
		},
	});

	const [unhideEventDefinitions] = useMutation<
		UnhideEventDefinitionsData,
		HideEventDefinitionsVariables
	>(UnhideEventDefinitions, {
		onCompleted: ({
			unhideEventDefinitions,
		}: {
			unhideEventDefinitions: Event[];
		}) => {
			if (!selectedItems.isEmpty()) {
				selectionDispatch?.({
					payload: {
						items: unhideEventDefinitions,
					},
					type: 'add',
				});
			}
		},
	});

	const {currentUser} = config;

	const hideModal = useModal();

	const [eventsToHide, setEventsToHide] = useState<Event[]>([]);

	const handleHideEvents = (events: Event[] = []) => {
		setEventsToHide(events);

		hideModal.onOpenChange(true);
	};

	const handleUnhideEvents = (events: Event[] = []) => {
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
									[hiddenEvents[0].displayName]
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

	const authorized = currentUser.isAdmin();

	const renderRowActions = ({data}: {data: Event}) => {
		const {hidden} = data;

		if (authorized && !selectedItems.size) {
			return (
				<RowActions
					quickActions={[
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
		}
	};

	const hasUnhiddenEvent = (events: OrderedMap<string, Event>) =>
		events.some((event) => !event?.hidden);

	return (
		<>
			<CrossPageSelect
				columns={[
					eventListColumns.getName(config),
					eventListColumns.displayName,
					eventListColumns.description,
					eventListColumns.hidden,
				]}
				delta={delta}
				emptyTitle={Liferay.Language.get('no-events-were-found')}
				error={error}
				items={get(data, ['eventDefinitions', 'eventDefinitions'], [])}
				loading={loading}
				noResultsRenderer={
					<NoResultsDisplay
						icon={{
							border: false,
							size: Sizes.XXXLarge,
							symbol: 'ac_satellite',
						}}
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
												className="mr-2"
												symbol={
													hasUnhiddenEvent(
														selectedItems
													)
														? 'ac_hidden'
														: 'view'
												}
											/>

											{hasUnhiddenEvent(selectedItems)
												? Liferay.Language.get('hide')
												: Liferay.Language.get('show')}
										</ClayButton>
									</Nav.Item>
								</Nav>
							)
						: null
				}
				renderRowActions={renderRowActions}
				rowIdentifier="id"
				showCheckbox={authorized}
				showDropdownRangeKey={false}
				total={get(data, ['eventDefinitions', 'total'], 0)}
			/>

			{hideModal.open && (
				<HideEventsModal
					eventName={({displayName}) => displayName}
					events={eventsToHide}
					hideEvents={(eventDefinitionIds) =>
						hideEventDefinitions({variables: {eventDefinitionIds}})
					}
					observer={hideModal.observer}
					onClose={() => hideModal.onOpenChange(false)}
					singleEventHiddenMessage={(name) =>
						sub(Liferay.Language.get('x-set-to-hide'), [
							name,
						]) as string
					}
				/>
			)}
		</>
	);
};

export default withSelectionProvider(EventList);
