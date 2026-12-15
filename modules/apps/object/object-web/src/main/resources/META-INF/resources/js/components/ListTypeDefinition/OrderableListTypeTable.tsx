/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	Highlight,
	IOrderableTableAction,
	IOrderableTableField,
	OrderableTable,
} from 'frontend-js-components-web';
import React, {createContext, useContext} from 'react';

import {IModalState} from './ListTypeEntriesModal';

interface IProps {
	listTypeDefinitionId: number;
	listTypeEntries: ListTypeEntry[];
	onOrderChange: (listTypeEntries: ListTypeEntry[]) => void;
	readOnly: boolean;
}

const OpenListTypeEntryContext = createContext<
	(listTypeEntry: ListTypeEntry) => void
>(() => {});

const reloadIframeWindow = () => window.location.reload();

function NameCell({item, query}: {item: ListTypeEntry; query: string}) {
	const openListTypeEntry = useContext(OpenListTypeEntryContext);

	return (
		<div className="table-list-title">
			<a
				href="#"
				onClick={(event) => {
					event.preventDefault();

					openListTypeEntry(item);
				}}
			>
				<Highlight query={query} text={item.name} />
			</a>
		</div>
	);
}

export default function OrderableListTypeTable({
	listTypeDefinitionId,
	listTypeEntries,
	onOrderChange,
	readOnly,
}: IProps) {
	const openListTypeEntriesModal = (modalState: IModalState) =>
		Liferay.Util.getOpener().Liferay.fire('openListTypeEntriesModal', {
			...modalState,
			pickListId: listTypeDefinitionId,
			reloadIframeWindow,
		});

	const openEditModal = (listTypeEntry: ListTypeEntry) =>
		openListTypeEntriesModal({
			header: Liferay.Language.get('edit-item'),
			itemExternalReferenceCode: listTypeEntry.externalReferenceCode,
			itemId: listTypeEntry.id,
			itemKey: listTypeEntry.key,
			modalType: 'edit',
			name_i18n: listTypeEntry.name_i18n,
			readOnly,
			system: listTypeEntry.system,
		});

	const actions: Array<IOrderableTableAction<ListTypeEntry>> = [
		{
			icon: 'view',
			label: Liferay.Language.get('view'),
			onClick: ({item}) => openEditModal(item),
		},
	];

	if (!readOnly) {
		actions.push({
			icon: 'trash',
			label: Liferay.Language.get('delete'),
			onClick: ({item}) =>
				Liferay.Util.getOpener().Liferay.fire(
					'openModalDeleteListType',
					{
						header: Liferay.Language.get('delete-item'),
						itemKey: item.key,
						listTypeEntryId: item.id,
						reloadIframeWindow,
					}
				),
		});
	}

	const fields: Array<IOrderableTableField<ListTypeEntry>> = [
		{
			contentRenderer: {
				component: NameCell,
				textMatch: ({name}) => name,
			},
			label: Liferay.Language.get('name'),
			name: 'name',
		},
		{
			label: Liferay.Language.get('key'),
			name: 'key',
		},
		{
			label: Liferay.Language.get('external-reference-code'),
			name: 'externalReferenceCode',
		},
	];

	return (
		<OpenListTypeEntryContext.Provider value={openEditModal}>
			{!readOnly && (
				<div className="container-fluid container-fluid-max-xl">
					<p className="mb-0 text-secondary">
						{Liferay.Language.get(
							'arrange-the-items-in-the-order-you-want-the-new-order-is-saved-when-you-save-the-picklist'
						)}
					</p>
				</div>
			)}

			<OrderableTable<ListTypeEntry>
				actions={actions}
				creationMenuItems={
					readOnly
						? undefined
						: [
								{
									label: Liferay.Language.get('add-item'),
									onClick: () =>
										openListTypeEntriesModal({
											header: Liferay.Language.get(
												'new-item'
											),
											modalType: 'add',
										}),
								},
							]
				}
				fields={fields}
				getItemId={({id}) => String(id)}
				getItemLabel={({name}) => name}
				isItemMovable={() => !readOnly}
				items={listTypeEntries}
				noItemsButtonLabel={Liferay.Language.get('add-item')}
				noItemsDescription={Liferay.Language.get('no-items-were-found')}
				noItemsTitle={Liferay.Language.get('no-items')}
				onOrderChange={({items}) => onOrderChange(items)}
			/>
		</OpenListTypeEntryContext.Provider>
	);
}
