import * as API from 'shared/api';
import ClayButton from '@clayui/button';
import ClayForm from '@clayui/form';
import ClayModal from '@clayui/modal';
import Label from 'shared/components/form/Label';
import React, {useState} from 'react';
import ReplacementMetricPicker from 'lifecycle/components/ReplacementMetricPicker';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {getOverviewMetricName} from 'lifecycle/utils/lifecycleLabels';
import {sub} from 'shared/util/lang';
import {usePageConfig} from 'shared/context/pageConfig';

interface IDeleteMetricModalProps {
	metric: IOverviewMetricDefinition;
	allMetrics: IOverviewMetricDefinition[];
	observer: React.ComponentProps<typeof ClayModal>['observer'];
	onClose: () => void;
	onDeleted: (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => void;
}

const DeleteMetricModal: React.FC<IDeleteMetricModalProps> = ({
	allMetrics,
	metric,
	observer,
	onClose,
	onDeleted,
}) => {
	const {groupId} = usePageConfig();

	const [replacementId, setReplacementId] = useState('');
	const [submitting, setSubmitting] = useState(false);

	const candidates = allMetrics.filter(({id}) => id !== metric.id);

	const replacement = replacementId
		? candidates.find(({id}) => id === replacementId)
		: candidates.find(
				({accountLifecycleMetricSource}) =>
					accountLifecycleMetricSource ===
					OverviewMetricSource.Suggested
			) ??
			candidates.find(
				({accountLifecycleMetricSource}) =>
					accountLifecycleMetricSource === OverviewMetricSource.Custom
			);

	const name = getOverviewMetricName(metric);

	const handleDelete = async () => {
		if (!replacement) {
			return;
		}

		setSubmitting(true);

		try {
			await API.overviewMetrics.deleteOverviewMetric({
				groupId,
				metricId: metric.id,
				replacementMetricId: replacement.id,
			});
		}
		catch {
			setSubmitting(false);

			addAlert({
				alertType: Alert.Types.Error,
				message: Liferay.Language.get(
					'the-delete-process-failed-to-complete.-try-again-later'
				),
			});

			return;
		}

		addAlert({
			alertType: Alert.Types.Success,
			message: sub(
				Liferay.Language.get('x-was-deleted-and-replaced-with-x'),
				[name, getOverviewMetricName(replacement)]
			) as string,
		});

		onDeleted(metric.id, replacement);

		onClose();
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

				<ClayForm.Group className="form-root mb-0">
					<Label htmlFor="delete-metric-replacement" required>
						{Liferay.Language.get('replacement-metric')}
					</Label>

					<ReplacementMetricPicker
						id="delete-metric-replacement"
						metrics={candidates}
						onSelect={({id}) => setReplacementId(id)}
						selectedMetric={replacement}
					/>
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

export default DeleteMetricModal;
