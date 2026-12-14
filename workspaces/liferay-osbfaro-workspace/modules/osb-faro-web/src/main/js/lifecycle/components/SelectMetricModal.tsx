import * as API from 'shared/api';
import ClayList from '@clayui/list';
import ClayModal from '@clayui/modal';
import {ClayPaginationBarWithBasicItems} from '@clayui/pagination-bar';
import ClayTabs from '@clayui/tabs';
import DeleteMetricModal from 'lifecycle/components/DeleteMetricModal';
import ErrorDisplay from 'shared/components/ErrorDisplay';
import Label from '@clayui/label';
import Loading from 'shared/components/Loading';
import MountedModal from 'shared/components/MountedModal';
import NoResultsDisplay from 'shared/components/NoResultsDisplay';
import React, {useState} from 'react';
import RowActions from 'shared/components/RowActions';
import SearchInput from 'shared/components/SearchInput';
import {
	getOverviewMetricDescription,
	getOverviewMetricName,
} from 'lifecycle/utils/lifecycleLabels';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {formatDateToTimeZone, SHORT_DATE_TIME_FORMAT} from 'shared/util/date';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {useDebounce} from 'shared/hooks/useDebounce';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';
import {useTimeZone} from 'shared/hooks/useTimeZone';

export const SELECT_METRIC_PAGE_SIZE = 20;

const SEARCH_DEBOUNCE_DELAY = 300;

const TABS: {label: () => string; source: OverviewMetricSource}[] = [
	{
		label: () => Liferay.Language.get('suggested'),
		source: OverviewMetricSource.Suggested,
	},
	{
		label: () => Liferay.Language.get('custom-metrics'),
		source: OverviewMetricSource.Custom,
	},
];

interface IMetricOptionProps {
	current: boolean;
	metric: IOverviewMetricDefinition;
	onDelete: () => void;
	onSelect: () => void;
}

const getMetricSourceText = (
	{authorName, createDate, source}: IOverviewMetricDefinition,
	timeZoneId: string
) => {
	if (source === OverviewMetricSource.Suggested) {
		return Liferay.Language.get('provided-by-liferay');
	}

	const date = createDate
		? formatDateToTimeZone(createDate, SHORT_DATE_TIME_FORMAT, timeZoneId)
		: '';

	return authorName && date
		? sub(Liferay.Language.get('x-by-x'), [date, authorName])
		: date || authorName;
};

const MetricOption: React.FC<IMetricOptionProps> = ({
	current,
	metric,
	onDelete,
	onSelect,
}) => {
	const {timeZoneId} = useTimeZone();

	const description = getOverviewMetricDescription(metric);
	const name = getOverviewMetricName(metric);

	const focusSibling = (
		event: React.KeyboardEvent<HTMLElement>,
		direction: 'next' | 'previous'
	) => {
		event.preventDefault();

		const sibling =
			direction === 'next'
				? event.currentTarget.nextElementSibling
				: event.currentTarget.previousElementSibling;

		(sibling as HTMLElement | null)?.focus();
	};

	return (
		<ClayList.Item
			action
			active={current}
			aria-selected={current}
			className="align-items-center justify-content-between"
			flex
			onClick={onSelect}
			onKeyDown={(event) => {
				if (event.key === 'ArrowDown') {
					focusSibling(event, 'next');
				}
				else if (event.key === 'ArrowUp') {
					focusSibling(event, 'previous');
				}
				else if (event.key === 'Enter' || event.key === ' ') {
					event.preventDefault();

					onSelect();
				}
			}}
			role="option"
			tabIndex={0}
		>
			<ClayList.ItemField expand>
				<Text size={4} weight="semi-bold">
					<span style={{textDecoration: 'underline'}}>{name}</span>
				</Text>

				{description && (
					<span className="text-secondary">{description}</span>
				)}

				<span className="text-secondary">
					{getMetricSourceText(metric, timeZoneId)}
				</span>

				{current && (
					<div className="mt-1">
						<Label displayType="info">
							{Liferay.Language.get('current')}
						</Label>
					</div>
				)}
			</ClayList.ItemField>

			{metric.source === OverviewMetricSource.Custom && (
				<ClayList.ItemField
					onClick={(event) => event.stopPropagation()}
					onKeyDown={(event) => event.stopPropagation()}
					role="presentation"
				>
					<RowActions
						actions={[
							{
								className: 'text-danger',
								iconSymbol: 'trash',
								label: Liferay.Language.get('delete'),
								onClick: onDelete,
							},
						]}
					/>
				</ClayList.ItemField>
			)}
		</ClayList.Item>
	);
};

interface ISelectMetricModalContentProps {
	cardNumber: 1 | 2 | 3;
	currentMetricId?: string;
	observer: React.ComponentProps<typeof ClayModal>['observer'];
	onClose: () => void;
	onMetricDeleted?: (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => void;
	onSelect: (metric: IOverviewMetricDefinition) => void;
}

const SelectMetricModalContent: React.FC<ISelectMetricModalContentProps> = ({
	cardNumber,
	currentMetricId,
	observer,
	onClose,
	onMetricDeleted,
	onSelect,
}) => {
	const {channelId, groupId} = usePageConfig();

	const [metricToDelete, setMetricToDelete] =
		useState<IOverviewMetricDefinition>();

	const [activeTab, setActiveTab] = useState(0);
	const [search, setSearch] = useState('');

	const debouncedSearch = useDebounce(search, SEARCH_DEBOUNCE_DELAY);

	const {source} = TABS[activeTab];

	const filterKey = `${source}|${debouncedSearch}`;

	const [pageState, setPageState] = useState({filterKey, page: 1});

	const page = pageState.filterKey === filterKey ? pageState.page : 1;

	const setPage = (nextPage: number) =>
		setPageState({filterKey, page: nextPage});

	const {data, error, loading, refetch} = useRequest({
		dataSourceFn: API.overviewMetrics.fetchOverviewMetrics,
		variables: {channelId: channelId!, groupId: groupId!},
	});

	const term = debouncedSearch.trim().toLowerCase();

	const filteredMetrics = (data ?? [])
		.filter((metric) => metric.source === source)
		.filter(
			(metric) =>
				!term ||
				getOverviewMetricName(metric).toLowerCase().includes(term) ||
				(metric.authorName ?? '').toLowerCase().includes(term)
		)
		.sort((metricA, metricB) =>
			getOverviewMetricName(metricA).localeCompare(
				getOverviewMetricName(metricB)
			)
		);

	const items = filteredMetrics.slice(
		(page - 1) * SELECT_METRIC_PAGE_SIZE,
		page * SELECT_METRIC_PAGE_SIZE
	);

	const handleDeleted = (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => {
		onMetricDeleted?.(deletedId, replacement);

		onClose();
	};

	const handleSelect = (metric: IOverviewMetricDefinition) => {
		onSelect(metric);

		onClose();
	};

	const renderList = () => {
		if (error) {
			return <ErrorDisplay onReload={refetch} spacer />;
		}

		if (loading) {
			return <Loading />;
		}

		if (!items.length) {
			return (
				<NoResultsDisplay
					description={Liferay.Language.get(
						'sorry,-there-are-no-results-found.'
					)}
					spacer
					title={Liferay.Language.get('no-results-were-found')}
				/>
			);
		}

		return (
			<ClayList aria-label={TABS[activeTab].label()} role="listbox">
				{items.map((metric) => (
					<MetricOption
						current={metric.id === currentMetricId}
						key={metric.id}
						metric={metric}
						onDelete={() => setMetricToDelete(metric)}
						onSelect={() => handleSelect(metric)}
					/>
				))}
			</ClayList>
		);
	};

	return (
		<ClayModal observer={observer} size="lg">
			<ClayModal.Header>
				{sub(
					Liferay.Language.get('select-a-metric-for-metric-card-x'),
					[cardNumber]
				)}
			</ClayModal.Header>

			<ClayModal.Body>
				<ClayTabs active={activeTab} onActiveChange={setActiveTab}>
					{TABS.map(({label, source: tabSource}) => (
						<ClayTabs.Item key={tabSource}>{label()}</ClayTabs.Item>
					))}
				</ClayTabs>

				<div className="pt-3">
					<SearchInput
						aria-label={Liferay.Language.get('search')}
						autoFocus
						className="mb-3"
						onChange={setSearch}
						placeholder={Liferay.Language.get('search')}
						value={search}
					/>
				</div>

				<div style={{maxHeight: 340, overflowY: 'auto'}}>
					{renderList()}
				</div>

				{filteredMetrics.length > SELECT_METRIC_PAGE_SIZE && (
					<ClayPaginationBarWithBasicItems
						active={page}
						activeDelta={SELECT_METRIC_PAGE_SIZE}
						className="flex-column justify-content-center px-4 py-3"
						deltas={[{label: SELECT_METRIC_PAGE_SIZE}]}
						labels={{
							paginationResults: Liferay.Language.get(
								'showing-x-to-x-of-x-entries'
							),
							perPageItems: Liferay.Language.get('x-items'),
							selectPerPageItems: Liferay.Language.get('x-items'),
						}}
						onActiveChange={setPage}
						showDeltasDropDown={false}
						totalItems={filteredMetrics.length}
					/>
				)}
			</ClayModal.Body>

			{metricToDelete && (
				<DeleteMetricModal
					metric={metricToDelete}
					onClose={() => setMetricToDelete(undefined)}
					onDeleted={handleDeleted}
				/>
			)}
		</ClayModal>
	);
};

interface ISelectMetricModalProps {
	cardNumber: 1 | 2 | 3;
	currentMetricId?: string;
	onClose: () => void;
	onMetricDeleted?: (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => void;
	onSelect: (metric: IOverviewMetricDefinition) => void;
}

const SelectMetricModal: React.FC<ISelectMetricModalProps> = ({
	cardNumber,
	currentMetricId,
	onClose,
	onMetricDeleted,
	onSelect,
}) => (
	<MountedModal onClose={onClose}>
		{(observer, close) => (
			<SelectMetricModalContent
				cardNumber={cardNumber}
				currentMetricId={currentMetricId}
				observer={observer}
				onClose={close}
				onMetricDeleted={onMetricDeleted}
				onSelect={onSelect}
			/>
		)}
	</MountedModal>
);

export default SelectMetricModal;
