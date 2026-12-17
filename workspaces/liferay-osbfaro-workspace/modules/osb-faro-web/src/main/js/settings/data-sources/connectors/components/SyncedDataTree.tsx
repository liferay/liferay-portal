import React, {useState} from 'react';
import SyncedDataTreeItem from './SyncedDataTreeItem';
import {getSelectedKeys, toggleSelectedKey} from '../utils/syncedDataSelection';
import {ITreeItem, SyncedDataEntity, SyncedDataSelection} from '../utils/types';
import {makeEntityTreeItem} from '../utils/syncedDataTreeItem';
import {TreeView} from '@clayui/core';

interface ISyncedDataTreeProps {
	entities: SyncedDataEntity[];
	isSearching: boolean;
	onSelectionChange: (selection: SyncedDataSelection) => void;
	selection: SyncedDataSelection;
	visibleEntities: SyncedDataEntity[];
}

export const SyncedDataTree: React.FC<ISyncedDataTreeProps> = ({
	entities,
	isSearching,
	onSelectionChange,
	selection,
	visibleEntities,
}) => {
	const [expandedKeys, setExpandedKeys] = useState<Set<React.Key>>(new Set());

	const selectedKeys = getSelectedKeys(selection);

	const visibleKeys = new Set<React.Key>(
		visibleEntities.map(({entityType}) => entityType)
	);

	const items = visibleEntities.map((entity) =>
		makeEntityTreeItem({entities, entity, selection})
	);

	const handleSelectionChange = (keys: Set<React.Key>) => {
		const toggledKey =
			Array.from(keys).find((key) => !selectedKeys.has(key)) ??
			Array.from(selectedKeys).find((key) => !keys.has(key));

		onSelectionChange(
			toggleSelectedKey({entities, key: String(toggledKey), selection})
		);
	};

	return (
		<TreeView<ITreeItem>
			aria-label={Liferay.Language.get('synced-data')}
			expandedKeys={isSearching ? visibleKeys : expandedKeys}
			items={items}
			nestedKey="children"
			onExpandedChange={setExpandedKeys}
			onItemsChange={() => {}}
			onSelectionChange={handleSelectionChange}
			selectedKeys={selectedKeys}
			selectionMode="multiple"
			showExpanderOnHover={false}
		>
			{(item: ITreeItem) => (
				<SyncedDataTreeItem item={item} selectedKeys={selectedKeys} />
			)}
		</TreeView>
	);
};

export default SyncedDataTree;
