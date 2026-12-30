jest.mock('shared/util/request');

import * as api from 'shared/api/overview-metrics';
import sendRequest from 'shared/util/request';
import {OverviewMetricSource} from 'lifecycle/utils/types';

const METRIC = {
	description: 'Accounts with annual revenue above 1,000M.',
	filterMetadata: '{}',
	filterString: '((account.annualRevenue gt 1000))',
	name: 'Big Accounts',
};

const CHANNEL_ID = '45';

const GROUP_ID = '23';

const requestMock = sendRequest as unknown as jest.Mock & {
	clearResponseData: () => void;
	setResponseData: (data: unknown) => void;
};

const serverMetrics = [
	{
		accountLifecycleMetricSource: OverviewMetricSource.Suggested,
		accountLifecycles: [],
		description: '',
		id: 'suggested-total-accounts',
		key: 'total-accounts',
		name: '',
	},
	{
		accountLifecycleMetricSource: OverviewMetricSource.Suggested,
		accountLifecycles: [],
		description: '',
		id: 'suggested-new-accounts',
		key: 'new-accounts',
		name: '',
	},
	{
		accountLifecycleMetricSource: OverviewMetricSource.Suggested,
		accountLifecycles: [],
		description: '',
		id: 'suggested-stalled-accounts',
		key: 'stalled-accounts',
		name: '',
	},
	{
		accountLifecycleMetricSource: OverviewMetricSource.Custom,
		accountLifecycles: [],
		description: 'Accounts with no activity.',
		id: '7',
		name: 'Stalled Prospects',
	},
];

const serverResponse = {
	items: serverMetrics,
	lastPage: 1,
	page: 1,
	pageSize: serverMetrics.length,
	totalCount: serverMetrics.length,
};

describe('overview metrics API', () => {
	beforeEach(() => {
		requestMock.mockClear();
	});

	afterEach(() => {
		requestMock.clearResponseData();
	});

	it('returns the items of the response', async () => {
		requestMock.setResponseData(serverResponse);

		const metrics = await api.fetchOverviewMetrics({
			channelId: CHANNEL_ID,
			groupId: GROUP_ID,
		});

		expect(metrics.map(({id}) => id)).toEqual(
			serverMetrics.map(({id}) => id)
		);
	});

	it('requests the whole list of metrics without a search or a source', async () => {
		requestMock.setResponseData(serverResponse);

		await api.fetchOverviewMetrics({channelId: CHANNEL_ID, groupId: '23'});

		expect(sendRequest).toHaveBeenCalledWith({
			data: {channelId: '45'},
			method: 'GET',
			path: 'contacts/23/account-lifecycle-metric',
		});
	});

	it('creates a metric with the name and description trimmed', () => {
		api.createOverviewMetric({
			channelId: CHANNEL_ID,
			draft: {
				...METRIC,
				description: `  ${METRIC.description}  `,
				name: `  ${METRIC.name}  `,
			},
			groupId: GROUP_ID,
		});

		expect(sendRequest).toHaveBeenCalledWith({
			data: {accountLifecycleMetric: METRIC},
			method: 'POST',
			path: 'contacts/23/account-lifecycle-metric?channelId=45',
		});
	});

	it('passes any other error through unchanged', async () => {
		const failure = Object.assign(new Error('Request error'), {
			status: 500,
		});

		requestMock.mockRejectedValueOnce(failure);

		await expect(
			api.createOverviewMetric({
				channelId: CHANNEL_ID,
				draft: METRIC,
				groupId: GROUP_ID,
			})
		).rejects.toBe(failure);
	});

	it('updates a metric', () => {
		api.updateOverviewMetric({
			draft: {...METRIC, id: 'm1'},
			groupId: GROUP_ID,
		});

		expect(sendRequest).toHaveBeenCalledWith(
			expect.objectContaining({
				method: 'PUT',
				path: 'contacts/23/account-lifecycle-metric/m1',
			})
		);
	});

	it('deletes a metric with its replacement', () => {
		api.deleteOverviewMetric({
			groupId: '23',
			metricId: 'm1',
			replacementMetricId: 'm2',
		});

		expect(sendRequest).toHaveBeenCalledWith({
			data: {replacementMetricId: 'm2'},
			method: 'DELETE',
			path: 'contacts/23/account-lifecycle-metric/m1',
		});
	});
});
