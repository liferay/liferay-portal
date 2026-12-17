import {DataSourceTypes} from 'shared/util/constants';

const TYPE_LABELS: Record<DataSourceTypes, string> = {
	[DataSourceTypes.Csv]: Liferay.Language.get('csv'),
	[DataSourceTypes.Demandbase]: Liferay.Language.get('webhook'),
	[DataSourceTypes.Hubspot]: Liferay.Language.get('webhook'),
	[DataSourceTypes.Liferay]: Liferay.Language.get('native'),
	[DataSourceTypes.MarketoCampaign]: Liferay.Language.get('app-connector'),
	[DataSourceTypes.MarketoEventStream]: Liferay.Language.get('webhook'),
	[DataSourceTypes.Salesforce]: Liferay.Language.get('app-connector'),
};

export function getDataSourceTypeLabel(providerType?: string): string {
	return TYPE_LABELS[providerType as DataSourceTypes] ?? '';
}
