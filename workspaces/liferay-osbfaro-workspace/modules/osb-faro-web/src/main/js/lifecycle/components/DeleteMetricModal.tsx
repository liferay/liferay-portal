import * as API from 'shared/api';
import ClayButton from '@clayui/button';
import ClayDropDown from '@clayui/drop-down';
import ClayForm from '@clayui/form';
import ClayModal from '@clayui/modal';
import Label from 'shared/components/form/Label';
import MountedModal from 'shared/components/MountedModal';
import React, {useState} from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {Icon} from '@clayui/core';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {
	getOverviewMetricName,
	matchesOverviewMetricName,
} from 'lifecycle/utils/lifecycleLabels';
import {sub} from 'shared/util/lang';
import {usePageConfig} from 'shared/context/pageConfig';

interface IDeleteMetricModalContentProps {
	metric: IOverviewMetricDefinition;
	allMetrics: IOverviewMetricDefinition[];
	observer: React.ComponentProps<typeof ClayModal>['observer'];
	onClose: () => void;
	onDeleted: (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => void;
}

const DeleteMetricModalContent: React.FC<IDeleteMetricModalContentProps> = ({
	allMetrics,
	metric,
	observer,
	onClose,
	onDeleted,
}) => {
	const {groupId} = usePageConfig();

	const [open, setOpen] = useState(false);
	const [replacementId, setReplacementId] = useState('');
	const [search, setSearch] = useState('');
	const [submitting, setSubmitting] = useState(false);

	const suggested = allMetrics.filter(
		({id, source}) =>
			id !== metric.id && source === OverviewMetricSource.Suggested
	);
	const custom = allMetrics.filter(
		({id, source}) =>
			id !== metric.id && source === OverviewMetricSource.Custom
	);

	const selectedId = replacementId || [...suggested, ...custom][0]?.id || '';

	const replacement = [...suggested, ...custom].find(
		({id}) => id === selectedId
	);

	const name = getOverviewMetricName(metric);

	const handleDelete = () => {
		if (!replacement) {
			return;
		}

		setSubmitting(true);

		API.overviewMetrics
			.deleteOverviewMetric({
				groupId,
				metricId: metric.id,
				replacementMetricId: replacement.id,
			})
			.then(
				() => {
					addAlert({
						alertType: Alert.Types.Success,
						message: sub(
							Liferay.Language.get(
								'x-was-deleted-and-replaced-with-x'
							),
							[name, getOverviewMetricName(replacement)]
						) as string,
					});

					onDeleted(metric.id, replacement);

					onClose();
				},
				() => {
					setSubmitting(false);

					addAlert({
						alertType: Alert.Types.Error,
						message: Liferay.Language.get(
							'the-delete-process-failed-to-complete.-try-again-later'
						),
					});
				}
			);
	};

	const matches = (option: IOverviewMetricDefinition) =>
		matchesOverviewMetricName(option, search);

	const groups = [
		{
			header: Liferay.Language.get('suggested'),
			items: suggested.filter(matches),
		},
		{
			header: Liferay.Language.get('custom-metrics'),
			items: custom.filter(matches),
		},
	].filter(({items}) => items.length);

	return (
		<ClayModal observer={observer} status="danger">
			<ClayModal.Header>
				{sub(Liferay.Language.get('delete-x?'), [
					`\u201c${name}\u201d`,
				])}
			</ClayModal.Header>

			<ClayModal.Body>
				<p>
					{Liferay.Language.get(
						'this-metric-will-be-removed-from-all-lifecycles-where-it-is-currently-used.-choose-a-metric-to-replace-it'
					)}
				</p>

				<ClayForm.Group className="form-root mb-0">
					<Label htmlFor="delete-metric-replacement" required>
						{Liferay.Language.get('replacement-metric')}
					</Label>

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
								id="delete-metric-replacement"
							>
								<span className="text-truncate">
									{replacement
										? getOverviewMetricName(replacement)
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
										{(
											option: IOverviewMetricDefinition
										) => (
											<ClayDropDown.Item
												active={
													option.id === selectedId
												}
												key={option.id}
												onClick={() => {
													setReplacementId(option.id);

													setOpen(false);

													setSearch('');
												}}
												symbolRight={
													option.id === selectedId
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
				</ClayForm.Group>
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton
							disabled={submitting}
							displayType="secondary"
							onClick={onClose}
						>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton
							disabled={!replacement || submitting}
							displayType="danger"
							onClick={handleDelete}
						>
							{Liferay.Language.get('delete')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
};

interface IDeleteMetricModalProps {
	metric: IOverviewMetricDefinition;
	allMetrics: IOverviewMetricDefinition[];
	onClose: () => void;
	onDeleted: (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => void;
}

const DeleteMetricModal: React.FC<IDeleteMetricModalProps> = ({
	allMetrics,
	metric,
	onClose,
	onDeleted,
}) => (
	<MountedModal onClose={onClose}>
		{(observer, close) => (
			<DeleteMetricModalContent
				allMetrics={allMetrics}
				metric={metric}
				observer={observer}
				onClose={close}
				onDeleted={onDeleted}
			/>
		)}
	</MountedModal>
);

export default DeleteMetricModal;
