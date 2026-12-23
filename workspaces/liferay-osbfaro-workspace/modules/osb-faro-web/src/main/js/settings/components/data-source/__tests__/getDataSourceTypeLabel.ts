import {DataSourceTypes} from 'shared/util/constants';
import {getDataSourceTypeLabel} from '../getDataSourceTypeLabel';

describe('getDataSourceTypeLabel', () => {
	it.each([
		[DataSourceTypes.Csv, 'CSV'],
		[DataSourceTypes.Demandbase, 'Webhook'],
		[DataSourceTypes.Hubspot, 'Webhook'],
		[DataSourceTypes.Liferay, 'Native'],
		[DataSourceTypes.MarketoCampaign, 'App Connector'],
		[DataSourceTypes.MarketoEventStream, 'Webhook'],
		[DataSourceTypes.Salesforce, 'App Connector'],
		[DataSourceTypes.ImportedAccounts, 'Webhook'],
	])('renders the label of %s', (providerType, label) => {
		expect(getDataSourceTypeLabel(providerType)).toBe(label);
	});

	it.each([[undefined], [''], ['NEW_TYPE']])(
		'renders an empty string for %p',
		(providerType) => {
			expect(getDataSourceTypeLabel(providerType)).toBe('');
		}
	);
});
