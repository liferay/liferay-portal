/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayCheckbox} from '@clayui/form';
import {sub} from 'frontend-js-web';
import React, {useContext} from 'react';

import FrontendDataSetContext from '../../FrontendDataSetContext';

interface SelectionCheckboxProps {
	handleCheckboxClick: () => void;
	items: Array<any>;
	selectAllInOneStep?: boolean;
	selectedItemsCount: number;
	selectedItemsValue: any;
	total?: number;
}

const SelectionCheckbox = ({
	handleCheckboxClick,
	items,
	selectAllInOneStep,
	selectedItemsCount,
	selectedItemsValue,
	total,
}: SelectionCheckboxProps) => {
	const {allItemsSelectedActive} = useContext(FrontendDataSetContext);

	const allPages = allItemsSelectedActive || selectAllInOneStep;

	const selectableCount = allPages ? total : items.length;
	const selectedCount = allPages
		? selectedItemsCount
		: selectedItemsValue.length;

	let label = sub(
		Liferay.Language.get('select-all-x-on-the-page'),
		Liferay.Language.get('items')
	);
	let title = label;

	if (selectedCount) {
		label = sub(
			Liferay.Language.get(
				'clear-selection.-there-are-currently-x-of-x-x-selected'
			),
			String(selectedCount),
			String(selectableCount),
			Liferay.Language.get('items')
		);
		title = Liferay.Language.get('clear-selection');
	}
	else if (selectAllInOneStep) {
		label = Liferay.Language.get('select-all');
		title = label;
	}

	return (
		<>
			<ClayCheckbox
				aria-labelledby="itemsSelectorLabel"
				checked={allItemsSelectedActive || !!selectedCount}
				indeterminate={
					!!selectedCount && selectedCount !== selectableCount
				}
				name="items-selector"
				onChange={handleCheckboxClick}
				title={title}
			>
				<span className="sr-only" id="itemsSelectorLabel">
					{label}
				</span>
			</ClayCheckbox>
		</>
	);
};

export default SelectionCheckbox;
