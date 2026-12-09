import * as API from 'shared/api';
import ClayButton from '@clayui/button';
import ClayForm, {ClaySelect} from '@clayui/form';
import ClayModal from '@clayui/modal';
import ErrorDisplay from 'shared/components/ErrorDisplay';
import Label from 'shared/components/form/Label';
import Loading from 'shared/components/Loading';
import MountedModal from 'shared/components/MountedModal';
import React, {useState} from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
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

	const [replacementId, setReplacementId] = useState('');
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

	const renderOptions = (metrics: IOverviewMetricDefinition[]) =>
		metrics.map((option) => (
			<ClaySelect.Option
				key={option.id}
				label={getOverviewMetricName(option)}
				value={option.id}
			/>
		));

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

				<ClaySelect
					id="delete-metric-replacement"
					onChange={(event) => setReplacementId(event.target.value)}
					value={selectedId}
				>
					<ClaySelect.OptGroup
						label={Liferay.Language.get('suggested')}
					>
						{renderOptions(suggested)}
					</ClaySelect.OptGroup>

					{!!custom.length && (
						<ClaySelect.OptGroup
							label={Liferay.Language.get('custom-metrics')}
						>
							{renderOptions(custom)}
						</ClaySelect.OptGroup>
					)}
				</ClaySelect>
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
