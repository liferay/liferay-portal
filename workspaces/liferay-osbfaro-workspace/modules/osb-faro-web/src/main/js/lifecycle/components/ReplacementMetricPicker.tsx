import ClayButton from '@clayui/button';
import ClayDropDown from '@clayui/drop-down';
import React, {useState} from 'react';
import {Icon} from '@clayui/core';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {
	getOverviewMetricName,
	matchesOverviewMetricName,
} from 'lifecycle/utils/lifecycleLabels';

interface IReplacementMetricPickerProps {
	id: string;
	metrics: IOverviewMetricDefinition[];
	onSelect: (metric: IOverviewMetricDefinition) => void;
	selectedMetric?: IOverviewMetricDefinition;
}

const ReplacementMetricPicker: React.FC<IReplacementMetricPickerProps> = ({
	id,
	metrics,
	onSelect,
	selectedMetric,
}) => {
	const [open, setOpen] = useState(false);
	const [search, setSearch] = useState('');

	const matches = (option: IOverviewMetricDefinition) =>
		matchesOverviewMetricName(option, search);

	const groups = [
		{
			header: Liferay.Language.get('suggested'),
			items: metrics.filter(
				({accountLifecycleMetricSource}) =>
					accountLifecycleMetricSource ===
					OverviewMetricSource.Suggested
			),
		},
		{
			header: Liferay.Language.get('custom-metrics'),
			items: metrics.filter(
				({accountLifecycleMetricSource}) =>
					accountLifecycleMetricSource === OverviewMetricSource.Custom
			),
		},
	]
		.map(({header, items}) => ({header, items: items.filter(matches)}))
		.filter(({items}) => items.length);

	return (
		<ClayDropDown
			active={open}
			onActiveChange={(active) => {
				setOpen(active);

				if (!active) {
					setSearch('');
				}
			}}
			trigger={
				<ClayButton
					className="align-items-center d-flex justify-content-between w-100"
					displayType="secondary"
					id={id}
				>
					<span className="text-truncate">
						{selectedMetric
							? getOverviewMetricName(selectedMetric)
							: ''}
					</span>

					<Icon
						className="inline-item inline-item-after"
						symbol="caret-double"
					/>
				</ClayButton>
			}
		>
			<ClayDropDown.Search
				aria-label={Liferay.Language.get('search')}
				onChange={setSearch}
				placeholder={Liferay.Language.get('search')}
				value={search}
			/>

			{groups.length ? (
				<ClayDropDown.ItemList>
					{groups.map(({header, items}) => (
						<ClayDropDown.Group
							header={header}
							items={items}
							key={header}
						>
							{(option: IOverviewMetricDefinition) => (
								<ClayDropDown.Item
									active={option.id === selectedMetric?.id}
									key={option.id}
									onClick={() => {
										onSelect(option);

										setOpen(false);

										setSearch('');
									}}
									symbolRight={
										option.id === selectedMetric?.id
											? 'check'
											: undefined
									}
								>
									{getOverviewMetricName(option)}
								</ClayDropDown.Item>
							)}
						</ClayDropDown.Group>
					))}
				</ClayDropDown.ItemList>
			) : (
				<ClayDropDown.Caption>
					{Liferay.Language.get('no-results-were-found')}
				</ClayDropDown.Caption>
			)}
		</ClayDropDown>
	);
};

export default ReplacementMetricPicker;
