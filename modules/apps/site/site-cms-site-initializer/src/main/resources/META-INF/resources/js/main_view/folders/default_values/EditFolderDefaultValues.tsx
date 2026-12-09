/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import {ClayDropDownWithItems} from '@clayui/drop-down';
import ClayForm from '@clayui/form';
import ClayToolbar from '@clayui/toolbar';
import {openToast} from 'frontend-js-components-web';
import {escapeHTML, navigate, sub} from 'frontend-js-web';
import React, {useEffect, useMemo, useState} from 'react';

import '../../../../css/folders/default_values/EditFolderDefaultValues.scss';
import VerticalNavLayout from '../../../common/components/VerticalNavLayout';
import {Errors} from '../../../common/components/forms/validations';
import AssetBulkActionTaskService from '../../../common/services/AssetBulkActionTaskService';
import CMSDefaultValueService from '../../../common/services/CMSDefaultValueService';
import FolderService from '../../../common/services/FolderService';
import {OBJECT_ENTRY_FOLDER_CLASS_NAME} from '../../../common/utils/constants';
import {getFormattedLabel} from '../../../common/utils/getFormattedText';
import {
	BULK_ACTION_APPLY_DEFAULT_VALUES,
	URL_BULK_ACTION_TASK,
} from '../../bulk_actions_monitor/util/constants';
import {
	EditFolderGeneralForm,
	getFolderName,
	getFolderNameValues,
	getFolderTitle,
	useFolderData,
	validateFolderName,
} from '../EditFolder';
import ApplyDefaultValuesModal from './components/ApplyDefaultValuesModal';
import DefaultValuesForm from './components/DefaultValuesForm';
import FolderSummary from './components/FolderSummary';
import UnsavedChanges from './components/UnsavedChanges';
import {
	DefaultValue,
	DefaultValuesProps,
	EditFolderNavigation,
	EditFolderValues,
} from './types/EditFolder';
import {
	getDefaultValueFieldLabel,
	getStoredValue,
} from './utils/defaultValueFields';
import getLocales from './utils/getLocales';
import getUnsavedChanges, {
	getDefaultValueKey,
	normalizeValue,
} from './utils/getUnsavedChanges';

function getDefaultValues(defaultValues: DefaultValue[]) {
	return defaultValues.flatMap((defaultValue) => {
		const value = normalizeValue(
			getStoredValue(defaultValue.type, defaultValue.value)
		);

		return value === undefined ? [] : [{...defaultValue, value}];
	});
}

interface EditFolderDefaultValuesProps {
	backURL: string;
	defaultValues: DefaultValuesProps | null;
	folderId: string;
	navigation: string;
}

const EditFolderDefaultValues: React.FC<EditFolderDefaultValuesProps> = ({
	backURL,
	defaultValues,
	folderId,
	navigation,
}) => {
	const [activeNavigation, setActiveNavigation] =
		useState<EditFolderNavigation>(
			navigation === 'default-values' && defaultValues
				? 'default-values'
				: 'general'
		);
	const [errors, setErrors] = useState<Errors>({});
	const [isSubmitting, setIsSubmitting] = useState<boolean>(false);
	const [showApplyModal, setShowApplyModal] = useState<boolean>(false);

	const {folderData, isLoading} = useFolderData(folderId);

	const initialValues = useMemo<EditFolderValues>(
		() => ({
			defaultValues: defaultValues?.items ?? [],
			description: folderData.description ?? '',
			name: getFolderName(folderData),
		}),
		[defaultValues, folderData]
	);

	const [values, setValues] = useState<EditFolderValues>(initialValues);

	const {defaultLanguageId, locales} = useMemo(
		() => getLocales(folderData.space.settings),
		[folderData.space.settings]
	);

	const [languageId, setLanguageId] = useState<string>();

	const currentDefaultValues = useMemo(
		() => getDefaultValues(values.defaultValues),
		[values.defaultValues]
	);

	const availableFields = useMemo(
		() => defaultValues?.availableFields ?? [],
		[defaultValues]
	);

	const unsavedChanges = useMemo(
		() =>
			getUnsavedChanges(initialValues, values).map((unsavedChange) => {
				if (unsavedChange.navigation !== 'default-values') {
					return unsavedChange;
				}

				const availableField = availableFields.find(
					(availableField) =>
						getDefaultValueKey(availableField) === unsavedChange.key
				);

				return {
					...unsavedChange,
					label: availableField
						? getDefaultValueFieldLabel(
								availableFields,
								availableField
							)
						: unsavedChange.field,
				};
			}),
		[availableFields, initialValues, values]
	);

	useEffect(() => {
		setValues(initialValues);
	}, [initialValues]);

	const handleSubmit = async (overrideAll?: boolean) => {
		const folderNameError = validateFolderName(values.name);

		const validationErrors: Errors = folderNameError
			? {name: folderNameError}
			: {};

		setErrors(validationErrors);

		if (Object.keys(validationErrors).length) {
			setActiveNavigation('general');

			return;
		}

		setIsSubmitting(true);

		const folderNameValues = getFolderNameValues(
			values.name,
			folderData.space
		);

		let {error} = await FolderService.updateFolder({
			description: values.description,
			id: parseInt(folderId, 10),
			...folderNameValues,
		});

		if (
			!error &&
			defaultValues &&
			unsavedChanges.some(
				(unsavedChange) => unsavedChange.navigation === 'default-values'
			)
		) {
			({error} = await CMSDefaultValueService.addOrUpdateObjectEntry({
				classExternalReferenceCode:
					defaultValues.folderExternalReferenceCode,
				className: OBJECT_ENTRY_FOLDER_CLASS_NAME,
				defaultValues: currentDefaultValues,
				externalReferenceCode: defaultValues.externalReferenceCode,
				groupId: defaultValues.groupId,
			}));
		}

		const applyToItems = overrideAll !== undefined;

		if (!error && defaultValues && applyToItems) {
			({error} = await AssetBulkActionTaskService.createTask(
				{
					bulkActionItems: [
						{
							classExternalReferenceCode:
								defaultValues.folderExternalReferenceCode,
							className: OBJECT_ENTRY_FOLDER_CLASS_NAME,
							classPK: parseInt(folderId, 10),
							name: folderNameValues.title,
						},
					],
					overrideAll,
					previousDefaultValues: JSON.stringify(
						getDefaultValues(initialValues.defaultValues)
					),
					type: BULK_ACTION_APPLY_DEFAULT_VALUES,
				},
				URL_BULK_ACTION_TASK
			));
		}

		setIsSubmitting(false);

		if (!error) {
			navigate(backURL);

			openToast({
				message: sub(
					Liferay.Language.get('x-was-updated-successfully'),
					getFormattedLabel(folderNameValues.title)
				),
				type: 'success',
			});

			if (applyToItems) {
				openToast({
					message: sub(
						Liferay.Language.get(
							'the-default-values-are-being-applied-to-the-items-inside-x'
						),
						getFormattedLabel(folderNameValues.title)
					),
					type: 'info',
				});
			}
		}
		else {
			openToast({
				message: escapeHTML(error),
				type: 'danger',
			});
		}
	};

	const generalForm = (
		<ClayForm
			id="formEditFolder"
			onSubmit={(event) => {
				event.preventDefault();

				handleSubmit();
			}}
		>
			<EditFolderGeneralForm
				description={values.description}
				name={values.name}
				nameErrorMessage={errors.name as string}
				onDescriptionChange={(description) =>
					setValues({...values, description})
				}
				onNameChange={(name) => setValues({...values, name})}
				space={folderData.space}
			/>
		</ClayForm>
	);

	return (
		<div className="edit-folder">
			<ClayToolbar
				className="bg-white cms-control-menu container-fluid px-md-4 sticky-top top-bar"
				light
			>
				<ClayToolbar.Nav>
					<ClayToolbar.Item>
						<ClayButtonWithIcon
							aria-label={Liferay.Language.get('back')}
							borderless
							displayType="secondary"
							monospaced
							onClick={() => navigate(backURL)}
							size="sm"
							symbol="angle-left"
							title={Liferay.Language.get('back')}
						/>
					</ClayToolbar.Item>

					<ClayToolbar.Item className="text-left" expand>
						<h2 className="font-weight-semi-bold m-0 tbar-section text-5 text-dark">
							{isLoading ? (
								<span className="loading-animation"></span>
							) : (
								sub(
									Liferay.Language.get('edit-x'),
									folderData.title
								)
							)}
						</h2>
					</ClayToolbar.Item>

					<ClayToolbar.Item>
						<ClayButton
							borderless
							displayType="secondary"
							onClick={() => navigate(backURL)}
							size="sm"
						>
							{Liferay.Language.get('cancel')}
						</ClayButton>
					</ClayToolbar.Item>

					<ClayToolbar.Item>
						<ClayButton.Group>
							<ClayButton
								disabled={isSubmitting}
								displayType="primary"
								onClick={() => handleSubmit()}
								size="sm"
							>
								{isSubmitting && (
									<span className="inline-item inline-item-before">
										<span
											aria-hidden="true"
											className="loading-animation"
										></span>
									</span>
								)}

								{Liferay.Language.get('save')}
							</ClayButton>

							{defaultValues && (
								<ClayDropDownWithItems
									className="btn-group"
									items={[
										{
											disabled:
												!currentDefaultValues.length ||
												!defaultValues.entriesCount,
											label: Liferay.Language.get(
												'save-and-apply-to-items'
											),
											onClick: () =>
												setShowApplyModal(true),
											symbolLeft: 'propagation',
										},
									]}
									trigger={
										<ClayButtonWithIcon
											aria-label={Liferay.Language.get(
												'more-options'
											)}
											disabled={isSubmitting}
											size="sm"
											symbol="caret-bottom"
											title={Liferay.Language.get(
												'more-options'
											)}
										/>
									}
								/>
							)}
						</ClayButton.Group>
					</ClayToolbar.Item>
				</ClayToolbar.Nav>
			</ClayToolbar>

			<VerticalNavLayout
				active={activeNavigation}
				aside={
					<>
						{defaultValues && (
							<div className="mb-4">
								<FolderSummary
									entriesCount={defaultValues.entriesCount}
									subfoldersCount={
										defaultValues.subfoldersCount
									}
								/>
							</div>
						)}

						<UnsavedChanges unsavedChanges={unsavedChanges} />
					</>
				}
				items={[
					{
						component: (
							<div className="container-fluid container-fluid-max-md py-4">
								{generalForm}
							</div>
						),
						id: 'general',
						label: Liferay.Language.get('general'),
					},
					{
						component: (
							<div className="container-fluid container-fluid-max-md edit-folder-default-values-content py-4">
								<DefaultValuesForm
									availableFields={availableFields}
									defaultLanguageId={defaultLanguageId}
									editorConfig={defaultValues?.editorConfig}
									folderName={folderData.title}
									inheritedItems={
										defaultValues?.inheritedItems ?? []
									}
									items={values.defaultValues}
									languageId={languageId ?? defaultLanguageId}
									locales={locales}
									onItemsChange={(items) =>
										setValues({
											...values,
											defaultValues: items,
										})
									}
									onLanguageIdChange={setLanguageId}
								/>
							</div>
						),
						id: 'default-values',
						label: Liferay.Language.get('default-values'),
					},
				].filter(({id}) => defaultValues || id !== 'default-values')}
				onActiveChange={(id) =>
					setActiveNavigation(id as EditFolderNavigation)
				}
				rowClassName="edit-folder-vertical-nav"
			/>

			{defaultValues && showApplyModal && (
				<ApplyDefaultValuesModal
					changedFieldLabels={unsavedChanges
						.filter(
							(unsavedChange) =>
								unsavedChange.navigation === 'default-values'
						)
						.map(
							(unsavedChange) =>
								unsavedChange.label ?? unsavedChange.field
						)}
					entriesCount={defaultValues.entriesCount}
					fieldLabels={currentDefaultValues.map((defaultValue) =>
						getDefaultValueFieldLabel(availableFields, defaultValue)
					)}
					folderName={getFolderTitle(values.name, folderData.space)}
					onApply={handleSubmit}
					onCloseModal={() => setShowApplyModal(false)}
				/>
			)}
		</div>
	);
};

export default EditFolderDefaultValues;
