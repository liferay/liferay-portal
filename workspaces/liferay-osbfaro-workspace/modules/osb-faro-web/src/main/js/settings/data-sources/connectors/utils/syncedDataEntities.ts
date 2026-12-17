import {DataSourceEntity, SyncedDataEntity, SyncedDataField} from './types';

export const toSyncedDataEntities = ({
	dataSourceEntities,
	fieldCatalog,
}: {
	dataSourceEntities: DataSourceEntity[];
	fieldCatalog: Record<string, SyncedDataField[]>;
}): SyncedDataEntity[] =>
	dataSourceEntities
		.filter(({parentEntityType}) => !parentEntityType)
		.map(({entityType, label, requiredEntityTypes}) => ({
			entityType,
			fields: fieldCatalog[entityType] ?? [],
			label,
			requiredEntityTypes,
		}));
