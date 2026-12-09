import * as API from 'shared/api';
import ClayButton from '@clayui/button';
import ClayList from '@clayui/list';
import ClayModal from '@clayui/modal';
import {ClayPaginationBarWithBasicItems} from '@clayui/pagination-bar';
import ClayTabs from '@clayui/tabs';
import DeleteMetricModal from 'lifecycle/components/DeleteMetricModal';
import ErrorDisplay from 'shared/components/ErrorDisplay';
import Label from '@clayui/label';
import Loading from 'shared/components/Loading';
import moment from 'moment';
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
import {formatDate} from 'shared/util/date';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {useDebounce} from 'shared/hooks/useDebounce';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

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
	selected: boolean;
}

const getMetricSourceText = ({
	authorName,
	createDate,
	source,
}: IOverviewMetricDefinition) => {
	if (source === OverviewMetricSource.Suggested) {
		return Liferay.Language.get('provided-by-liferay');
	}

	const date = createDate ? formatDate(moment.utc(createDate)) : '';

	return authorName && date
		? sub(Liferay.Language.get('x-by-x'), [date, authorName])
		: date || authorName;
};

const MetricOption: React.FC<IMetricOptionProps> = ({
	current,
	metric,
	onDelete,
	onSelect,
	selected,
}) => {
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
			active={selected}
			aria-selected={selected}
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
				<div className="align-items-center c-gap-2 d-flex">
					<Text size={4} weight="semi-bold">
						{name}
					</Text>

					{current && (
						<Label displayType="info">
							{Liferay.Language.get('current')}
						</Label>
					)}
				</div>

				{description && (
					<span className="text-secondary">{description}</span>
				)}

				<span className="text-secondary">
					{getMetricSourceText(metric)}
				</span>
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
	const [currentId, setCurrentId] = useState(currentMetricId);
	const [pickedMetric, setPickedMetric] =
		useState<IOverviewMetricDefinition>();
	const [search, setSearch] = useState('');

	const debouncedSearch = useDebounce(search, SEARCH_DEBOUNCE_DELAY);

	const {source} = TABS[activeTab];

	const filterKey = `${source}|${debouncedSearch}`;

	const [pageState, setPageState] = useState({filterKey, page: 1});

	const page = pageState.filterKey === filterKey ? pageState.page : 1;

	const setPage = (nextPage: number) =>
		setPageState({filterKey, page: nextPage});

	const {data, error, loading, refetch} = useRequest({
		dataSourceFn: API.overviewMetrics.fetchOverviewMetricsPage,
		variables: {
			channelId: channelId!,
			groupId: groupId!,
			page,
			pageSize: SELECT_METRIC_PAGE_SIZE,
			search: debouncedSearch,
			source,
		},
	});

	const items = data?.items ?? [];

	const selectedId = pickedMetric?.id ?? currentId;

	const selectedMetric =
		pickedMetric ?? items.find(({id}) => id === currentId);

	const handleDeleted = (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => {
		if (selectedId === deletedId) {
			setPickedMetric(replacement);
		}

		if (currentId === deletedId) {
			setCurrentId(replacement.id);
		}

		if (items.length === 1 && page > 1) {
			setPage(page - 1);
		}
		else {
			refetch();
		}

		onMetricDeleted?.(deletedId, replacement);
	};

	const handleSelect = () => {
		if (selectedMetric) {
			onSelect(selectedMetric);
		}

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
						current={metric.id === currentId}
						key={metric.id}
						metric={metric}
						onDelete={() => setMetricToDelete(metric)}
						onSelect={() => setPickedMetric(metric)}
						selected={metric.id === selectedId}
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
				<div className="pt-3">
					<ClayTabs active={activeTab} onActiveChange={setActiveTab}>
						{TABS.map(({label, source: tabSource}) => (
							<ClayTabs.Item key={tabSource}>
								{label()}
							</ClayTabs.Item>
						))}
					</ClayTabs>
				</div>

				<div className="pt-3">
					<SearchInput
						aria-label={Liferay.Language.get(
							'search-by-name-or-author'
						)}
						autoFocus
						className="mb-3"
						onChange={setSearch}
						placeholder={Liferay.Language.get(
							'search-by-name-or-author'
						)}
						value={search}
					/>
				</div>

				<div style={{maxHeight: 340, overflowY: 'auto'}}>
					{renderList()}
				</div>

				{!!data && data.totalCount > SELECT_METRIC_PAGE_SIZE && (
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
						totalItems={data.totalCount}
					/>
				)}
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton displayType="secondary" onClick={onClose}>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton
							disabled={!selectedMetric}
							onClick={handleSelect}
						>
							{Liferay.Language.get('select')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>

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
