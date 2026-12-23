import {buildLanguages} from '../buildLanguages';
import {ConnectorConfig, Entity} from '../types';
import {DataSourceTypes} from 'shared/util/constants';
import {fetchImportedAccountsCounts} from 'shared/api/connector';
import {IntegrationType} from 'settings/components/data-source/types';
import {sub} from 'shared/util/lang';
import {toLocale} from 'shared/util/numbers';

const SLUG = 'imported_accounts';

const displayName = Liferay.Language.get('imported-accounts');

const importedAccountsConfig: ConnectorConfig = {
	activeFromCreation: true,
	createWithProperties: true,
	displayName,
	endpointPath: (dataSourceId) => `/api/${SLUG}/${dataSourceId}`,
	entities: [
		{
			description: Liferay.Language.get(
				'imported-accounts-are-written-into-liferay-data-platform-through-the-headless-api'
			),
			entity: Entity.Accounts,
			fetchCounts: async (params) => {
				const {enriched, matched, synced} =
					await fetchImportedAccountsCounts(params);

				return [
					{
						label: sub(Liferay.Language.get('x-items-synced'), [
							toLocale(synced),
						]) as string,
						value: synced,
					},
					{
						label: sub(Liferay.Language.get('x-items-matched'), [
							toLocale(matched),
						]) as string,
						value: matched,
					},
					{
						label: sub(
							Liferay.Language.get('x-accounts-enriched'),
							[toLocale(enriched)]
						) as string,
						value: enriched,
					},
				];
			},
			label: displayName,
		},
	],
	integrationType: IntegrationType.Webhook,
	languages: buildLanguages(displayName),
	requiresFeature: true,
	requiresLDP: true,
	showActiveEntityStatus: true,
	showDataSourceDetails: true,
	singleton: false,
	slug: SLUG,
	syncingAlertMessage: Liferay.Language.get(
		'your-data-may-take-some-time-to-appear-as-items-are-ingested'
	),
	type: DataSourceTypes.ImportedAccounts,
};

export default importedAccountsConfig;
