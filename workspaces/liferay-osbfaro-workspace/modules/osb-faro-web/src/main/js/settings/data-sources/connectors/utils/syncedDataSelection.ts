import {Key} from 'react';
import {omit} from 'lodash';
import {
	DataSourceEntity,
	SyncedDataEntity,
	SyncedDataField,
	SyncedDataFilterValues,
	SyncedDataSelection,
} from './types';

export const getFieldKey = ({
	entityType,
	fieldName,
}: {
	entityType: string;
	fieldName: string;
}): string => `${entityType}.${fieldName}`;

export const getSelectedKeys = (selection: SyncedDataSelection): Set<Key> => {
	const selectedKeys = new Set<Key>();

	Object.entries(selection).forEach(([entityType, fieldNames]) => {
		selectedKeys.add(entityType);

		fieldNames.forEach((fieldName) =>
			selectedKeys.add(getFieldKey({entityType, fieldName}))
		);
	});

	return selectedKeys;
};

export const countSelectedItems = (selection: SyncedDataSelection): number =>
	Object.values(selection).flat().length;

export const getMissingEntities = ({
	entities,
	entity,
	selection,
}: {
	entities: SyncedDataEntity[];
	entity: SyncedDataEntity;
	selection: SyncedDataSelection;
}): SyncedDataEntity[] =>
	entities.filter(
		({entityType}) =>
			entity.requiredEntityTypes.includes(entityType) &&
			!selection[entityType]
	);

const getFieldNames = (fields: SyncedDataField[]): string[] =>
	fields.map(({name}) => name);

const selectEntity = ({
	entity,
	selection,
}: {
	entity: SyncedDataEntity;
	selection: SyncedDataSelection;
}): SyncedDataSelection => {
	const defaultFields = entity.fields.filter(
		({required, selected}) => required || selected
	);

	return {...selection, [entity.entityType]: getFieldNames(defaultFields)};
};

const deselectEntity = ({
	entities,
	entity,
	selection,
}: {
	entities: SyncedDataEntity[];
	entity: SyncedDataEntity;
	selection: SyncedDataSelection;
}): SyncedDataSelection => {
	const remainingSelection: SyncedDataSelection = omit(
		selection,
		entity.entityType
	);

	const dependentEntities = entities.filter(
		({entityType, requiredEntityTypes}) =>
			requiredEntityTypes.includes(entity.entityType) &&
			remainingSelection[entityType]
	);

	return dependentEntities.reduce<SyncedDataSelection>(
		(currentSelection, dependentEntity) =>
			deselectEntity({
				entities,
				entity: dependentEntity,
				selection: currentSelection,
			}),
		remainingSelection
	);
};

const toggleField = ({
	entity,
	field,
	selection,
}: {
	entity: SyncedDataEntity;
	field: SyncedDataField;
	selection: SyncedDataSelection;
}): SyncedDataSelection => {
	const requiredFields = entity.fields.filter(({required}) => required);

	const fieldNames =
		selection[entity.entityType] ?? getFieldNames(requiredFields);

	if (fieldNames.includes(field.name)) {
		return {
			...selection,
			[entity.entityType]: fieldNames.filter(
				(fieldName) => fieldName !== field.name
			),
		};
	}

	return {...selection, [entity.entityType]: [...fieldNames, field.name]};
};

export const toggleSelectedKey = ({
	entities,
	key,
	selection,
}: {
	entities: SyncedDataEntity[];
	key: string;
	selection: SyncedDataSelection;
}): SyncedDataSelection => {
	const entity = entities.find(({entityType}) => entityType === key);

	if (entity) {
		return selection[entity.entityType]
			? deselectEntity({entities, entity, selection})
			: selectEntity({entity, selection});
	}

	const fieldEntity = entities.find(({entityType, fields}) =>
		fields.some(
			({name}) => getFieldKey({entityType, fieldName: name}) === key
		)
	);

	const field = fieldEntity?.fields.find(
		({name}) =>
			getFieldKey({
				entityType: fieldEntity.entityType,
				fieldName: name,
			}) === key
	);

	if (fieldEntity && field) {
		return toggleField({entity: fieldEntity, field, selection});
	}

	return selection;
};

export const filterEntities = ({
	entities,
	searchTerm,
}: {
	entities: SyncedDataEntity[];
	searchTerm: string;
}): SyncedDataEntity[] => {
	const normalizedSearchTerm = searchTerm.trim().toLowerCase();

	const isMatch = (name: string) =>
		name.toLowerCase().includes(normalizedSearchTerm);

	return entities
		.map((entity) => {
			if (isMatch(entity.label)) {
				return entity;
			}

			return {
				...entity,
				fields: entity.fields.filter(({name}) => isMatch(name)),
			};
		})
		.filter(({fields, label}) => isMatch(label) || fields.length > 0);
};

const getSavedEntities = (dataSourceEntities: DataSourceEntity[]) =>
	dataSourceEntities.filter(
		({enabled, parentEntityType}) => enabled && !parentEntityType
	);

export const getSavedSelection = ({
	dataSourceEntities,
	fieldCatalog,
}: {
	dataSourceEntities: DataSourceEntity[];
	fieldCatalog: Record<string, SyncedDataField[]>;
}): SyncedDataSelection =>
	Object.fromEntries(
		getSavedEntities(dataSourceEntities).map(({entityType}) => [
			entityType,
			getFieldNames(
				(fieldCatalog[entityType] ?? []).filter(
					({required, selected}) => required || selected
				)
			),
		])
	);

export const getSavedFilterValues = (
	dataSourceEntities: DataSourceEntity[]
): SyncedDataFilterValues =>
	Object.fromEntries(
		getSavedEntities(dataSourceEntities)
			.filter(({filterValues}) => Array.isArray(filterValues))
			.map(({entityType, filterValues}) => [
				entityType,
				filterValues as string[],
			])
	);
