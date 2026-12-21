import Card from 'shared/components/Card';
import ClayButton from '@clayui/button';
import ClayLabel, {LabelDisplayType} from '@clayui/label';
import ClayLink from '@clayui/link';
import Constants, {
	OrderByDirections,
	PERIOD,
	Sizes,
	STATUSES,
	TYPES,
} from 'shared/util/constants';
import CrossPageSelect from 'shared/hoc/CrossPageSelect';
import DataControlRequest from '../queries/DataControlRequestMutation';
import getCN from 'classnames';
import moment from 'moment';
import Nav from 'shared/components/Nav';
import NoResultsDisplay from 'shared/components/NoResultsDisplay';
import NewRequestModal from 'shared/components/modals/NewRequestModal';
import React from 'react';
import RequestListQuery from '../queries/RequestListQuery';
import URLConstants from 'shared/util/url-constants';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {compose} from 'redux';
import {
	CREATE_DATE,
	createOrderIOMap,
	getGraphQLVariablesFromPagination,
} from 'shared/util/pagination';
import {getCustomDateFormat} from 'shared/util/date';
import {FilterByType, FilterInputType} from 'shared/types';
import {formatDateToTimeZone} from 'shared/util/date';
import {
	GDPRRequestStatuses,
	GDPRRequestTypes,
	RangeKeyTimeRanges,
} from 'shared/util/constants';
import {get} from 'lodash';
import {getSafeDisplayValue} from 'shared/util/util';
import {mapListResultsToProps} from 'shared/util/mappers';
import {OrderedMap, Set} from 'immutable';
import {setUriQueryValues} from 'shared/util/url';
import {useMutation, useQuery} from '@apollo/client';
import {useModal} from '@clayui/modal';
import {useQueryPagination} from 'shared/hooks/useQueryPagination';
import {User} from 'shared/util/records';
import {
	useSelectionContext,
	withSelectionProvider,
} from 'shared/context/selection';
import {usePageConfig} from 'shared/context/pageConfig';

const {
	pagination: {cur: defaultPage},
} = Constants;

export const REQUEST_TYPE_LABEL_MAP = {
	[GDPRRequestTypes.Access]: Liferay.Language.get('access'),
	[GDPRRequestTypes.Delete]: Liferay.Language.get('delete'),
	[GDPRRequestTypes.Suppress]: Liferay.Language.get('suppress'),
	[GDPRRequestTypes.Unsuppress]: Liferay.Language.get('unsuppress'),
};

export const REQUEST_STATUS_LABEL_MAP = {
	[GDPRRequestStatuses.Completed]: Liferay.Language.get('done'),
	[GDPRRequestStatuses.Error]: Liferay.Language.get('error'),
	[GDPRRequestStatuses.Expired]: Liferay.Language.get('done'),
	[GDPRRequestStatuses.Pending]: Liferay.Language.get('pending'),
	[GDPRRequestStatuses.Running]: Liferay.Language.get('running'),
};

export const REQUEST_STATUS_DISPLAY_MAP = {
	[GDPRRequestStatuses.Completed]: 'success',
	[GDPRRequestStatuses.Error]: 'danger',
	[GDPRRequestStatuses.Expired]: 'success',
	[GDPRRequestStatuses.Pending]: 'secondary',
	[GDPRRequestStatuses.Running]: 'info',
};

export const FILTER_BY_OPTIONS = [
	{
		key: STATUSES,
		label: Liferay.Language.get('status'),
		values: [
			{
				label: REQUEST_STATUS_LABEL_MAP[GDPRRequestStatuses.Completed],
				value: GDPRRequestStatuses.Completed,
			},
		],
	},
	{
		key: TYPES,
		label: Liferay.Language.get('type'),
		values: [
			{
				label: REQUEST_TYPE_LABEL_MAP[GDPRRequestTypes.Access],
				value: GDPRRequestTypes.Access,
			},
			{
				label: REQUEST_TYPE_LABEL_MAP[GDPRRequestTypes.Delete],
				value: GDPRRequestTypes.Delete,
			},
			{
				label: REQUEST_TYPE_LABEL_MAP[GDPRRequestTypes.Suppress],
				value: GDPRRequestTypes.Suppress,
			},
		],
	},
	{
		key: PERIOD,
		label: Liferay.Language.get('period'),
		type: 'radio' as const,
		values: [
			{
				label: Liferay.Language.get('last-seven-days'),
				value: RangeKeyTimeRanges.Last7Days,
			},
			{
				label: Liferay.Language.get('last-30-days'),
				value: RangeKeyTimeRanges.Last30Days,
			},
			{
				label: Liferay.Language.get('last-90-days'),
				value: RangeKeyTimeRanges.Last90Days,
			},
		],
	},
];

export const getTodaysDate = () => moment().utc();

const isDisabled = (item?: object): boolean => {
	const {completeDate, status} = (item ?? {}) as {
		completeDate?: string;
		status?: GDPRRequestStatuses;
	};

	return !completeDate || status !== GDPRRequestStatuses.Completed;
};

/**
 * Function for searching and filtering requests.
 */
export const searchSelectedFn = ({
	filterBy,
	items,
	query,
}: {
	filterBy: FilterByType;
	items: OrderedMap<any, any>;
	query: string;
}): OrderedMap<any, any> => {
	let result: OrderedMap<any, any>;

	const statuses = filterBy.get(STATUSES, Set()).toArray();
	const requestTypes = filterBy.get(TYPES, Set()).toArray();
	const period = filterBy.get(PERIOD, Set()).toArray();

	result = items.filter((item) =>
		Object.values(item).some((value: any) =>
			String(getSafeDisplayValue(value, ''))
				.toLowerCase()
				.match(query.toLowerCase())
		)
	) as OrderedMap<any, any>;

	if (statuses.length) {
		result = result.filter(({status}) =>
			statuses.includes(status)
		) as OrderedMap<any, any>;
	}

	if (requestTypes.length) {
		result = result.filter(({type}) =>
			requestTypes.includes(type)
		) as OrderedMap<any, any>;
	}

	if (period.length) {
		const dateLimit = getTodaysDate().subtract(period[0], 'days');

		result = result.filter(({createDate}) =>
			moment(createDate).isAfter(dateLimit)
		) as OrderedMap<any, any>;
	}

	return result;
};

const getFilterOptionType = (filterKey: string): FilterInputType =>
	get(
		FILTER_BY_OPTIONS.find(({key}: {key: string}) => key === filterKey),
		'type',
		'checkbox'
	);

interface IRequestListProps {
	currentUser: User;
	timeZoneId: string;
}

const RequestList: React.FC<IRequestListProps> = ({
	currentUser,
	timeZoneId,
}) => {
	const {dataPrivacyURL, groupId} = usePageConfig();

	const {
		delta,
		filterBy,
		onDeltaChange,
		onFilterByChange,
		onOrderIOMapChange,
		onPageChange,
		onQueryChange,
		orderIOMap,
		page,
		query,
	} = useQueryPagination({
		filterFields: [STATUSES, TYPES, PERIOD],
		initialOrderIOMap: createOrderIOMap(CREATE_DATE),
	});

	const {selectedItems} = useSelectionContext();

	const authorized = currentUser.isAdmin();

	const formattedFilterBy = filterBy
		?.filterNot((val) => !!val && val.isEmpty())
		.map((val, key) =>
			getFilterOptionType(key as string) === 'radio' && val
				? parseInt(val.first() ?? '')
				: val
		)
		.toJS();

	const response = useQuery(RequestListQuery, {
		fetchPolicy: 'no-cache',
		variables: {
			...formattedFilterBy,
			...getGraphQLVariablesFromPagination({
				delta,
				orderIOMap,
				page,
				query,
			}),
		},
	});

	const {refetch} = response;

	const [addDataControlTask] = useMutation(DataControlRequest);

	const newRequestModal = useModal();

	const handleOpenNewRequestModal = () => {
		newRequestModal.onOpenChange(true);
	};

	return (
		<>
			<Card className="request-list-root" pageDisplay>
				<CrossPageSelect
					{...mapListResultsToProps(
						response,
						({dataControlTasks: {dataControlTasks, total}}) => ({
							items: dataControlTasks,
							total,
						})
					)}
					checkDisabled={isDisabled}
					columns={[
						{
							accessor: 'batchId',
							label: Liferay.Language.get('request-id'),
							title: true,
						},
						{
							accessor: 'emailAddress',
							cellRenderer: ({
								data: {emailAddresses},
							}: {
								data: {emailAddresses: string[]};
							}) => <td>{emailAddresses.join(', ')}</td>,
							label: Liferay.Language.get('email'),
						},
						{
							accessor: 'type',
							dataFormatter: (type: GDPRRequestTypes) =>
								REQUEST_TYPE_LABEL_MAP[type],
							label: Liferay.Language.get('request-type'),
						},
						{
							accessor: CREATE_DATE,
							className: 'text-nowrap',
							dataFormatter: (date: string) =>
								formatDateToTimeZone(
									date,
									getCustomDateFormat(),
									timeZoneId
								),
							label: Liferay.Language.get('requested-date'),
						},
						{
							accessor: 'status',
							cellRenderer: ({
								data: {status},
							}: {
								data: {status: GDPRRequestStatuses};
							}) => (
								<td>
									<ClayLabel
										displayType={
											REQUEST_STATUS_DISPLAY_MAP[
												status
											] as LabelDisplayType
										}
										inverse
										size="lg"
									>
										{REQUEST_STATUS_LABEL_MAP[status]}
									</ClayLabel>
								</td>
							),
							label: Liferay.Language.get('request-status'),
						},
					]}
					delta={delta}
					entityLabel={Liferay.Language.get('requests')}
					filterBy={filterBy}
					filterByOptions={FILTER_BY_OPTIONS}
					flatFilter
					groupId={groupId}
					noResultsRenderer={
						<NoResultsDisplay
							description={
								<>
									{Liferay.Language.get(
										'create-a-request-to-get-started'
									)}

									<ClayLink
										className="d-block mb-3"
										href={
											URLConstants.RequestLogDocumentation
										}
										key="DOCUMENTATION"
										target="_blank"
									>
										{Liferay.Language.get(
											'access-our-documentation-to-learn-more'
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
								'no-requests-were-found'
							)}
						/>
					}
					nowrap={false}
					onDeltaChange={onDeltaChange}
					onFilterByChange={onFilterByChange}
					onOrderIOMapChange={onOrderIOMapChange}
					onPageChange={onPageChange}
					onQueryChange={onQueryChange}
					orderIOMap={orderIOMap}
					page={page}
					primary
					query={query}
					renderInlineRowActions={({
						data: {id, status},
						itemsSelected,
					}: {
						data: {
							completeDate: string;
							id: string;
							status: GDPRRequestStatuses;
						};
						itemsSelected: boolean;
					}) => {
						if (status === GDPRRequestStatuses.Expired) {
							return (
								<b>
									{Liferay.Language.get('download-expired')}
								</b>
							);
						}

						const classnames = getCN(
							'btn btn-secondary btn-sm button-root',
							{
								disabled: selectedItems.size,
							}
						);

						return (
							authorized &&
							!itemsSelected &&
							status === GDPRRequestStatuses.Completed && (
								<ClayLink
									className={classnames}

									// @ts-ignore
									externalLink
									href={`/o/proxy/download/data-control-tasks/${id}?projectGroupId=${groupId}`}
									role="button"
									tabIndex={0}
								>
									{Liferay.Language.get('download')}
								</ClayLink>
							)
						);
					}}
					renderNav={() => (
						<Nav>
							<Nav.Item>
								{authorized && selectedItems.size ? (
									<ClayLink
										className="btn btn-primary button-root nav-btn"

										// @ts-ignore
										externalLink
										href={`/o/proxy/download/data-control-tasks?projectGroupId=${groupId}&ids=${selectedItems
											.map(({id}) => id)
											.join('&ids=')}`}
									>
										{Liferay.Language.get('download-all')}
									</ClayLink>
								) : (
									<>
										{authorized && (
											<ClayButton
												className="button-root nav-btn"
												displayType="primary"
												onClick={
													handleOpenNewRequestModal
												}
											>
												{Liferay.Language.get(
													'create-request'
												)}
											</ClayButton>
										)}
									</>
								)}
							</Nav.Item>
						</Nav>
					)}
					searchSelectedFn={searchSelectedFn}
				/>
			</Card>

			{newRequestModal.open && (
				<NewRequestModal
					groupId={groupId as string}
					observer={newRequestModal.observer}
					onClose={() => newRequestModal.onOpenChange(false)}
					onSubmit={({
						emailAddresses,
						fileName,
						types,
					}: {
						emailAddresses?: string[];
						fileName?: string;
						types: string[];
					}) => {
						addDataControlTask({
							variables: {
								emailAddresses,
								fileName,
								ownerId: String(currentUser.id),
								types,
								userId: String(currentUser.userId),
								userName: currentUser.name,
							},
						})
							.then(() => {
								addAlert({
									alertType: Alert.Types.Success,
									message: Liferay.Language.get(
										'requests-have-been-successfully-submitted'
									),
								});

								Liferay.Util.navigate(
									setUriQueryValues(
										{
											field: CREATE_DATE,
											keywords: '',
											page: defaultPage,
											sortOrder:
												OrderByDirections.Descending,
										},
										setUriQueryValues(
											{
												view: 'request-log',
											},
											dataPrivacyURL
										)
									)
								);

								refetch();

								newRequestModal.onOpenChange(false);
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
					}}
				/>
			)}
		</>
	);
};

export default compose<any>(withSelectionProvider)(RequestList);
