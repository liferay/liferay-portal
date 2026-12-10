import * as API from 'shared/api';
import ClayButton from '@clayui/button';
import ClayDropDown from '@clayui/drop-down';
import ClayForm from '@clayui/form';
import ClayModal from '@clayui/modal';
import ErrorDisplay from 'shared/components/ErrorDisplay';
import Label from 'shared/components/form/Label';
import Loading from 'shared/components/Loading';
import MountedModal from 'shared/components/MountedModal';
import React, {useState} from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {Icon} from '@clayui/core';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {getOverviewMetricName} from 'lifecycle/utils/lifecycleLabels';
import {sub} from 'shared/util/lang';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

const REPLACEMENT_PAGE_SIZE = 100;

const fetchReplacementMetrics = ({
	channelId,
	groupId,
}: {
	channelId: string;
	groupId: string;
}) =>
	Promise.all(
		[OverviewMetricSource.Suggested, OverviewMetricSource.Custom].map(
			(source) =>
				API.overviewMetrics.fetchOverviewMetricsPage({
					channelId,
					groupId,
					page: 1,
					pageSize: REPLACEMENT_PAGE_SIZE,
					source,
				})
		)
	).then(([suggested, custom]) => ({
		custom: custom.items,
		suggested: suggested.items,
	}));

interface IDeleteMetricModalContentProps {
	metric: IOverviewMetricDefinition;
	observer: React.ComponentProps<typeof ClayModal>['observer'];
	onClose: () => void;
	onDeleted: (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => void;
}

const DeleteMetricModalContent: React.FC<IDeleteMetricModalContentProps> = ({
	metric,
	observer,
	onClose,
	onDeleted,
}) => {
	const {channelId, groupId} = usePageConfig();

	const [open, setOpen] = useState(false);
	const [replacementId, setReplacementId] = useState('');
	const [search, setSearch] = useState('');
	const [submitting, setSubmitting] = useState(false);

	const {data, error, loading, refetch} = useRequest({
		dataSourceFn: fetchReplacementMetrics,
		variables: {channelId: channelId!, groupId: groupId!},
	});

	const suggested = (data?.suggested ?? []).filter(
		({id}) => id !== metric.id
	);
	const custom = (data?.custom ?? []).filter(({id}) => id !== metric.id);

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

	const term = search.trim().toLowerCase();

	const matches = (option: IOverviewMetricDefinition) =>
		getOverviewMetricName(option).toLowerCase().includes(term);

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

	const renderBody = () => {
		if (error) {
			return <ErrorDisplay onReload={refetch} spacer />;
		}

		if (loading) {
			return <Loading />;
		}

		return (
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
									{(option: IOverviewMetricDefinition) => (
										<ClayDropDown.Item
											active={option.id === selectedId}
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
		);
	};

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

				{renderBody()}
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
	onClose: () => void;
	onDeleted: (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => void;
}

const DeleteMetricModal: React.FC<IDeleteMetricModalProps> = ({
	metric,
	onClose,
	onDeleted,
}) => (
	<MountedModal onClose={onClose}>
		{(observer, close) => (
			<DeleteMetricModalContent
				metric={metric}
				observer={observer}
				onClose={close}
				onDeleted={onDeleted}
			/>
		)}
	</MountedModal>
);

export default DeleteMetricModal;
