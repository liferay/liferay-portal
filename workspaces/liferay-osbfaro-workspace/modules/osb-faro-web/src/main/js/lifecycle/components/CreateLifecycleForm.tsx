import * as API from 'shared/api';
import ErrorDisplay from 'shared/components/ErrorDisplay';
import LifecycleSettingsForm from 'lifecycle/components/LifecycleSettingsForm';
import Loading from 'shared/components/Loading';
import React from 'react';
import {buildCreateLifecyclePayload} from 'lifecycle/utils/lifecyclePayload';
import {IStageConfig} from 'lifecycle/utils/stageConfiguration';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {
	hasNewOverviewMetric,
	toMetricNameError,
	toOverviewMetricEntries,
	updateEditedOverviewMetrics,
} from 'lifecycle/utils/overviewMetrics';
import {sub} from 'shared/util/lang';
import {useLifecycleSettingsForm} from 'lifecycle/hooks/useLifecycleSettingsForm';
import {usePageConfig} from 'shared/context/pageConfig';
import {setUriQueryValues} from 'shared/util/url';

interface ICreateLifecycleFormProps {
	description: string;
	name: string;
	overviewMetrics?: OverviewMetricSlots;
	segmentId?: string;
	stageConfigs: () => IStageConfig[];
}

const CreateLifecycleForm: React.FC<ICreateLifecycleFormProps> = ({
	description,
	name,
	overviewMetrics,
	segmentId,
	stageConfigs: initialStageConfigs,
}) => {
	const {channelId, currentUser, groupId, lifecycleURL} = usePageConfig();

	const form = useLifecycleSettingsForm({
		description,
		name,
		overviewMetrics,
		stageConfigs: initialStageConfigs,
	});

	const {
		catalogError,
		catalogLoading,
		lifecycleDescription,
		lifecycleName,
		refetchCatalog,
		stageConfigs,
		submit,
	} = form;

	if (catalogLoading) {
		return <Loading />;
	}

	if (catalogError) {
		return (
			<div className="align-items-center d-flex justify-content-center py-8">
				<ErrorDisplay onReload={refetchCatalog} spacer />
			</div>
		);
	}

	const handleCreate = () =>
		submit({
			errorMessage: Liferay.Language.get(
				'the-creation-process-failed-to-complete.-try-again-later'
			),
			redirect: ({externalReferenceCode}) => ({
				replace: true,
				url: setUriQueryValues(
					{
						lifecycleId: externalReferenceCode,
					},
					lifecycleURL
				),
			}),
			run: async () => {
				try {
					await updateEditedOverviewMetrics({
						groupId: groupId!,
						slots: form.overviewMetrics,
					});

					return await API.lifecycle.createLifecycle(
						buildCreateLifecyclePayload({
							accountLifecycleMetrics: toOverviewMetricEntries(
								form.overviewMetrics
							),
							channelId: channelId!,
							description: lifecycleDescription,
							groupId: groupId!,
							name: lifecycleName,
							segmentId,
							stageConfigs,
						})
					);
				}
				catch (error) {

					// The lifecycle name was already checked, so a taken name
					// here is the name of a new metric.

					throw hasNewOverviewMetric(form.overviewMetrics)
						? toMetricNameError(error as Error)
						: error;
				}
			},
			successMessage: (lifecycle) =>
				sub(Liferay.Language.get('x-was-created'), [
					lifecycle.name || lifecycleName.trim(),
				]) as string,
		});

	return (
		<LifecycleSettingsForm
			authorName={currentUser.name}
			form={form}
			onSubmit={handleCreate}
			submitLabel={Liferay.Language.get('create-lifecycle')}
			title={Liferay.Language.get('new-lifecycle')}
		/>
	);
};

export default CreateLifecycleForm;
