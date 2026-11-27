/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import ClayForm from '@clayui/form';
import ClayToolbar from '@clayui/toolbar';
import {openToast} from 'frontend-js-components-web';
import {escapeHTML, navigate, sub} from 'frontend-js-web';
import React, {FormEvent, useEffect, useMemo, useState} from 'react';

import '../../../../css/folders/default_values/EditFolderDefaultValues.scss';
import VerticalNavLayout from '../../../common/components/VerticalNavLayout';
import {
	Errors,
	required,
	validate,
} from '../../../common/components/forms/validations';
import CMSDefaultValueService from '../../../common/services/CMSDefaultValueService';
import FolderService from '../../../common/services/FolderService';
import {getFormattedLabel} from '../../../common/utils/getFormattedText';
import {EditFolderGeneralForm, useFolderData} from '../EditFolder';
import DefaultValuesForm from './components/DefaultValuesForm';
import UnsavedChanges from './components/UnsavedChanges';
import {
	DefaultValuesProps,
	EditFolderNavigation,
	EditFolderValues,
} from './types/EditFolder';
import getLocales from './utils/getLocales';
import getUnsavedChanges, {normalizeValue} from './utils/getUnsavedChanges';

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
			navigation === 'default-values' ? 'default-values' : 'general'
		);
	const [errors, setErrors] = useState<Errors>({});
	const [initialValues, setInitialValues] = useState<EditFolderValues>({
		defaultValues: defaultValues?.items ?? [],
		description: '',
		name: '',
	});
	const [isSubmitting, setIsSubmitting] = useState<boolean>(false);
	const [values, setValues] = useState<EditFolderValues>(initialValues);

	const {folderData, isLoading} = useFolderData(folderId);

	const {defaultLanguageId, locales} = useMemo(
		() => getLocales(folderData.space.settings),
		[folderData.space.settings]
	);

	const [languageId, setLanguageId] = useState<string>();

	const unsavedChanges = useMemo(
		() => getUnsavedChanges(initialValues, values),
		[initialValues, values]
	);

	useEffect(() => {
		const folderValues = {
			defaultValues: defaultValues?.items ?? [],
			description: folderData.description ?? '',
			name: folderData.title ?? '',
		};

		setInitialValues(folderValues);
		setValues(folderValues);
	}, [defaultValues, folderData]);

	const handleSubmit = async (event?: FormEvent) => {
		event?.preventDefault();

		const validationErrors = validate({name: [required]}, values);

		setErrors(validationErrors);

		if (Object.keys(validationErrors).length) {
			setActiveNavigation('general');

			return;
		}

		setIsSubmitting(true);

		let {error} = await FolderService.updateFolder({
			description: values.description,
			id: parseInt(folderId, 10),
			label: values.name,
			title: values.name,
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
				className: 'com.liferay.object.model.ObjectEntryFolder',
				defaultValues: values.defaultValues.flatMap((defaultValue) => {
					const value = normalizeValue(defaultValue.value);

					return value === undefined
						? []
						: [{...defaultValue, value}];
				}),
				externalReferenceCode: defaultValues.externalReferenceCode,
				groupId: defaultValues.groupId,
			}));
		}

		setIsSubmitting(false);

		if (!error) {
			navigate(backURL);

			openToast({
				message: sub(
					Liferay.Language.get('x-was-updated-successfully'),
					getFormattedLabel(values.name)
				),
				type: 'success',
			});
		}
		else {
			openToast({
				message: escapeHTML(error),
				type: 'danger',
			});
		}
	};

	const generalForm = (
		<ClayForm id="formEditFolder" onSubmit={handleSubmit}>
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
									initialValues.name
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
					</ClayToolbar.Item>
				</ClayToolbar.Nav>
			</ClayToolbar>

			<VerticalNavLayout
				active={activeNavigation}
				aside={<UnsavedChanges unsavedChanges={unsavedChanges} />}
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
									defaultLanguageId={defaultLanguageId}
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
				]}
				onActiveChange={(id) =>
					setActiveNavigation(id as EditFolderNavigation)
				}
				rowClassName="edit-folder-vertical-nav"
			/>
		</div>
	);
};

export default EditFolderDefaultValues;
