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
	const custom =
		metric.accountLifecycleMetricSource === OverviewMetricSource.Custom;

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

const getMetricSourceText = ({
	metric: {accountLifecycleMetricSource, authorName, createDate},
	timeZoneId,
}: {
	metric: IOverviewMetricDefinition;
	timeZoneId: string;
}) => {
	if (accountLifecycleMetricSource === OverviewMetricSource.Suggested) {
		return Liferay.Language.get('provided-by-liferay');
	}

	const date = createDate
		? formatDateToTimeZone(createDate, SHORT_DATE_TIME_FORMAT, timeZoneId)
		: '';

	return authorName && date
		? sub(Liferay.Language.get('x-by-x'), [date, authorName])
		: date || authorName;
};

const focusElement = (element: Element | null) => {
	if (element instanceof HTMLElement) {
		element.focus();
	}
};

const MetricOption: React.FC<IMetricOptionProps> = ({
	current,
	metric,
	onDelete,
	onSelect,
}) => {
	const {timeZoneId} = useTimeZone();

	const description = getOverviewMetricDescription(metric);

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
					event.preventDefault();

					focusElement(event.currentTarget.nextElementSibling);
				}
				else if (event.key === 'ArrowUp') {
					event.preventDefault();

					focusElement(event.currentTarget.previousElementSibling);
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
					{getMetricSourceText({metric, timeZoneId})}
				</span>

				{current && (
					<div className="mt-1">
						<Label displayType="info">
							{Liferay.Language.get('current')}
						</Label>
					</div>
				)}
			</ClayList.ItemField>

			{metric.accountLifecycleMetricSource ===
				OverviewMetricSource.Custom && (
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
				description={Liferay.Language.get('there-are-no-results-found')}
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
