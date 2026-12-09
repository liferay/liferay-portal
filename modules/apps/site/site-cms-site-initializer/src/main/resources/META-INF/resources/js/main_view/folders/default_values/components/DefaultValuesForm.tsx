/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import {LanguagePicker, Provider} from '@clayui/core';
import ClayIcon from '@clayui/icon';
import ClayTable from '@clayui/table';
import {datetimeUtils} from '@liferay/object-js-components-web';
import {LiferayEditorConfig} from 'frontend-editor-ckeditor-web';
import {openToast} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import moment from 'moment';
import React, {useMemo, useRef, useState} from 'react';

import {
	AvailableField,
	DefaultValue,
	InheritedDefaultValue,
} from '../types/EditFolder';
import {
	getAvailableField,
	getDefaultValueFieldLabel,
} from '../utils/defaultValueFields';
import {Locale} from '../utils/getLocales';
import {getDefaultValueKey, normalizeValue} from '../utils/getUnsavedChanges';
import AddFieldsModal from './AddFieldsModal';
import DefaultValueInput, {getLocalizedValue} from './DefaultValueInput';
import RemoveFieldModal from './RemoveFieldModal';

interface DefaultValuesFormProps {
	availableFields: AvailableField[];
	defaultLanguageId: string;
	editorConfig?: LiferayEditorConfig;
	folderName: string;
	inheritedItems: InheritedDefaultValue[];
	items: DefaultValue[];
	languageId: string;
	locales: Locale[];
	onItemsChange: (items: DefaultValue[]) => void;
	onLanguageIdChange: (languageId: string) => void;
}

function getField(
	availableFields: AvailableField[],
	defaultValue: DefaultValue
): AvailableField {
	const availableField = getAvailableField(availableFields, defaultValue);

	if (!availableField) {
		return {
			label: defaultValue.name,
			listTypeDefinitionERC: defaultValue.listTypeDefinitionERC,
			localized:
				!!defaultValue.value &&
				typeof defaultValue.value === 'object' &&
				!Array.isArray(defaultValue.value),
			name: defaultValue.name,
			type: defaultValue.type,
			typeLabel: defaultValue.type,
		};
	}

	return {
		...availableField,
		label: getDefaultValueFieldLabel(availableFields, availableField),
	};
}

function copyValue(value: unknown) {
	return value === undefined ? undefined : JSON.parse(JSON.stringify(value));
}

function getText(html: string) {
	return new DOMParser().parseFromString(html, 'text/html').body.textContent;
}

function getDisplayValue({
	defaultLanguageId,
	field,
	languageId,
	value,
}: {
	defaultLanguageId: string;
	field: AvailableField;
	languageId: string;
	value: unknown;
}) {
	let displayValue = value;

	if (field.localized) {
		const localizedValue = getLocalizedValue(value);

		displayValue =
			languageId in localizedValue
				? localizedValue[languageId]
				: localizedValue[defaultLanguageId];
	}

	if (displayValue === undefined || displayValue === null) {
		return '';
	}

	if (field.type === 'Boolean') {
		return displayValue
			? Liferay.Language.get('true')
			: Liferay.Language.get('false');
	}

	if (field.type === 'Date' || field.type === 'DateTime') {
		const {momentFormat, serverFormat} =
			datetimeUtils.generateDateConfigurations({
				defaultLanguageId: Liferay.ThemeDisplay.getDefaultLanguageId(),
				type: field.type,
			});

		const date = moment(String(displayValue), serverFormat, true);

		if (date.isValid()) {
			return date.format(momentFormat);
		}
	}

	if (field.type === 'Picklist') {
		const option = field.options?.find(
			(option) => option.key === displayValue
		);

		return option?.label ?? String(displayValue);
	}

	if (field.type === 'RichText') {
		return getText(String(displayValue));
	}

	return String(displayValue);
}

function hasValue(value: unknown): boolean {
	return normalizeValue(value) !== undefined;
}

function toDefaultValue(field: AvailableField, value: unknown): DefaultValue {
	return {
		...(field.listTypeDefinitionERC && {
			listTypeDefinitionERC: field.listTypeDefinitionERC,
		}),
		name: field.name,
		type: field.type,
		value,
	};
}

export default function DefaultValuesForm({
	availableFields,
	defaultLanguageId,
	editorConfig,
	folderName,
	inheritedItems,
	items,
	languageId,
	locales,
	onItemsChange,
	onLanguageIdChange,
}: DefaultValuesFormProps) {
	const addFieldButtonRef = useRef<HTMLButtonElement>(null);
	const fieldRemovedRef = useRef<boolean>(false);
	const [removeItem, setRemoveItem] = useState<DefaultValue | null>(null);
	const [showAddFieldsModal, setShowAddFieldsModal] =
		useState<boolean>(false);

	const addedKeys = useMemo(
		() => new Set(items.map((item) => getDefaultValueKey(item))),
		[items]
	);

	const getInheritedItem = (defaultValue: DefaultValue | AvailableField) =>
		inheritedItems.find(
			(inheritedItem) =>
				getDefaultValueKey(inheritedItem) ===
					getDefaultValueKey(defaultValue) &&
				hasValue(inheritedItem.value)
		);

	const inheritedRows = inheritedItems.filter(
		(inheritedItem) =>
			hasValue(inheritedItem.value) &&
			!addedKeys.has(getDefaultValueKey(inheritedItem))
	);

	const allFieldsAdded = availableFields.every((availableField) =>
		addedKeys.has(getDefaultValueKey(availableField))
	);

	const translations = useMemo(() => {
		const ownItems = items.filter(
			(item) =>
				getField(availableFields, item).localized &&
				hasValue(item.value)
		);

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
	}, [availableFields, items, locales]);

	const addFields = (fields: AvailableField[]) => {
		onItemsChange([
			...items,
			...fields.map((field) => {
				const inheritedItem = getInheritedItem(field);

				return toDefaultValue(
					field,
					inheritedItem ? copyValue(inheritedItem.value) : undefined
				);
			}),
		]);

		openToast({
			message:
				fields.length === 1
					? sub(
							Liferay.Language.get('x-was-added-to-x'),
							getDefaultValueFieldLabel(
								availableFields,
								fields[0]
							),
							folderName
						)
					: sub(
							Liferay.Language.get('x-fields-were-added-to-x'),
							fields.length,
							folderName
						),
			type: 'success',
		});
	};

	const removeDefaultValue = (defaultValue: DefaultValue) =>
		onItemsChange(
			items.filter(
				(item) =>
					getDefaultValueKey(item) !==
					getDefaultValueKey(defaultValue)
			)
		);

	const setValue = (defaultValue: DefaultValue, value: unknown) =>
		onItemsChange(
			items.map((item) =>
				getDefaultValueKey(item) === getDefaultValueKey(defaultValue)
					? {...item, value}
					: item
			)
		);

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
							{inheritedRows.map((inheritedItem) => {
								const field = getField(
									availableFields,
									inheritedItem
								);

								return (
									<ClayTable.Row
										key={getDefaultValueKey(inheritedItem)}
									>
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
											{getDisplayValue({
												defaultLanguageId,
												field,
												languageId,
												value: inheritedItem.value,
											})}
										</ClayTable.Cell>

										<ClayTable.Cell noWrap>
											{inheritedItem.source
												.editFolderURL ? (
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
													onItemsChange([
														...items,
														toDefaultValue(
															field,
															copyValue(
																inheritedItem.value
															)
														),
													])
												}
												size="sm"
											>
												{Liferay.Language.get(
													'add-to-this-folder'
												)}
											</ClayButton>
										</ClayTable.Cell>
									</ClayTable.Row>
								);
							})}
						</ClayTable.Body>
					</ClayTable>
				</section>
			)}

			<section className="c-mt-5">
				{!!inheritedRows.length && !!items.length && (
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

				{items.map((item) => {
					const field = getField(availableFields, item);

					const key = getDefaultValueKey(item);
					const removeLabel = sub(
						Liferay.Language.get('remove-x'),
						field.label
					);

					return (
						<div
							className="align-items-start d-flex edit-folder-default-values-own-field"
							key={key}
						>
							<div className="flex-grow-1">
								<DefaultValueInput
									defaultLanguageId={defaultLanguageId}
									editorConfig={editorConfig}
									field={field}
									id={`defaultValue_${key}`}
									languageId={languageId}
									onChange={(value) => setValue(item, value)}
									value={item.value}
								/>
							</div>

							<ClayButtonWithIcon
								aria-label={removeLabel}
								borderless
								className="c-ml-2 c-mt-4"
								displayType="secondary"
								monospaced
								onClick={() => setRemoveItem(item)}
								size="sm"
								symbol="times"
								title={removeLabel}
							/>
						</div>
					);
				})}

				<ClayButton
					disabled={allFieldsAdded}
					displayType="secondary"
					onClick={() => setShowAddFieldsModal(true)}
					ref={addFieldButtonRef}
					title={
						allFieldsAdded
							? Liferay.Language.get(
									'all-fields-have-already-been-added'
								)
							: undefined
					}
				>
					<span className="inline-item inline-item-before">
						<ClayIcon symbol="plus-circle-full" />
					</span>

					{Liferay.Language.get('add-field')}
				</ClayButton>
			</section>

			{showAddFieldsModal && (
				<AddFieldsModal
					addedKeys={addedKeys}
					availableFields={availableFields}
					onAdd={addFields}
					onCloseModal={() => setShowAddFieldsModal(false)}
				/>
			)}

			{removeItem && (
				<RemoveFieldModal
					fieldLabel={getField(availableFields, removeItem).label}
					onCloseModal={() => {
						setRemoveItem(null);

						if (fieldRemovedRef.current) {
							fieldRemovedRef.current = false;

							addFieldButtonRef.current?.focus();
						}
					}}
					onRemove={() => {
						fieldRemovedRef.current = true;

						removeDefaultValue(removeItem);
					}}
					parentFolderName={getInheritedItem(removeItem)?.source.name}
				/>
			)}
		</>
	);
}
