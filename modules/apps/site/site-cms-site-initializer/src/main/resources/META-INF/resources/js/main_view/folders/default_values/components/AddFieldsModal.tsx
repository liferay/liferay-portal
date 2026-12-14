/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import {ClayCheckbox, ClayInput} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import ClayLabel from '@clayui/label';
import ClayModal, {useModal} from '@clayui/modal';
import ClayTable from '@clayui/table';
import {sub} from 'frontend-js-web';
import React, {useState} from 'react';

import {AvailableField} from '../types/EditFolder';
import {getDefaultValueKey} from '../utils/getUnsavedChanges';

export default function AddFieldsModal({
	addedKeys,
	availableFields,
	onAdd,
	onCloseModal,
}: {
	addedKeys: Set<string>;
	availableFields: AvailableField[];
	onAdd: (fields: AvailableField[]) => void;
	onCloseModal: () => void;
}) {
	const {observer, onClose} = useModal({onClose: onCloseModal});
	const [search, setSearch] = useState('');
	const [selectedKeys, setSelectedKeys] = useState<Set<string>>(new Set());

	const filteredAvailableFields = availableFields.filter((availableField) =>
		availableField.label.toLowerCase().includes(search.trim().toLowerCase())
	);

	const selectableKeys = filteredAvailableFields
		.map((availableField) => getDefaultValueKey(availableField))
		.filter((key) => !addedKeys.has(key));

	const allSelected =
		!!selectableKeys.length &&
		selectableKeys.every((key) => selectedKeys.has(key));

	const toggleAll = () => {
		const nextSelectedKeys = new Set(selectedKeys);

		for (const key of selectableKeys) {
			if (allSelected) {
				nextSelectedKeys.delete(key);
			}
			else {
				nextSelectedKeys.add(key);
			}
		}

		setSelectedKeys(nextSelectedKeys);
	};

	const toggleKey = (key: string) => {
		const nextSelectedKeys = new Set(selectedKeys);

		if (nextSelectedKeys.has(key)) {
			nextSelectedKeys.delete(key);
		}
		else {
			nextSelectedKeys.add(key);
		}

		setSelectedKeys(nextSelectedKeys);
	};

	return (
		<ClayModal observer={observer} size="lg">
			<ClayModal.Header>
				{Liferay.Language.get('add-fields')}
			</ClayModal.Header>

			<ClayModal.Body>
				<ClayInput.Group className="c-mb-3">
					<ClayInput.GroupItem>
						<ClayInput
							aria-label={Liferay.Language.get('search')}
							className="input-group-inset input-group-inset-after"
							onChange={(event) => setSearch(event.target.value)}
							placeholder={Liferay.Language.get('search')}
							type="search"
							value={search}
						/>

						<ClayInput.GroupInsetItem after tag="span">
							<ClayIcon symbol="search" />
						</ClayInput.GroupInsetItem>
					</ClayInput.GroupItem>
				</ClayInput.Group>

				<ClayTable className="edit-folder-default-values-add-fields">
					<ClayTable.Head>
						<ClayTable.Row>
							<ClayTable.Cell className="table-cell-minw-50">
								<ClayCheckbox
									aria-label={Liferay.Language.get(
										'select-all'
									)}
									checked={allSelected}
									disabled={!selectableKeys.length}
									indeterminate={
										!allSelected &&
										selectableKeys.some((key) =>
											selectedKeys.has(key)
										)
									}
									onChange={toggleAll}
									title={Liferay.Language.get('select-all')}
								/>
							</ClayTable.Cell>

							<ClayTable.Cell className="text-secondary" expanded>
								{Liferay.Language.get('fields')}
							</ClayTable.Cell>

							<ClayTable.Cell className="text-secondary">
								{Liferay.Language.get('type')}
							</ClayTable.Cell>
						</ClayTable.Row>
					</ClayTable.Head>

					<ClayTable.Body>
						{!filteredAvailableFields.length && (
							<ClayTable.Row>
								<ClayTable.Cell
									className="text-center text-secondary"
									colSpan={3}
								>
									{Liferay.Language.get('no-results-found')}
								</ClayTable.Cell>
							</ClayTable.Row>
						)}

						{filteredAvailableFields.map((availableField) => {
							const key = getDefaultValueKey(availableField);

							const added = addedKeys.has(key);

							return (
								<ClayTable.Row key={key}>
									<ClayTable.Cell>
										<ClayCheckbox
											aria-label={availableField.label}
											checked={
												added || selectedKeys.has(key)
											}
											disabled={added}
											onChange={() => toggleKey(key)}
											title={
												added
													? Liferay.Language.get(
															'already-added'
														)
													: Liferay.Language.get(
															'select-item'
														)
											}
										/>
									</ClayTable.Cell>

									<ClayTable.Cell expanded>
										<span className="c-mr-2">
											{availableField.label}
										</span>

										{added && (
											<ClayLabel displayType="secondary">
												{Liferay.Language.get(
													'already-added'
												)}
											</ClayLabel>
										)}
									</ClayTable.Cell>

									<ClayTable.Cell className="text-nowrap">
										{availableField.typeLabel}
									</ClayTable.Cell>
								</ClayTable.Row>
							);
						})}
					</ClayTable.Body>
				</ClayTable>
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton displayType="secondary" onClick={onClose}>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton
							disabled={!selectedKeys.size}
							onClick={() => {
								onAdd(
									availableFields.filter((availableField) =>
										selectedKeys.has(
											getDefaultValueKey(availableField)
										)
									)
								);

								onClose();
							}}
						>
							{selectedKeys.size > 1
								? sub(
										Liferay.Language.get('add-x-fields'),
										selectedKeys.size
									)
								: Liferay.Language.get('add-field')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
}
