import {
	DataSourceEntity,
	SyncedDataEntity,
	SyncedDataField,
} from '../utils/types';

export const makeSyncedDataField = (
	field: Pick<SyncedDataField, 'name'> & Partial<SyncedDataField>
): SyncedDataField => ({
	required: false,
	selectable: !field.required,
	selected: false,
	type: 'String',
	...field,
});

export const SYNCED_DATA_ENTITIES: SyncedDataEntity[] = [
	{
		entityType: 'ACCOUNT',
		fields: [
			makeSyncedDataField({name: 'Id', required: true}),
			makeSyncedDataField({name: 'Name', required: true}),
			makeSyncedDataField({name: 'Website'}),
			makeSyncedDataField({name: 'Industry', selected: true}),
		],
		label: 'Accounts',
		requiredEntityTypes: [],
	},
	{
		entityType: 'CAMPAIGN',
		fields: [
			makeSyncedDataField({name: 'Id', required: true}),
			makeSyncedDataField({name: 'Status', required: true}),
			makeSyncedDataField({name: 'Description'}),
			makeSyncedDataField({name: 'BudgetedCost', selected: true}),
		],
		label: 'Campaigns',
		requiredEntityTypes: [],
	},
	{
		entityType: 'CAMPAIGNMEMBER',
		fields: [
			makeSyncedDataField({name: 'CampaignId', required: true}),
			makeSyncedDataField({name: 'FirstRespondedDate', type: 'Date'}),
			makeSyncedDataField({name: 'HasResponded', selected: true}),
		],
		label: 'Campaign Members',
		requiredEntityTypes: ['CAMPAIGN'],
	},
	{
		entityType: 'CONTACT',
		fields: [
			makeSyncedDataField({name: 'Email', required: true}),
			makeSyncedDataField({name: 'FirstName', selected: true}),
			makeSyncedDataField({name: 'Phone'}),
			makeSyncedDataField({name: 'LastName', selected: true}),
		],
		label: 'Contacts',
		requiredEntityTypes: [],
	},
];

export const DATA_SOURCE_ENTITIES: DataSourceEntity[] =
	SYNCED_DATA_ENTITIES.map(({entityType, label, requiredEntityTypes}) => ({
		enabled: false,
		entityType,
		label,
		requiredEntityTypes,
	}));

export const FIELD_CATALOG: Record<string, SyncedDataField[]> =
	Object.fromEntries(
		SYNCED_DATA_ENTITIES.map(({entityType, fields}) => [entityType, fields])
	);
