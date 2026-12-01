/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import {LanguagePicker, Provider} from '@clayui/core';
import ClayIcon from '@clayui/icon';
import ClayTable from '@clayui/table';
import {sub} from 'frontend-js-web';
import React, {useMemo} from 'react';

import {FieldText} from '../../../../common/components/forms';
import {DefaultValue, InheritedDefaultValue} from '../types/EditFolder';
import {
	DefaultValueField,
	getDefaultValueFields,
} from '../utils/defaultValueFields';
import {Locale} from '../utils/getLocales';
import {getDefaultValueKey} from '../utils/getUnsavedChanges';

type LocalizedValue = Record<string, string>;

interface DefaultValuesFormProps {
	defaultLanguageId: string;
	folderName: string;
	inheritedItems: InheritedDefaultValue[];
	items: DefaultValue[];
	languageId: string;
	locales: Locale[];
	onItemsChange: (items: DefaultValue[]) => void;
	onLanguageIdChange: (languageId: string) => void;
}

function getLocalizedValue(value: unknown): LocalizedValue {
	if (value && typeof value === 'object' && !Array.isArray(value)) {
		return value as LocalizedValue;
	}

	return {};
}

function getValue({
	defaultLanguageId,
	languageId,
	value,
}: {
	defaultLanguageId: string;
	languageId: string;
	value: unknown;
}) {
	const localizedValue = getLocalizedValue(value);

	if (languageId in localizedValue) {
		return localizedValue[languageId];
	}

	return localizedValue[defaultLanguageId] ?? '';
}

function hasValue(value: unknown) {
	return Object.values(getLocalizedValue(value)).some(Boolean);
}

export default function DefaultValuesForm({
	defaultLanguageId,
	folderName,
	inheritedItems,
	items,
	languageId,
	locales,
	onItemsChange,
	onLanguageIdChange,
}: DefaultValuesFormProps) {
	const fields = useMemo(() => getDefaultValueFields(), []);

	const getItem = (field: DefaultValueField) =>
		items.find(
			(item) => getDefaultValueKey(item) === getDefaultValueKey(field)
		);

	const getInheritedItem = (field: DefaultValueField) =>
		inheritedItems.find(
			(inheritedItem) =>
				getDefaultValueKey(inheritedItem) ===
					getDefaultValueKey(field) && hasValue(inheritedItem.value)
		);

	const inheritedRows = fields.flatMap((field) => {
		const inheritedItem = getInheritedItem(field);

		if (!inheritedItem || getItem(field)) {
			return [];
		}

		return [{field, inheritedItem}];
	});

	const ownFields = fields.filter(
		(field) => getItem(field) || !getInheritedItem(field)
	);

	const translations = useMemo(() => {
		const ownItems = items.filter((item) => hasValue(item.value));

		return Object.fromEntries(
			locales.map((locale) => [
				locale.label,
				{
					total: ownItems.length,
					translated: ownItems.filter(
						(item) => getLocalizedValue(item.value)[locale.id]
					).length,
				},
			])
		);
	}, [items, locales]);

	const setValue = (
		field: DefaultValueField,
		value: LocalizedValue | null
	) => {
		const otherItems = items.filter(
			(item) => getDefaultValueKey(item) !== getDefaultValueKey(field)
		);

		if (!value) {
			onItemsChange(otherItems);

			return;
		}

		onItemsChange([
			...otherItems,
			{name: field.name, type: field.type, value},
		]);
	};

	return (
		<>
			<h2 className="font-weight-semi-bold mb-2 text-6">
				{Liferay.Language.get('default-values')}
			</h2>

			<p className="text-secondary">
				{Liferay.Language.get(
					'new-entries-created-inside,-at-any-depth,-start-with-these-values,-unless-a-folder-closer-to-them-sets-its-own'
				)}
			</p>

			<div className="mb-4">
				<Provider spritemap={Liferay.Icons.spritemap}>
					<LanguagePicker
						defaultLocaleId={defaultLanguageId}
						locales={locales}
						onSelectedLocaleChange={(localeId: React.Key) =>
							onLanguageIdChange(localeId as string)
						}
						selectedLocaleId={languageId}
						small
						translations={translations}
					/>
				</Provider>
			</div>

			{!!inheritedRows.length && (
				<section className="c-mt-5">
					<h3 className="font-weight-semi-bold mb-1 text-4 text-dark">
						{Liferay.Language.get('from-parent-folders')}
					</h3>

					<p className="c-mb-3 text-3 text-secondary">
						{Liferay.Language.get(
							'new-entries-created-here-also-get-these-values-from-the-folders-above'
						)}
					</p>

					<ClayTable
						borderless
						className="table-list text-3"
						hover={false}
						striped
					>
						<ClayTable.Head>
							<ClayTable.Row>
								<ClayTable.Cell
									className="font-weight-semi-bold text-secondary"
									headingCell
									noWrap
								>
									{Liferay.Language.get('field')}
								</ClayTable.Cell>

								<ClayTable.Cell
									className="font-weight-semi-bold text-secondary"
									headingCell
								>
									{Liferay.Language.get('value')}
								</ClayTable.Cell>

								<ClayTable.Cell
									className="font-weight-semi-bold text-secondary"
									headingCell
									noWrap
								>
									{Liferay.Language.get('set-in-folder')}
								</ClayTable.Cell>

								<ClayTable.Cell
									align="right"
									headingCell
									noWrap
								>
									<span className="sr-only">
										{Liferay.Language.get('actions')}
									</span>
								</ClayTable.Cell>
							</ClayTable.Row>
						</ClayTable.Head>

						<ClayTable.Body>
							{inheritedRows.map(({field, inheritedItem}) => (
								<ClayTable.Row key={field.name}>
									<ClayTable.Cell
										className="font-weight-semi-bold text-dark"
										noWrap
									>
										{field.label}
									</ClayTable.Cell>

									<ClayTable.Cell
										className="text-dark"
										expanded
										truncate
									>
										{getValue({
											defaultLanguageId,
											languageId,
											value: inheritedItem.value,
										})}
									</ClayTable.Cell>

									<ClayTable.Cell noWrap>
										{inheritedItem.source.editFolderURL ? (
											<a
												className="text-dark"
												href={
													inheritedItem.source
														.editFolderURL
												}
											>
												<span className="inline-item inline-item-before text-secondary">
													<ClayIcon symbol="folder" />
												</span>

												{inheritedItem.source.name}
											</a>
										) : (
											inheritedItem.source.name
										)}
									</ClayTable.Cell>

									<ClayTable.Cell align="right" noWrap>
										<ClayButton
											aria-label={sub(
												Liferay.Language.get(
													'add-to-this-folder-x'
												),
												field.label
											)}
											displayType="secondary"
											onClick={() =>
												setValue(field, {
													...getLocalizedValue(
														inheritedItem.value
													),
												})
											}
											size="sm"
										>
											{Liferay.Language.get(
												'add-to-this-folder'
											)}
										</ClayButton>
									</ClayTable.Cell>
								</ClayTable.Row>
							))}
						</ClayTable.Body>
					</ClayTable>
				</section>
			)}

			<section className="c-mt-5">
				{!!inheritedRows.length && !!ownFields.length && (
					<>
						<h3 className="font-weight-semi-bold mb-1 text-4 text-dark">
							{Liferay.Language.get('set-in-this-folder')}
						</h3>

						<p className="text-secondary">
							{sub(
								Liferay.Language.get(
									'values-x-sets-for-the-entries-inside-and-for-its-subfolders'
								),
								folderName
							)}
						</p>
					</>
				)}

				{ownFields.map((field) => {
					const localizedValue = getLocalizedValue(
						getItem(field)?.value
					);
					const removeLabel = sub(
						Liferay.Language.get('remove-x'),
						field.label
					);

					return (
						<div
							className="align-items-start d-flex edit-folder-default-values-own-field"
							key={field.name}
						>
							<div className="flex-grow-1">
								<FieldText
									component={field.component}
									label={field.label}
									name={`defaultValue_${field.name}`}
									onChange={(event) =>
										setValue(field, {
											...localizedValue,
											[languageId]: event.target.value,
										})
									}
									placeholder={
										languageId === defaultLanguageId
											? undefined
											: localizedValue[defaultLanguageId]
									}
									value={localizedValue[languageId] ?? ''}
								/>
							</div>

							<ClayButtonWithIcon
								aria-label={removeLabel}
								borderless
								className="c-ml-2 c-mt-4"
								disabled={!getItem(field)}
								displayType="secondary"
								monospaced
								onClick={() => setValue(field, null)}
								size="sm"
								symbol="times"
								title={removeLabel}
							/>
						</div>
					);
				})}
			</section>
		</>
	);
}
