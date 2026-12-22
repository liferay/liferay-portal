jest.mock('shared/util/request');

import sendRequest from 'shared/util/request';
import {
	createConnector,
	fetchConnectorEntityCount,
	fetchDataSourceTokens,
	fetchEnabledProviderTypes,
	fetchStarredAccountsCounts,
	generateConnectorToken,
	generateDataSourceToken,
	updateConnector,
} from '../connector';

describe('Connector API', () => {
	beforeEach(() => {
		(sendRequest as jest.Mock).mockClear();
	});

	describe('createConnector', () => {
		it('builds the create path from the slug', () => {
			createConnector('demandbase', {
				credentials: {
					privateKey: 'token',
					publicKey: '',
					type: 'Token',
				},
				groupId: '23',
				name: 'Demandbase',
			});

			expect(sendRequest).toHaveBeenCalledWith({
				data: {
					credentials: {
						privateKey: 'token',
						publicKey: '',
						type: 'Token',
					},
					name: 'Demandbase',
				},
				method: 'POST',
				path: 'contacts/23/data_source/demandbase',
			});
		});

		it('substitutes a different slug for hubspot', () => {
			createConnector('hubspot', {
				credentials: {
					privateKey: 'token',
					publicKey: '',
					type: 'Token',
				},
				groupId: '99',
				name: 'HubSpot',
			});

			expect(sendRequest).toHaveBeenCalledWith(
				expect.objectContaining({
					path: 'contacts/99/data_source/hubspot',
				})
			);
		});
	});

	describe('updateConnector', () => {
		it('builds the patch path from id and slug', () => {
			updateConnector('demandbase', {
				credentials: {privateKey: 'tok'},
				groupId: '23',
				id: '5',
				name: 'Demandbase',
			});

			expect(sendRequest).toHaveBeenCalledWith({
				data: {
					credentials: {privateKey: 'tok'},
					name: 'Demandbase',
				},
				method: 'PATCH',
				path: 'contacts/23/data_source/5/demandbase',
			});
		});
	});

	describe('fetchConnectorEntityCount', () => {
		it('builds the count path from the data source id and entity name', () => {
			fetchConnectorEntityCount('accounts', {
				groupId: '23',
				id: '7',
			});

			expect(sendRequest).toHaveBeenCalledWith({
				method: 'GET',
				path: 'contacts/23/data-source-metrics/7/accounts_count',
			});
		});

		it('works for arbitrary entity names', () => {
			fetchConnectorEntityCount('events', {
				groupId: '23',
				id: '7',
			});

			expect(sendRequest).toHaveBeenCalledWith(
				expect.objectContaining({
					path: 'contacts/23/data-source-metrics/7/events_count',
				})
			);
		});
	});

	describe('fetchEnabledProviderTypes', () => {
		it('builds the provider types path from the group id', () => {
			fetchEnabledProviderTypes({groupId: '23'});

			expect(sendRequest).toHaveBeenCalledWith({
				method: 'GET',
				path: 'contacts/23/data_source/provider_types',
			});
		});
	});

	describe('generateConnectorToken', () => {
		it('encodes the slug as the token type', () => {
			generateConnectorToken({groupId: '23', type: 'demandbase'});

			expect(sendRequest).toHaveBeenCalledWith({
				method: 'POST',
				path: 'main/23/oauth2/tokens/new?type=demandbase',
			});
		});

		it('omits the expiresIn query param so the backend default applies', () => {
			generateConnectorToken({groupId: '23', type: 'webhook'});

			expect(sendRequest).toHaveBeenCalledWith(
				expect.objectContaining({
					path: expect.not.stringContaining('expiresIn'),
				})
			);
		});
	});

	describe('Starred Accounts', () => {
		it('creates without credentials and requests the three counts with one call', () => {
			const channelsConfiguration = {
				channels: [{channelId: '1', enabled: true}],
				enableAllChannels: false,
			};

			createConnector('starred_accounts', {
				channelsConfiguration,
				groupId: '23',
				name: 'Starred Accounts',
			});

			expect(sendRequest).toHaveBeenCalledWith({
				data: {channelsConfiguration, name: 'Starred Accounts'},
				method: 'POST',
				path: 'contacts/23/data_source/starred_accounts',
			});

			fetchStarredAccountsCounts({groupId: '23', id: '99'});

			expect(sendRequest).toHaveBeenCalledWith({
				method: 'GET',
				path: 'contacts/23/data-source-metrics/99/starred_accounts_counts',
			});
		});

		it('lists and generates the tokens of one data source', () => {
			fetchDataSourceTokens({
				dataSourceId: '99',
				groupId: '23',
				type: 'starred_accounts',
			});

			expect(sendRequest).toHaveBeenCalledWith({
				method: 'GET',
				path: 'main/23/oauth2/tokens?type=starred_accounts&dataSourceId=99',
			});

			generateDataSourceToken({
				dataSourceId: '99',
				expiresIn: '31557600',
				groupId: '23',
				type: 'starred_accounts',
			});

			expect(sendRequest).toHaveBeenCalledWith({
				method: 'POST',
				path: 'main/23/oauth2/tokens/new?type=starred_accounts&dataSourceId=99&expiresIn=31557600',
			});
		});
	});
});
