import * as mock from 'shared/api/overview-metrics-mock';
import sendRequest from 'shared/util/request';
import {ENABLE_LIFECYCLE_METRICS_MOCK_DATA} from 'shared/util/feature-flags';
import ValidationError from 'shared/util/ValidationError';
import {OverviewMetricKey, OverviewMetricSource} from 'lifecycle/utils/types';

export interface IOverviewMetricLifecycle {
	externalReferenceCode: string;
	id: string;
	name: string;
}

export interface IOverviewMetricDefinition {
	authorId?: string | null;
	authorName?: string | null;
	createDate?: number | null;
	description: string;
	externalReferenceCode?: string;
	filterMetadata?: string | null;
	filterString?: string;
	id: string;
	key?: OverviewMetricKey;
	lifecycles: IOverviewMetricLifecycle[];
	modifiedDate?: number | null;
	name: string;
	source: OverviewMetricSource;
}

export interface IOverviewMetricDraft {
	description: string;
	filterMetadata?: string | null;
	filterString?: string;
	id?: string;
	name: string;
}

// A card of a lifecycle is sent either as the ID of an existing metric or as
// the draft of a new custom metric, which the engine creates with the lifecycle.

export type IOverviewMetricEntry =
	| Pick<IOverviewMetricDefinition, 'id'>
	| Omit<IOverviewMetricDraft, 'id'>;

export interface IFetchOverviewMetrics {
	channelId: string;
	groupId: string;
}

export interface ICreateOverviewMetric {
	channelId: string;
	draft: IOverviewMetricDraft;
	groupId: string;
}

export interface IUpdateOverviewMetric {
	draft: IOverviewMetricDraft & {id: string};
	groupId: string;
}

export interface IDeleteOverviewMetric {
	groupId: string;
	metricId: string;
	replacementMetricId: string;
}

export const buildOverviewMetricPayload = ({
	description,
	filterMetadata,
	filterString,
	name,
}: IOverviewMetricDraft) => ({
	description: description.trim(),
	filterMetadata,
	filterString,
	name: name.trim(),
});

const NAME_IS_ALREADY_USED = 'name-is-already-used';

const getOverviewMetricsPath = (groupId: string) =>
	`contacts/${groupId}/account-lifecycle-metric`;

export const toNameError = (error: Error): never => {
	if (error.message === NAME_IS_ALREADY_USED) {
		throw new ValidationError(
			'name',
			Liferay.Language.get(
				'a-metric-already-exists-with-that-name.-please-enter-a-different-name'
			)
		);
	}

	throw error;
};

// The engine returns every metric of the property at once. The frontend
// searches and sorts them, because the suggested metrics are translated here.

export const fetchOverviewMetrics = async ({
	channelId,
	groupId,
}: IFetchOverviewMetrics): Promise<IOverviewMetricDefinition[]> => {
	if (ENABLE_LIFECYCLE_METRICS_MOCK_DATA) {
		return mock.fetchAll();
	}

	return sendRequest({
		data: {channelId},
		method: 'GET',
		path: getOverviewMetricsPath(groupId),
	}).then(({items}) => items);
};

export const createOverviewMetric = ({
	channelId,
	draft,
	groupId,
}: ICreateOverviewMetric): Promise<IOverviewMetricDefinition> => {
	if (ENABLE_LIFECYCLE_METRICS_MOCK_DATA) {
		return mock.create(draft);
	}

	return sendRequest({
		data: {accountLifecycleMetric: buildOverviewMetricPayload(draft)},
		method: 'POST',
		path: `${getOverviewMetricsPath(groupId)}?channelId=${channelId}`,
	}).catch(toNameError);
};

export const updateOverviewMetric = ({
	draft,
	groupId,
}: IUpdateOverviewMetric): Promise<IOverviewMetricDefinition> => {
	if (ENABLE_LIFECYCLE_METRICS_MOCK_DATA) {
		return mock.update(draft);
	}

	return sendRequest({
		data: {accountLifecycleMetric: buildOverviewMetricPayload(draft)},
		method: 'PUT',
		path: `${getOverviewMetricsPath(groupId)}/${draft.id}`,
	}).catch(toNameError);
};

export const deleteOverviewMetric = ({
	groupId,
	metricId,
	replacementMetricId,
}: IDeleteOverviewMetric): Promise<unknown> => {
	if (ENABLE_LIFECYCLE_METRICS_MOCK_DATA) {
		return mock.remove(metricId, replacementMetricId);
	}

	return sendRequest({
		data: {replacementMetricId},
		method: 'DELETE',
		path: `${getOverviewMetricsPath(groupId)}/${metricId}`,
	});
};
