import starredAccountsConfig from '../../configs/starredAccounts';
import {fetchStarredAccountsCounts} from 'shared/api/connector';

jest.mock('shared/api/connector', () => ({
	fetchStarredAccountsCounts: jest.fn(() =>
		Promise.resolve({enriched: 964, matched: 1102, synced: 1248})
	),
}));

describe('starred accounts config', () => {
	beforeEach(() => {
		(fetchStarredAccountsCounts as jest.Mock).mockClear();
	});

	it('builds the endpoint path with the data source ID and turns the three counts of one call into labelled values', async () => {
		const {endpointPath} = starredAccountsConfig;

		expect((endpointPath as (id: string) => string)('123')).toBe(
			'/api/starred_accounts/123'
		);

		const counts = await starredAccountsConfig.entities[0].fetchCounts!({
			groupId: '42',
			id: 'ds-9',
		});

		expect(fetchStarredAccountsCounts).toHaveBeenCalledTimes(1);
		expect(fetchStarredAccountsCounts).toHaveBeenCalledWith({
			groupId: '42',
			id: 'ds-9',
		});
		expect(counts).toEqual([
			{label: '1,248 Items Synced', value: 1248},
			{label: '1,102 Items Matched', value: 1102},
			{label: '964 Accounts Enriched', value: 964},
		]);
	});
});
