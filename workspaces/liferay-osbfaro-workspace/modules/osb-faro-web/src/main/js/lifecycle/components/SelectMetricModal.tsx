import ClayModal, {useModal} from '@clayui/modal';
import DeleteMetricModal from 'lifecycle/components/DeleteMetricModal';
import MetricList from 'lifecycle/components/MetricList';
import React, {useEffect, useMemo, useState} from 'react';
import SearchInput from 'shared/components/SearchInput';
import {
	matchesOverviewMetricName,
	sortOverviewMetricsByName,
} from 'lifecycle/utils/lifecycleLabels';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {sub} from 'shared/util/lang';
import {useDebounce} from 'shared/hooks/useDebounce';
import {useOverviewMetrics} from 'lifecycle/hooks/useOverviewMetrics';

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

interface ISelectMetricModalProps {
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

const SelectMetricModal: React.FC<ISelectMetricModalProps> = ({
	cardNumber,
	currentMetricId,
	observer,
	onClose,
	onMetricDeleted,
	onSelect,
}) => {
	const deleteModal = useModal();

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

	const filteredMetrics = useMemo(() => {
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

	const openDeleteModal = (metric: IOverviewMetricDefinition) => {
		setMetricToDelete(metric);

		deleteModal.onOpenChange(true);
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

				<div className="select-metric-list">
					<MetricList
						currentMetricId={currentMetricId}
						error={!!error}
						loading={loading}
						metrics={filteredMetrics}
						onDelete={openDeleteModal}
						onReload={refetch}
						onSelect={handleSelect}
					/>
				</div>
			</ClayModal.Body>

			{deleteModal.open && metricToDelete && (
				<DeleteMetricModal
					allMetrics={metrics}
					metric={metricToDelete}
					observer={deleteModal.observer}
					onClose={() => deleteModal.onOpenChange(false)}
					onDeleted={handleDeleted}
				/>
			)}
		</ClayModal>
	);
};

export default SelectMetricModal;
