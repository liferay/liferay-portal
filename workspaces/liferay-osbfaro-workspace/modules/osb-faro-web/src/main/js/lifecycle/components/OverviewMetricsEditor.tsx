import BaseEditPage from 'shared/components/base-edit-page';
import Breadcrumbs from 'shared/components/Breadcrumbs';
import ChangeMetricMenu from 'lifecycle/components/ChangeMetricMenu';
import ClayLabel from '@clayui/label';
import ConfirmationModal from 'shared/components/ConfirmationModal';
import LifecycleErrorAlert from 'lifecycle/components/LifecycleErrorAlert';
import MetricDefinitionForm from 'lifecycle/components/MetricDefinitionForm';
import OverviewMetricsPanel from 'lifecycle/components/OverviewMetricsPanel';
import React, {useState} from 'react';
import SelectMetricModal from 'lifecycle/components/SelectMetricModal';
import SuggestedMetricDetails from 'lifecycle/components/SuggestedMetricDetails';
import {Alert} from 'shared/types';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {addAlert} from 'shared/util/alerts';
import {getMetricCardLabel} from 'lifecycle/utils/lifecycleLabels';
import {
	isOverviewMetricDefinition,
	isSuggestedOverviewMetric,
	OverviewMetricSlot,
	toOverviewMetricDraft,
} from 'lifecycle/utils/overviewMetrics';
import {getMetricIdentity} from 'lifecycle/utils/metricForm';
import {OverviewMetricCardNumber} from 'lifecycle/utils/lifecycleRoutes';
import {OverviewMetricsEditor as OverviewMetricsEditorState} from 'lifecycle/hooks/useOverviewMetricsEditor';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {useModal} from '@clayui/modal';
import ValidationError from 'shared/util/ValidationError';

const getMetricTypeLabel = (metric: OverviewMetricSlot) => {
	if (isSuggestedOverviewMetric(metric)) {
		return Liferay.Language.get('suggested');
	}

	if (metric.id) {
		return Liferay.Language.get('custom-metric');
	}

	return Liferay.Language.get('new-metric');
};

interface IOverviewMetricsEditorProps {
	editor: OverviewMetricsEditorState;
	lifecycleExternalReferenceCode?: string;
	lifecycleName: string;
	onCancel: () => void;
	onMetricDeleted?: (
		deletedId: string,
		replacement: IOverviewMetricDefinition
	) => void;
	onSave: (
		slots: OverviewMetricSlots<OverviewMetricSlot>
	) => Promise<unknown> | void;
	title: string;
}

const OverviewMetricsEditor: React.FC<IOverviewMetricsEditorProps> = ({
	editor,
	lifecycleExternalReferenceCode,
	lifecycleName,
	onCancel,
	onMetricDeleted,
	onSave,
	title,
}) => {
	const [saving, setSaving] = useState(false);

	const selectMetricModal = useModal();

	const unsavedChangesModal = useModal();

	const {
		alertCount,
		alertMessages,
		blurField,
		complete,
		createMetric,
		dismissAlert,
		errorCards,
		hasUnsavedChanges,
		isFieldErrorVisible,
		replaceDeletedMetric,
		select,
		selectMetric,
		selectedIndex,
		selectedMetric,
		setComplete,
		slots,
		updateDraft,
		validate,
	} = editor;

	if (!slots || !complete || !selectedMetric) {
		return null;
	}

	const handleCreateMetric = () => createMetric();

	const handleSelectCard = (index: number) => select(index);

	const handleSelectExistingMetric = () =>
		selectMetricModal.onOpenChange(true);

	const cancel = () => {
		if (hasUnsavedChanges) {
			unsavedChangesModal.onOpenChange(true);
		}
		else {
			onCancel();
		}
	};

	const save = () => {
		if (!validate()) {
			return;
		}

		setSaving(true);

		Promise.resolve(onSave(slots))
			.catch((error) =>
				addAlert({
					alertType: Alert.Types.Error,
					message:
						error instanceof ValidationError
							? error.message
							: Liferay.Language.get(
									'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
								),
				})
			)
			.finally(() => setSaving(false));
	};

	const suggested = isSuggestedOverviewMetric(selectedMetric);

	return (
		<BaseEditPage className="d-flex flex-column" documentTitle={title}>
			<BaseEditPage.Toolbar onBack={cancel} title={title}>
				<BaseEditPage.Toolbar.Cancel onClick={cancel} />

				<BaseEditPage.Toolbar.Save
					disabled={saving}
					label={Liferay.Language.get('save')}
					onClick={save}
				/>
			</BaseEditPage.Toolbar>

			<BaseEditPage.Body>
				<BaseEditPage.Sidebar
					label={Liferay.Language.get('overview-metrics')}
					position="left"
				>
					<OverviewMetricsPanel
						complete={complete}
						errorCards={errorCards}
						onSelect={handleSelectCard}
						selectedIndex={selectedIndex}
						slots={slots}
					/>
				</BaseEditPage.Sidebar>

				<BaseEditPage.Main className="page-container">
					<nav aria-label={Liferay.Language.get('breadcrumb')}>
						<Breadcrumbs
							items={[
								{label: lifecycleName},
								{
									label: Liferay.Language.get(
										'overview-metrics'
									),
								},
								{
									active: true,
									label: getMetricCardLabel(selectedIndex),
								},
							]}
							onClick={cancel}
						/>
					</nav>

					<LifecycleErrorAlert
						alertCount={alertCount}
						messages={alertMessages}
						onClose={() => dismissAlert()}
					/>

					{isOverviewMetricDefinition(selectedMetric) && suggested ? (
						<SuggestedMetricDetails
							metric={selectedMetric}
							onCreateMetric={handleCreateMetric}
							onSelectExistingMetric={handleSelectExistingMetric}
						/>
					) : (
						<>
							<div className="align-items-start d-flex justify-content-between mb-4">
								<ClayLabel displayType="secondary">
									{getMetricTypeLabel(selectedMetric)}
								</ClayLabel>

								<ChangeMetricMenu
									onCreate={handleCreateMetric}
									onSelectExisting={
										handleSelectExistingMetric
									}
								/>
							</div>

							<MetricDefinitionForm
								isFieldErrorVisible={isFieldErrorVisible}
								key={`${selectedIndex}-${getMetricIdentity(selectedMetric)}`}
								lifecycleExternalReferenceCode={
									lifecycleExternalReferenceCode
								}
								metric={toOverviewMetricDraft(selectedMetric)}
								onChange={(draft) => updateDraft(draft)}
								onCompletenessChange={(complete) =>
									setComplete(complete)
								}
								onFieldBlur={(id) => blurField(id)}
							/>
						</>
					)}
				</BaseEditPage.Main>
			</BaseEditPage.Body>

			{selectMetricModal.open && (
				<SelectMetricModal
					cardNumber={(selectedIndex + 1) as OverviewMetricCardNumber}
					currentMetricId={selectedMetric.id ?? ''}
					observer={selectMetricModal.observer}
					onClose={() => selectMetricModal.onOpenChange(false)}
					onMetricDeleted={(deletedId, replacement) => {
						replaceDeletedMetric(deletedId, replacement);

						onMetricDeleted?.(deletedId, replacement);

						selectMetricModal.onOpenChange(false);
					}}
					onSelect={(metric) => selectMetric(metric)}
				/>
			)}

			{unsavedChangesModal.open && (
				<ConfirmationModal
					cancelMessage={Liferay.Language.get('stay-on-page')}
					message={Liferay.Language.get(
						'you-have-unsaved-changes-to-the-overview-metrics-that-will-be-discarded-by-navigating-away-from-this-page.-do-you-want-to-leave-and-discard-your-changes'
					)}
					observer={unsavedChangesModal.observer}
					onClose={() => unsavedChangesModal.onOpenChange(false)}
					onSubmit={onCancel}
					submitButtonDisplay="warning"
					submitMessage={Liferay.Language.get('leave-page')}
					title={Liferay.Language.get('unsaved-changes')}
					type="warning"
				/>
			)}
		</BaseEditPage>
	);
};

export default OverviewMetricsEditor;
