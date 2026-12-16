import ClayList from '@clayui/list';
import ErrorDisplay from 'shared/components/ErrorDisplay';
import Label from '@clayui/label';
import Loading from 'shared/components/Loading';
import NoResultsDisplay from 'shared/components/NoResultsDisplay';
import React from 'react';
import RowActions from 'shared/components/RowActions';
import {
	getOverviewMetricDescription,
	getOverviewMetricName,
} from 'lifecycle/utils/lifecycleLabels';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {formatDateToTimeZone, SHORT_DATE_TIME_FORMAT} from 'shared/util/date';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {useTimeZone} from 'shared/hooks/useTimeZone';

interface IMetricTitleProps {
	metric: IOverviewMetricDefinition;
}

const MetricTitle: React.FC<IMetricTitleProps> = ({metric}) => {
	const custom = metric.source === OverviewMetricSource.Custom;

	return (
		<div className="align-items-center d-flex">
			<Text size={4} weight="semi-bold">
				<span style={{textDecoration: 'underline'}}>
					{getOverviewMetricName(metric)}
				</span>
			</Text>

			<Label className="ml-2" displayType={custom ? 'info' : 'secondary'}>
				{custom
					? Liferay.Language.get('custom')
					: Liferay.Language.get('default')}
			</Label>
		</div>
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
				<MetricTitle metric={metric} />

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

interface IMetricListProps {
	currentMetricId?: string;
	error: boolean;
	loading: boolean;
	metrics: IOverviewMetricDefinition[];
	onDelete: (metric: IOverviewMetricDefinition) => void;
	onReload: () => void;
	onSelect: (metric: IOverviewMetricDefinition) => void;
}

const MetricList: React.FC<IMetricListProps> = ({
	currentMetricId,
	error,
	loading,
	metrics,
	onDelete,
	onReload,
	onSelect,
}) => {
	if (error) {
		return <ErrorDisplay onReload={onReload} spacer />;
	}

	if (loading) {
		return <Loading />;
	}

	if (!metrics.length) {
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
		<ClayList aria-label={Liferay.Language.get('metric')} role="listbox">
			{metrics.map((metric) => (
				<MetricOption
					current={metric.id === currentMetricId}
					key={metric.id}
					metric={metric}
					onDelete={() => onDelete(metric)}
					onSelect={() => onSelect(metric)}
				/>
			))}
		</ClayList>
	);
};

export default MetricList;
