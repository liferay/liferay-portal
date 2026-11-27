/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import ClayForm from '@clayui/form';
import ClayToolbar from '@clayui/toolbar';
import {useFormik} from 'formik';
import {FieldBase, openToast} from 'frontend-js-components-web';
import {navigate, sub, uuidv4} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import {SpaceInput} from '../../common/components/SpaceSelector';
import {FieldText} from '../../common/components/forms';
import {required, validate} from '../../common/components/forms/validations';
import FolderService, {TFolder} from '../../common/services/FolderService';
import SpaceService from '../../common/services/SpaceService';
import {Space} from '../../common/types/Space';
import {getFormattedLabel} from '../../common/utils/getFormattedText';

export type FolderData = Pick<TFolder, 'description' | 'title'> & {
	space: Pick<Space, 'name' | 'settings'>;
};

interface EditFolderGeneralFormProps {
	description: string;
	name: string;
	nameErrorMessage?: string;
	onDescriptionChange: (description: string) => void;
	onNameChange: (name: string) => void;
	space: FolderData['space'];
}

interface EditFolderProps {
	backURL: string;
	folderId: string;
}

export function EditFolderGeneralForm({
	description,
	name,
	nameErrorMessage,
	onDescriptionChange,
	onNameChange,
	space,
}: EditFolderGeneralFormProps) {
	const folderSpaceInputId = `${uuidv4()}folderSpace`;

	return (
		<>
			<h3 className="font-weight-semi-bold mb-4 text-6">
				{Liferay.Language.get('basic-info')}
			</h3>

			<FieldText
				errorMessage={nameErrorMessage}
				label={Liferay.Language.get('name')}
				name="folderName"
				onChange={(event) => onNameChange(event.target.value)}
				required
				value={name}
			/>

			<FieldBase
				id={folderSpaceInputId}
				label={Liferay.Language.get('space')}
				required
			>
				<SpaceInput
					aria-readonly
					id={folderSpaceInputId}
					readOnly
					spaceLogoColor={space.settings?.logoColor}
					spaceName={space.name}
					value={space.name}
				/>
			</FieldBase>

			<FieldText
				component="textarea"
				label={Liferay.Language.get('description')}
				name="folderDescription"
				onChange={(event) => onDescriptionChange(event.target.value)}
				value={description}
			/>
		</>
	);
}

export function useFolderData(folderId: string) {
	const [folderData, setFolderData] = useState<FolderData>({
		description: '',
		space: {
			name: 'Default',
			settings: {
				logoColor: 'outline-0',
			},
		},
		title: '',
	});
	const [isLoading, setIsLoading] = useState<boolean>(true);

	useEffect(() => {
		const fetchFolderData = async () => {
			setIsLoading(true);
			try {
				const response = await FolderService.getFolder(folderId);
				const space = await SpaceService.getSpace(
					response.scope?.externalReferenceCode!
				);

				setFolderData({...response, space});
			}
			catch (error: any) {
				throw new Error(
					error.message || Liferay.Language.get('an-error-occurred')
				);
			}
			finally {
				setIsLoading(false);
			}
		};

		fetchFolderData();
	}, [folderId]);

	return {folderData, isLoading};
}

const EditFolder: React.FC<EditFolderProps> = ({backURL, folderId}) => {
	const {folderData, isLoading} = useFolderData(folderId);

	const {
		errors,
		handleSubmit,
		isSubmitting,
		setFieldValue,
		setValues,
		values,
	} = useFormik({
		initialValues: {
			folderDescription: folderData.description,
			folderName: folderData.title,
			folderSpace: folderData.space,
		},
		onSubmit: async (formValues) => {
			const newFolderValues: TFolder = {
				description: formValues.folderDescription,
				id: parseInt(folderId, 10),
				label: formValues.folderName,
				title: formValues.folderName,
			};

			const {error} = await FolderService.updateFolder(newFolderValues);

			if (!error) {
				navigate(backURL);

				openToast({
					message: sub(
						Liferay.Language.get('x-was-updated-successfully'),
						getFormattedLabel(formValues.folderName)
					),
					type: 'success',
				});
			}
			else {
				openToast({
					message: error,
					type: 'danger',
				});
			}
		},
		validate: (values) =>
			validate(
				{
					folderName: [required],
				},
				values
			),
	});

	useEffect(() => {
		if (folderData) {
			setValues({
				folderDescription: folderData.description,
				folderName: folderData.title,
				folderSpace: folderData.space,
			});
		}
	}, [folderData, setValues]);

	return (
		<div className="edit-folder">
			<ClayToolbar className="container-fluid" light>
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
						<h2 className="font-weight-semi-bold m-0 text-5">
							{isLoading ? (
								<span className="loading-animation"></span>
							) : (
								folderData?.title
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
							form="formEditFolder"
							size="sm"
							type="submit"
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

			<div className="container-fluid container-fluid-max-md mt-4">
				<ClayForm id="formEditFolder" onSubmit={handleSubmit}>
					<EditFolderGeneralForm
						description={values.folderDescription}
						name={values.folderName}
						nameErrorMessage={errors.folderName}
						onDescriptionChange={(description) =>
							setFieldValue('folderDescription', description)
						}
						onNameChange={(name) =>
							setFieldValue('folderName', name)
						}
						space={values.folderSpace}
					/>
				</ClayForm>
			</div>
		</div>
	);
};

export default EditFolder;
