import LifecycleNotFound from 'lifecycle/components/LifecycleNotFound';
import LifecyclesPage from 'lifecycle/components/LifecyclesPage';
import Loading from 'shared/components/Loading';
import NavigationWarning from 'shared/components/NavigationWarning';
import OverviewMetricsEditor from 'lifecycle/components/OverviewMetricsEditor';
import React, {useEffect, useState} from 'react';
import {
	getDefaultOverviewMetrics,
	saveLifecycleOverviewMetrics,
} from 'lifecycle/utils/overviewMetrics';
import {getOverviewMetricCardIndex} from 'lifecycle/utils/lifecycleRoutes';
import {ILifecycleDetail} from 'shared/api/lifecycle';
import {setUriQueryValues} from 'shared/util/url';
import {useFetchLifecycle} from 'lifecycle/hooks/useFetchLifecycle';
import {useOverviewMetricsEditor} from 'lifecycle/hooks/useOverviewMetricsEditor';
import {usePageConfig} from 'shared/context/pageConfig';

interface IOverviewMetricsRouteEditorProps {
	lifecycle: ILifecycleDetail;
}

const OverviewMetricsRouteEditor: React.FC<
	IOverviewMetricsRouteEditorProps
> = ({lifecycle}) => {
	const {
		groupId,
		lifecycleURL,
		params: {card, lifecycleId},
	} = usePageConfig();

	const [leaving, setLeaving] = useState(false);

	const backURL = setUriQueryValues({lifecycleId}, lifecycleURL);

	const editor = useOverviewMetricsEditor({
		card: getOverviewMetricCardIndex(card),
		slots:
			lifecycle.accountLifecycleMetricDefinitions ??
			getDefaultOverviewMetrics(),
	});

	useEffect(() => {
		if (leaving) {
			Liferay.Util.navigate(backURL);
		}
	}, [backURL, leaving]);

	return (
		<>
			<NavigationWarning when={editor.hasUnsavedChanges && !leaving} />

			<OverviewMetricsEditor
				editor={editor}
				lifecycleExternalReferenceCode={lifecycle.externalReferenceCode}
				lifecycleName={lifecycle.name ?? ''}
				onCancel={() => setLeaving(true)}
				onSave={async (slots) => {
					await saveLifecycleOverviewMetrics({
						groupId,
						lifecycleId: lifecycle.id,
						slots,
					});

					setLeaving(true);
				}}
				title={Liferay.Language.get('edit-overview-metrics')}
			/>
		</>
	);
};

const EditLifecycleOverviewMetrics = () => {
	const {
		params: {lifecycleId},
	} = usePageConfig();

	const {error, lifecycle, loading} = useFetchLifecycle({lifecycleId});

	if (loading) {
		return (
			<LifecyclesPage showTitle={false}>
				<Loading />
			</LifecyclesPage>
		);
	}

	if (error || !lifecycle) {
		return <LifecycleNotFound />;
	}

	return <OverviewMetricsRouteEditor lifecycle={lifecycle} />;
};

export default EditLifecycleOverviewMetrics;
