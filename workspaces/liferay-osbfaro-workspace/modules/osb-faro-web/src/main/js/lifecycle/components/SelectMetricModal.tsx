import ClayList from '@clayui/list';
import ClayModal from '@clayui/modal';
import DeleteMetricModal from 'lifecycle/components/DeleteMetricModal';
import ErrorDisplay from 'shared/components/ErrorDisplay';
import Label from '@clayui/label';
import Loading from 'shared/components/Loading';
import MountedModal from 'shared/components/MountedModal';
import NoResultsDisplay from 'shared/components/NoResultsDisplay';
import React, {useEffect, useMemo, useState} from 'react';
import RowActions from 'shared/components/RowActions';
import SearchInput from 'shared/components/SearchInput';
import {
	getOverviewMetricDescription,
	getOverviewMetricName,
	matchesOverviewMetricName,
	sortOverviewMetricsByName,
} from 'lifecycle/utils/lifecycleLabels';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {formatDateToTimeZone, SHORT_DATE_TIME_FORMAT} from 'shared/util/date';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {useDebounce} from 'shared/hooks/useDebounce';
import {useOverviewMetrics} from 'lifecycle/hooks/useOverviewMetrics';
import {useTimeZone} from 'shared/hooks/useTimeZone';

const SEARCH_DEBOUNCE_DELAY = 300;

interface IMetricSearchProps {
	onChange: (term: string) => void;
}

// Keeps the typed value here, so a keystroke re-renders only the input and the
// list updates once the debounced term settles.

const MetricSearch: React.FC<IMetricSearchProps> = ({onChange}) => {
	const [search, setSearch] = useState('');

	const debouncedSearch = useDebounce(search, SEARCH_DEBOUNCE_DELAY);

	useEffect(() => {
		onChange(debouncedSearch);
	}, [debouncedSearch, onChange]);

	return (
		<SearchInput
			aria-label={Liferay.Language.get('search')}
			autoFocus
			className="mb-3"
			onChange={setSearch}
			placeholder={Liferay.Language.get('search')}
			value={search}
		/>
	);
};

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

	const nameText = (
		<Text size={4} weight="semi-bold">
			<span style={{textDecoration: 'underline'}}>{name}</span>
		</Text>
	);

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
				<div className="align-items-center d-flex">
					{nameText}

					{metric.source === OverviewMetricSource.Custom ? (
						<Label className="ml-2" displayType="info">
							{Liferay.Language.get('custom')}
						</Label>
					) : (
						<Label className="ml-2" displayType="secondary">
							{Liferay.Language.get('default')}
						</Label>
					)}
				</div>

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
	const [metricToDelete, setMetricToDelete] =
		useState<IOverviewMetricDefinition>();

	const [term, setTerm] = useState('');

	const {error, loading, metrics, refetch} = useOverviewMetrics();

	const sortedMetrics = useMemo(() => {
		const sorted = sortOverviewMetricsByName(metrics);

		return [
			...sorted.filter(
				({source}) => source !== OverviewMetricSource.Custom
			),
			...sorted.filter(
				({source}) => source === OverviewMetricSource.Custom
			),
		];
	}, [metrics]);

	const items = useMemo(() => {
		const normalizedTerm = term.trim().toLowerCase();

		return sortedMetrics.filter(
			(metric) =>
				!normalizedTerm ||
				matchesOverviewMetricName(metric, normalizedTerm) ||
				(metric.authorName ?? '').toLowerCase().includes(normalizedTerm)
		);
	}, [sortedMetrics, term]);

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
			<ClayList
				aria-label={Liferay.Language.get('metric')}
				role="listbox"
			>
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
		<ClayModal
			className="select-metric-modal"
			observer={observer}
			size="lg"
		>
			<ClayModal.Header>
				{sub(
					Liferay.Language.get('select-a-metric-for-metric-card-x'),
					[cardNumber]
				)}
			</ClayModal.Header>

			<ClayModal.Body>
				<MetricSearch onChange={setTerm} />

				<div className="select-metric-list">{renderList()}</div>
			</ClayModal.Body>

			{metricToDelete && (
				<DeleteMetricModal
					allMetrics={metrics}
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
