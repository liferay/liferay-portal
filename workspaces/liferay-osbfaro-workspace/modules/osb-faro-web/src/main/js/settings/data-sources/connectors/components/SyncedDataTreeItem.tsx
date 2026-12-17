import React, {useEffect, useRef} from 'react';
import {ClayCheckbox} from '@clayui/form';
import {ITreeItem} from '../utils/types';
import {TreeView} from '@clayui/core';

interface ISyncedDataTreeItemProps {
	item: ITreeItem;
	selectedKeys: Set<React.Key>;
}

// Clay passes a ref and drag props to each tree item

export const SyncedDataTreeItem = React.forwardRef<
	HTMLDivElement,
	ISyncedDataTreeItemProps
>(({item, selectedKeys, ...otherProps}, ref) => {
	const checkboxRef = useRef<HTMLInputElement | null>(null);

	// Clay overrides the indeterminate prop and clicking clears it

	useEffect(() => {
		if (checkboxRef.current) {
			checkboxRef.current.indeterminate = !!item.isPartiallySelected;
		}
	});

	return (
		<TreeView.Item {...otherProps} ref={ref}>
			<TreeView.ItemStack disabled={item.disabled}>
				<ClayCheckbox
					checked={selectedKeys.has(item.id)}
					ref={(checkbox) => {
						checkboxRef.current = checkbox;
					}}
				/>

				<span className="component-text">
					{item.label}

					{item.hint && (
						<span className="ml-2 text-secondary">{item.hint}</span>
					)}
				</span>
			</TreeView.ItemStack>

			<TreeView.Group items={item.children}>
				{(child: ITreeItem) => (
					<TreeView.Item disabled={child.disabled}>
						<ClayCheckbox checked={selectedKeys.has(child.id)} />

						<span className="component-text">
							{child.label}

							{child.hint && (
								<span className="ml-2 text-secondary">
									{child.hint}
								</span>
							)}
						</span>
					</TreeView.Item>
				)}
			</TreeView.Group>
		</TreeView.Item>
	);
});

SyncedDataTreeItem.displayName = 'SyncedDataTreeItem';

export default SyncedDataTreeItem;
