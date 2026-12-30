jest.mock('shared/util/request');

import sendRequest from 'shared/util/request';
import {
	createLifecycle,
	fetchOverviewMetricValues,
	updateLifecycleOverviewMetrics,
} from '../lifecycle';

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

	it('creates a lifecycle with the chosen metrics', () => {
		createLifecycle({
			...newLifecycle,
			accountLifecycleMetrics: [{id: '1'}, {id: '2'}, {id: '3'}],
		});

		expect(sendRequest).toHaveBeenCalledWith(
			expect.objectContaining({
				data: {
					accountLifecycle: expect.objectContaining({
						accountLifecycleMetricDefinitions: [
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
		).not.toHaveProperty('accountLifecycleMetricDefinitions');
	});

	it('saves the metrics of a lifecycle in place and returns the saved ones', async () => {
		const accountLifecycleMetrics: [
			{id: string},
			{id: string},
			{id: string},
		] = [{id: '1'}, {id: '2'}, {id: '3'}];

		(sendRequest as jest.Mock).mockResolvedValueOnce({
			accountLifecycleMetricDefinitions: [
				{id: '1'},
				{id: '2'},
				{id: '3'},
			],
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
