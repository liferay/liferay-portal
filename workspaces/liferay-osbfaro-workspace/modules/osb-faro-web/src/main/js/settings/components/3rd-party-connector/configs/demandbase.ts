import {buildLanguages} from '../buildLanguages';
import {ConnectorConfig, Entity} from '../types';
import {DataSourceTypes} from 'shared/util/constants';
import {IntegrationType} from 'settings/components/data-source/types';
import {fetchConnectorEntityCount} from 'shared/api/connector';

const SLUG = 'demandbase';

const displayName = Liferay.Language.get('demandbase');

const demandbaseConfig: ConnectorConfig = {
	displayName,
	endpointPath: '/api/demandbase_accounts',
	entities: [
		{
			entity: Entity.Accounts,
			fetchCount: (params) =>
				fetchConnectorEntityCount(Entity.Accounts, params),
		},
	],
	integrationType: IntegrationType.Webhook,
	languages: buildLanguages(displayName),
	requiresLDP: true,
	singleton: true,
	slug: SLUG,
	type: DataSourceTypes.Demandbase,
};

export default demandbaseConfig;
