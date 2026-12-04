import * as API from 'shared/api';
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
import {useOverviewMetricsEditor} from 'lifecycle/hooks/useOverviewMetricsEditor';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

interface IOverviewMetricsRouteEditorProps {
	lifecycle: ILifecycleDetail;
}

const OverviewMetricsRouteEditor: React.FC<
	IOverviewMetricsRouteEditorProps
> = ({lifecycle}) => {
	const {
		channelId,
		groupId,
		lifecycleURL,
		params: {card, lifecycleId},
	} = usePageConfig();

	const [leaving, setLeaving] = useState(false);

	const backURL = setUriQueryValues({lifecycleId}, lifecycleURL);

	const editor = useOverviewMetricsEditor({
		card: getOverviewMetricCardIndex(card),
		slots: lifecycle.overviewMetrics ?? getDefaultOverviewMetrics(),
	});

	useEffect(() => {
		if (leaving) {
			Liferay.Util.navigate(backURL);
		}
	}, [backURL, leaving]);

	return (
		<>
			<NavigationWarning when={editor.changed && !leaving} />

			<OverviewMetricsEditor
				editor={editor}
				lifecycleExternalReferenceCode={lifecycle.externalReferenceCode}
				lifecycleName={lifecycle.name ?? ''}
				onCancel={() => setLeaving(true)}
				onSave={(slots) =>
					saveLifecycleOverviewMetrics({
						channelId,
						groupId,
						lifecycleId: lifecycle.id,
						slots,
					}).then(() => setLeaving(true))
				}
				stages={(lifecycle.accountLifecycleStages ?? []).map(
					({name}) => name
				)}
				title={Liferay.Language.get('edit-overview-metrics')}
			/>
		</>
	);
};

const EditLifecycleOverviewMetrics = () => {
	const {
		groupId,
		params: {lifecycleId},
	} = usePageConfig();

	const {
		data: lifecycle,
		error,
		loading,
	} = useRequest({
		dataSourceFn: API.lifecycle.fetchLifecycle,
		variables: {groupId, lifecycleId},
	});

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
