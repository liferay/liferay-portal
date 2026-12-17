import {getFieldKey, getMissingEntities} from './syncedDataSelection';
import {sub} from 'shared/util/lang';
import {
	ITreeItem,
	SyncedDataEntity,
	SyncedDataField,
	SyncedDataSelection,
} from './types';

const makeFieldTreeItem = ({
	entityType,
	field,
	isBlocked,
}: {
	entityType: string;
	field: SyncedDataField;
	isBlocked: boolean;
}): ITreeItem => ({
	disabled: isBlocked || !field.selectable,
	hint: field.required ? Liferay.Language.get('required') : undefined,
	id: getFieldKey({entityType, fieldName: field.name}),
	label: field.name,
});

const hasUnselectedFields = ({
	entities,
	entityType,
	selection,
}: {
	entities: SyncedDataEntity[];
	entityType: string;
	selection: SyncedDataSelection;
}): boolean => {
	const entity = entities.find((entity) => entity.entityType === entityType);
	const selectedFieldNames = selection[entityType];

	if (!entity || !selectedFieldNames) {
		return false;
	}

	return entity.fields.some(
		({name, selectable}) => selectable && !selectedFieldNames.includes(name)
	);
};

const getRequiresHint = (missingEntities: SyncedDataEntity[]): string => {
	const labels = missingEntities.map(({label}) => label).join(', ');

	return sub(Liferay.Language.get('requires-x'), [labels]) as string;
};

export const makeEntityTreeItem = ({
	entities,
	entity,
	selection,
}: {
	entities: SyncedDataEntity[];
	entity: SyncedDataEntity;
	selection: SyncedDataSelection;
}): ITreeItem => {
	const {entityType, fields, label} = entity;

	const missingEntities = getMissingEntities({entities, entity, selection});

	const isBlocked = missingEntities.length > 0;

	return {
		children: fields.map((field) =>
			makeFieldTreeItem({entityType, field, isBlocked})
		),
		disabled: isBlocked,
		hint: isBlocked ? getRequiresHint(missingEntities) : undefined,
		id: entityType,
		isPartiallySelected: hasUnselectedFields({
			entities,
			entityType,
			selection,
		}),
		label,
	};
};
