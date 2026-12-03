/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useConfig} from 'data-engine-js-components-web';
import {ReactFieldBase as FieldBase} from 'dynamic-data-mapping-form-field-type/api';
import {fetch} from 'frontend-js-web';
import React, {useCallback, useEffect, useRef, useState} from 'react';

import AttachmentBase, {
	AttachmentBaseProps,
	AttachmentFile,
} from './AttachmentBase';
import AttachmentLocalizedObjectField from './AttachmentLocalizedObjectField';

import type {
	FieldChangeEventHandler,
	LocalizedValue,
} from 'dynamic-data-mapping-form-field-type';

export interface AttachmentProps
	extends AttachmentBaseProps<string | LocalizedValue<string>> {
	deleteURL?: string;
	fieldName: string;
	fileEntryProperties: AttachmentFile | LocalizedValue<AttachmentFile>;
	localizedObjectField: boolean;
	onChange: FieldChangeEventHandler<string | LocalizedValue<string>>;
}

export default function Attachment({
	deleteURL,
	fileEntryProperties,
	localizedObjectField,
	onChange,
	readOnly,
	tip,
	value,
	...otherProps
}: AttachmentProps) {
	const {portletNamespace} = useConfig();

	const [attachment, setAttachment] = useState<AttachmentFile | null>(
		fileEntryProperties as AttachmentFile | null
	);
	const [error, setError] = useState({});

	const submitButtonClickedRef = useRef(false);

	const deleteFileEntry = useCallback(async () => {
		if (!attachment) {
			return;
		}

		const {fileEntryId, groupId, source, uuid} = attachment;

		if (!fileEntryId) {
			return;
		}

		if (source === 'cms') {
			await fetch(`/o/cms/basic-documents/${fileEntryId}`, {
				headers: {
					Accept: 'application/json',
				},
				method: 'DELETE',
			});

			return;
		}

		if (deleteURL && groupId && uuid) {
			const formData = new FormData();

			formData.append(`${portletNamespace}groupId`, groupId);
			formData.append(`${portletNamespace}uuid`, uuid);

			await fetch(deleteURL, {
				body: formData,
				method: 'POST',
			});
		}
	}, [attachment, deleteURL, portletNamespace]);

	// Delete the uploaded file when the user leaves the page before this
	// widget submits its entry.

	useEffect(() => {
		const handleLeavePage = () => {
			if (!submitButtonClickedRef.current) {
				deleteFileEntry();
			}
		};

		Liferay.on('beforeNavigate', handleLeavePage);

		window.addEventListener('beforeunload', handleLeavePage);

		return () => {
			Liferay.detach('beforeNavigate', handleLeavePage);

			window.removeEventListener('beforeunload', handleLeavePage);
		};
	}, [deleteFileEntry]);

	useEffect(() => {
		const handleSubmitButtonClicked = () => {
			submitButtonClickedRef.current = true;
		};

		Liferay.on(
			`${portletNamespace}submitButtonClicked`,
			handleSubmitButtonClicked
		);

		return () => {
			Liferay.detach(
				`${portletNamespace}submitButtonClicked`,
				handleSubmitButtonClicked
			);
		};
	}, [portletNamespace]);

	const handleAttachmentChange = (
		attachmentValue: AttachmentFile,
		fileId: string
	) => {
		deleteFileEntry();

		setAttachment(attachmentValue);

		onChange({target: {value: fileId}});
	};

	const handleDelete = () => {
		deleteFileEntry();

		setAttachment(null);

		onChange({target: {value: ''}}); // TODO: fix backend to support null
	};

	return (
		<FieldBase
			readOnly={readOnly}
			tip={!readOnly ? tip : ''}
			{...otherProps}
			{...error}
		>
			{localizedObjectField ? (
				<AttachmentLocalizedObjectField
					{...otherProps}
					error={error}
					fileEntryProperties={
						fileEntryProperties as LocalizedValue<AttachmentFile>
					}
					onChange={onChange}
					readOnly={readOnly}
					setError={setError}
					tip={tip}
					value={value as LocalizedValue<string>}
				/>
			) : (
				<AttachmentBase
					{...otherProps}
					attachment={attachment}
					error={error}
					handleDelete={handleDelete}
					onAttachmentChange={handleAttachmentChange}
					readOnly={readOnly}
					setError={setError}
					tip={tip}
					value={value as string}
				/>
			)}
		</FieldBase>
	);
}
