import BaseEditPage from 'shared/components/base-edit-page';
import Breadcrumbs from 'shared/components/Breadcrumbs';
import ClayAlert from '@clayui/alert';
import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import ClayLabel from '@clayui/label';
import ConditionChip from 'shared/components/condition-chip/ConditionChip';
import ConditionsPanel from 'shared/components/conditions-panel/ConditionsPanel';
import ConfirmationModal from 'shared/components/ConfirmationModal';
import LifecycleErrorAlert from 'lifecycle/components/LifecycleErrorAlert';
import LifecycleFieldRow from 'lifecycle/components/LifecycleFieldRow';
import MetricDefinitionForm from 'lifecycle/components/MetricDefinitionForm';
import React, {useState} from 'react';
import SelectMetricModal from 'lifecycle/components/SelectMetricModal';
import {Alert} from 'shared/types';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {addAlert} from 'shared/util/alerts';
import {ClayDropDownWithItems} from '@clayui/drop-down';
import {ClayInput} from '@clayui/form';
import {ErrorIcon} from 'lifecycle/components/LifecycleStructure';
import {Heading, Text} from '@clayui/core';
import {
	getOverviewMetricDescription,
	getOverviewMetricName,
} from 'lifecycle/utils/lifecycleLabels';
import {
	getOverviewMetricSlotName,
	isOverviewMetricDefinition,
	isSuggestedOverviewMetric,
	OverviewMetricSlot,
	toOverviewMetricDraft,
} from 'lifecycle/utils/overviewMetrics';
import {getMetricIdentity} from 'lifecycle/utils/metricForm';
import {OverviewMetricCardNumber} from 'lifecycle/utils/lifecycleRoutes';
import {OverviewMetricsEditor as OverviewMetricsEditorState} from 'lifecycle/hooks/useOverviewMetricsEditor';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {sub} from 'shared/util/lang';
import {useModal} from '@clayui/modal';

const getCardLabel = (index: number) =>
	sub(Liferay.Language.get('metric-card-x'), [index + 1]) as string;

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
	stages: string[];
	title: string;
}

const OverviewMetricsEditor: React.FC<IOverviewMetricsEditorProps> = ({
	editor,
	lifecycleExternalReferenceCode,
	lifecycleName,
	onCancel,
	onMetricDeleted,
	onSave,
	stages,
	title,
}) => {
	const [saving, setSaving] = useState(false);

	const [selectingMetric, setSelectingMetric] = useState(false);

	const unsavedChangesModal = useModal();

	const {complete, selectedIndex, selectedMetric, slots} = editor;

	if (!slots || !complete || !selectedMetric) {
		return null;
	}

	const cancel = () => {
		if (editor.changed) {
			unsavedChangesModal.onOpenChange(true);
		}
		else {
			onCancel();
		}
	};

	const save = () => {
		if (!editor.validate()) {
			return;
		}

		setSaving(true);

		Promise.resolve(onSave(slots))
			.catch(() =>
				addAlert({
					alertType: Alert.Types.Error,
					message: Liferay.Language.get(
						'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
					),
				})
			)
			.finally(() => setSaving(false));
	};

	const suggested = isSuggestedOverviewMetric(selectedMetric);

	const changeMetric = (
		<ClayDropDownWithItems
			items={[
				{
					label: Liferay.Language.get('select-existing-metric'),
					onClick: () => setSelectingMetric(true),
					symbolLeft: 'search',
				},
				{
					label: Liferay.Language.get('create-new-metric'),
					onClick: editor.createMetric,
					symbolLeft: 'plus',
				},
			]}
			trigger={
				<ClayButton
					className="flex-shrink-0"
					displayType="secondary"
					size="sm"
				>
					<ClayIcon className="mr-2" symbol="change" />

					{Liferay.Language.get('change-metric')}

					<ClayIcon className="ml-2" symbol="caret-bottom" />
				</ClayButton>
			}
		/>
	);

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
					<ConditionsPanel
						title={Liferay.Language.get('overview-metrics')}
					>
						<div className="c-gap-2 d-flex flex-column px-4 py-3">
							{slots.map((metric, index) => {
								const failed = editor.errorCards[index];

								return (
									<ConditionChip
										key={index}
										label={
											failed ? (
												<ErrorIcon />
											) : (
												getOverviewMetricSlotName(
													metric
												) ||
												Liferay.Language.get(
													'new-metric'
												)
											)
										}
										name={getCardLabel(index)}
										onSelect={() => editor.select(index)}
										overline={getCardLabel(index)}
										selected={index === selectedIndex}
										sticker={
											complete[index] && !failed
												? {
														displayType: 'success',
														symbol: 'check-circle',
													}
												: {
														displayType: 'warning',
														symbol: 'exclamation-circle',
													}
										}
									/>
								);
							})}
						</div>
					</ConditionsPanel>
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
									label: getCardLabel(selectedIndex),
								},
							]}
							onClick={cancel}
						/>
					</nav>

					<LifecycleErrorAlert
						alertCount={editor.alertCount}
						messages={editor.alertMessages}
						onClose={() => editor.dismissAlert()}
					/>

					{suggested && (
						<ClayAlert
							displayType="info"
							title={`${Liferay.Language.get('info')}:`}
						>
							{Liferay.Language.get(
								'this-is-a-suggested-metric-defined-by-liferay,-so-its-criteria-cannot-be-changed.-to-use-different-criteria,-change-the-metric-and-create-a-new-one'
							)}
						</ClayAlert>
					)}

					{isOverviewMetricDefinition(selectedMetric) && suggested ? (
						<>
							<ClayLabel displayType="info">
								{getMetricTypeLabel(selectedMetric)}
							</ClayLabel>

							<div className="mb-5 mt-3">
								<Text size={3}>
									{Liferay.Language.get('name')}
								</Text>

								<div className="align-items-center d-flex justify-content-between">
									<Heading level={2} weight="bold">
										{getOverviewMetricName(selectedMetric)}
									</Heading>

									{changeMetric}
								</div>
							</div>

							<LifecycleFieldRow
								icon="align-left"
								id="overviewMetricDescription"
								label={Liferay.Language.get('description')}
							>
								<ClayInput
									className="bg-white"
									id="overviewMetricDescription"
									readOnly
									value={getOverviewMetricDescription(
										selectedMetric
									)}
								/>
							</LifecycleFieldRow>
						</>
					) : (
						<>
							<div className="align-items-start d-flex justify-content-between mb-4">
								<ClayLabel displayType="secondary">
									{getMetricTypeLabel(selectedMetric)}
								</ClayLabel>

								{changeMetric}
							</div>

							<MetricDefinitionForm
								isFieldErrorVisible={editor.isFieldErrorVisible}
								key={`${selectedIndex}-${getMetricIdentity(selectedMetric)}`}
								lifecycleExternalReferenceCode={
									lifecycleExternalReferenceCode
								}
								metric={toOverviewMetricDraft(selectedMetric)}
								onChange={(draft) => editor.updateDraft(draft)}
								onCompletenessChange={(complete) =>
									editor.setComplete(complete)
								}
								onFieldBlur={(id) => editor.blurField(id)}
								stages={stages}
							/>
						</>
					)}
				</BaseEditPage.Main>
			</BaseEditPage.Body>

			{selectingMetric && (
				<SelectMetricModal
					cardNumber={(selectedIndex + 1) as OverviewMetricCardNumber}
					currentMetricId={selectedMetric.id ?? ''}
					onClose={() => setSelectingMetric(false)}
					onMetricDeleted={(deletedId, replacement) => {
						editor.replaceDeletedMetric(deletedId, replacement);

						onMetricDeleted?.(deletedId, replacement);

						setSelectingMetric(false);
					}}
					onSelect={(metric) => editor.selectMetric(metric)}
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
