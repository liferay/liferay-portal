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

export interface IFetchOverviewMetrics {
	channelId: string;
	groupId: string;
}

export interface IDeleteOverviewMetric {
	groupId: string;
	metricId: string;
	replacementMetricId: string;
}

const buildPayload = ({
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

const getPath = (groupId: string) =>
	`contacts/${groupId}/account-lifecycle-metric`;

const toNameError = (error: Error): never => {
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

// The engine returns every metric of the property at once, so the frontend
// searches, sorts and paginates them. It cannot be done by the server because
// the suggested metrics are translated here.

const OVERVIEW_METRICS_PAGE_SIZE = 200;

export const fetchOverviewMetrics = async ({
	channelId,
	groupId,
}: IFetchOverviewMetrics): Promise<IOverviewMetricDefinition[]> => {
	if (ENABLE_LIFECYCLE_METRICS_MOCK_DATA) {
		return mock.fetchAll();
	}

	return (
		await sendRequest({
			data: {channelId, page: 1, pageSize: OVERVIEW_METRICS_PAGE_SIZE},
			method: 'GET',
			path: getPath(groupId),
		})
	).items;
};

export const createOverviewMetric = (
	groupId: string,
	channelId: string,
	draft: IOverviewMetricDraft
): Promise<IOverviewMetricDefinition> => {
	if (ENABLE_LIFECYCLE_METRICS_MOCK_DATA) {
		return mock.create(draft);
	}

	return sendRequest({
		data: {accountLifecycleMetric: buildPayload(draft)},
		method: 'POST',
		path: `${getPath(groupId)}?channelId=${channelId}`,
	}).catch(toNameError);
};

export const updateOverviewMetric = (
	groupId: string,
	draft: IOverviewMetricDraft & {id: string}
): Promise<IOverviewMetricDefinition> => {
	if (ENABLE_LIFECYCLE_METRICS_MOCK_DATA) {
		return mock.update(draft);
	}

	return sendRequest({
		data: {accountLifecycleMetric: buildPayload(draft)},
		method: 'PUT',
		path: `${getPath(groupId)}/${draft.id}`,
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
		path: `${getPath(groupId)}/${metricId}`,
	});
};
