jest.mock('shared/util/request');

let mockLifecycleMetricsMockData = false;

jest.mock('shared/util/feature-flags', () => ({
	...jest.requireActual('shared/util/feature-flags'),
	get ENABLE_LIFECYCLE_METRICS_MOCK_DATA() {
		return mockLifecycleMetricsMockData;
	},
}));

import sendRequest from 'shared/util/request';
import {
	createLifecycle,
	fetchLifecycle,
	fetchOverviewMetricValues,
	updateLifecycleOverviewMetrics,
} from '../lifecycle';
import {createOverviewMetric, updateOverviewMetric} from '../overview-metrics';
import {MOCK_FAILING_OVERVIEW_METRIC_ID} from 'lifecycle/utils/lifecycleMetricsMock';
import {getOverviewMetricName} from 'lifecycle/utils/lifecycleLabels';
import {OverviewMetricSource} from 'lifecycle/utils/types';

const newLifecycle = {
	channelId: '123',
	description: 'Qualified accounts',
	groupId: '23',
	name: 'Hub',
	stages: [],
};

describe('Lifecycle metrics API', () => {
	beforeEach(() => {
		(sendRequest as jest.Mock).mockClear();
	});

	describe('with the backend', () => {
		beforeAll(() => {
			mockLifecycleMetricsMockData = false;
		});

		it('creates a lifecycle with the chosen metrics', () => {
			createLifecycle({
				...newLifecycle,
				accountLifecycleMetrics: [{id: '1'}, {id: '2'}, {id: '3'}],
			});

			expect(sendRequest).toHaveBeenCalledWith(
				expect.objectContaining({
					data: {
						accountLifecycle: expect.objectContaining({
							accountLifecycleMetrics: [
								{id: '1'},
								{id: '2'},
								{id: '3'},
							],
						}),
					},
					method: 'POST',
				})
			);
		});

		it('leaves the metrics out of a lifecycle created without them', () => {
			createLifecycle(newLifecycle);

			expect(
				(sendRequest as jest.Mock).mock.calls[0][0].data.accountLifecycle
			).not.toHaveProperty('accountLifecycleMetrics');
		});

		it('saves the metrics of a lifecycle in place and returns the saved ones', async () => {
			const accountLifecycleMetrics: [
				{id: string},
				{id: string},
				{id: string},
			] = [{id: '1'}, {id: '2'}, {id: '3'}];

			(sendRequest as jest.Mock).mockResolvedValueOnce({
				accountLifecycleMetrics: [{id: '1'}, {id: '2'}, {id: '3'}],
				id: '9',
			});

			await expect(
				updateLifecycleOverviewMetrics({
					accountLifecycleMetrics,
					groupId: '23',
					lifecycleId: '9',
				})
			).resolves.toEqual([{id: '1'}, {id: '2'}, {id: '3'}]);

			expect(sendRequest).toHaveBeenCalledWith({
				data: {accountLifecycleMetrics},
				method: 'PATCH',
				path: 'contacts/23/account-lifecycle/9',
			});
		});

		it('reads the card values filtered by country and industry', () => {
			fetchOverviewMetricValues({
				country: 'Brazil',
				groupId: '23',
				industry: 'Banking',
				lifecycleId: '9',
			});

			expect(sendRequest).toHaveBeenCalledWith({
				data: {country: 'Brazil', industry: 'Banking'},
				method: 'GET',
				path: 'contacts/23/account-lifecycle/9/overview',
			});
		});
	});

	describe('with mock data', () => {
		beforeAll(() => {
			mockLifecycleMetricsMockData = true;
		});

		afterAll(() => {
			mockLifecycleMetricsMockData = false;
		});

		it('gives a new lifecycle the suggested metrics', async () => {
			(sendRequest as jest.Mock).mockResolvedValueOnce({id: '41'});

			const lifecycle = await createLifecycle(newLifecycle);

			expect(
				lifecycle.accountLifecycleMetrics?.map(({key, source}) => ({
					key,
					source,
				}))
			).toEqual([
				{key: 'total-accounts', source: OverviewMetricSource.Suggested},
				{key: 'new-accounts', source: OverviewMetricSource.Suggested},
				{
					key: 'stalled-accounts',
					source: OverviewMetricSource.Suggested,
				},
			]);
		});

		it('does not send the metrics to the backend', async () => {
			(sendRequest as jest.Mock).mockResolvedValueOnce({id: '42'});

			await createLifecycle({
				...newLifecycle,
				accountLifecycleMetrics: [{id: 'suggested-stalled-accounts'}, {id: 'suggested-total-accounts'}, {id: 'suggested-new-accounts'}],
			});

			expect(
				(sendRequest as jest.Mock).mock.calls[0][0].data
					.accountLifecycle
			).not.toHaveProperty('accountLifecycleMetrics');
		});

		it('reads back the metrics a lifecycle was created with', async () => {
			(sendRequest as jest.Mock).mockResolvedValueOnce({id: '43'});

			await createLifecycle({
				...newLifecycle,
				accountLifecycleMetrics: [{id: 'suggested-stalled-accounts'}, {id: 'suggested-total-accounts'}, {id: 'suggested-stalled-accounts'}],
			});

			(sendRequest as jest.Mock).mockResolvedValueOnce({id: '43'});

			const lifecycle = await fetchLifecycle({
				groupId: '23',
				lifecycleId: '43',
			});

			expect(lifecycle.accountLifecycleMetrics?.map(({id}) => id)).toEqual([
				'suggested-stalled-accounts',
				'suggested-total-accounts',
				'suggested-stalled-accounts',
			]);
		});

		it('reads back saved metrics without calling the backend', async () => {
			await updateLifecycleOverviewMetrics({
				groupId: '23',
				lifecycleId: '44',
				accountLifecycleMetrics: [{id: 'suggested-new-accounts'}, {id: 'custom-at-risk-accounts'}, {id: 'suggested-total-accounts'}],
			});

			expect(sendRequest).not.toHaveBeenCalled();

			(sendRequest as jest.Mock).mockResolvedValueOnce({id: '44'});

			const lifecycle = await fetchLifecycle({
				groupId: '23',
				lifecycleId: '44',
			});

			expect(lifecycle.accountLifecycleMetrics?.map(getOverviewMetricName)).toEqual([
				'New Accounts',
				'At Risk Accounts',
				'Total Accounts',
			]);
		});

		it('rejects metrics that do not exist', async () => {
			await expect(
				updateLifecycleOverviewMetrics({
					groupId: '23',
					lifecycleId: '45',
					accountLifecycleMetrics: [{id: 'unknown'}, {id: 'suggested-new-accounts'}, {id: 'suggested-new-accounts'}],
				})
			).rejects.toThrow();
		});

		it('gives suggested metrics a trend, custom metrics none, and fails one card on its own', async () => {
			await updateLifecycleOverviewMetrics({
				groupId: '23',
				lifecycleId: '46',
				accountLifecycleMetrics: [{id: 'suggested-new-accounts'}, {id: 'custom-at-risk-accounts'}, {id: MOCK_FAILING_OVERVIEW_METRIC_ID}],
			});

			const [suggested, custom, failing] =
				await fetchOverviewMetricValues({
					country: 'Brazil',
					groupId: '23',
					lifecycleId: '46',
				});

			expect(sendRequest).not.toHaveBeenCalled();

			expect(suggested).toEqual(
				expect.objectContaining({
					error: false,
					metricId: 'suggested-new-accounts',
					trend: expect.objectContaining({
						percentage: expect.any(Number),
					}),
				})
			);
			expect(custom).toEqual(
				expect.objectContaining({
					error: false,
					metricId: 'custom-at-risk-accounts',
					trend: null,
				})
			);
			expect(failing).toEqual(
				expect.objectContaining({
					error: true,
					metricId: MOCK_FAILING_OVERVIEW_METRIC_ID,
				})
			);
		});

		it('lets a created metric fill a card, counting zero accounts', async () => {
			const metric = await createOverviewMetric({channelId: '123', draft: {
				description: 'Accounts in Brazil.',
				filterString: "(account.country eq 'Brazil')",
				name: 'Brazilian Accounts',
			}, groupId: '23'});

			expect(metric.source).toBe(OverviewMetricSource.Custom);

			await updateLifecycleOverviewMetrics({
				groupId: '23',
				lifecycleId: '47',
				accountLifecycleMetrics: [{id: metric.id}, {id: 'suggested-new-accounts'}, {id: 'suggested-total-accounts'}],
			});

			const [value] = await fetchOverviewMetricValues({
				groupId: '23',
				lifecycleId: '47',
			});

			expect(value).toEqual({
				error: false,
				metricId: metric.id,
				trend: null,
				value: 0,
			});
		});

		it('updates a metric in every lifecycle that uses it', async () => {
			const metric = await createOverviewMetric({channelId: '123', draft: {
				description: 'Accounts in Chile.',
				name: 'Chilean Accounts',
			}, groupId: '23'});

			await updateLifecycleOverviewMetrics({
				groupId: '23',
				lifecycleId: '48',
				accountLifecycleMetrics: [{id: metric.id}, {id: metric.id}, {id: 'suggested-new-accounts'}],
			});

			await updateOverviewMetric({draft: {
				description: 'Accounts in Chile and Peru.',
				id: metric.id,
				name: 'Andean Accounts',
			}, groupId: '23'});

			(sendRequest as jest.Mock).mockResolvedValueOnce({id: '48'});

			const lifecycle = await fetchLifecycle({
				groupId: '23',
				lifecycleId: '48',
			});

			expect(lifecycle.accountLifecycleMetrics?.map(getOverviewMetricName)).toEqual([
				'Andean Accounts',
				'Andean Accounts',
				'New Accounts',
			]);
		});
	});
});
