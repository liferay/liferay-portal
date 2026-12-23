import importedAccountsConfig from '../../configs/importedAccounts';
import {fetchImportedAccountsCounts} from 'shared/api/connector';

jest.mock('shared/api/connector', () => ({
	fetchImportedAccountsCounts: jest.fn(() =>
		Promise.resolve({enriched: 964, matched: 1102, synced: 1248})
	),
}));

describe('imported accounts config', () => {
	beforeEach(() => {
		(fetchImportedAccountsCounts as jest.Mock).mockClear();
	});

	it('builds the endpoint path with the data source ID and turns the three counts of one call into labelled values', async () => {
		const {endpointPath} = importedAccountsConfig;

		expect((endpointPath as (id: string) => string)('123')).toBe(
			'/api/imported_accounts/123'
		);

		const counts = await importedAccountsConfig.entities[0].fetchCounts!({
			groupId: '42',
			id: 'ds-9',
		});

		expect(fetchImportedAccountsCounts).toHaveBeenCalledTimes(1);
		expect(fetchImportedAccountsCounts).toHaveBeenCalledWith({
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
