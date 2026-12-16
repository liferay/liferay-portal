/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import FileEntryPicker from '../../../src/main/resources/META-INF/resources/js/document_library/FileEntryPicker';

const NAMESPACE = '_namespace_';

function renderFileEntryPicker({clearFileNameOnRemove = true} = {}) {
	render(
		<>
			<input aria-label="file-name" id={`${NAMESPACE}fileName`} />

			<FileEntryPicker
				clearFileNameOnRemove={clearFileNameOnRemove}
				maxFileSize={1000}
				maxMimeTypeSize={{}}
				namespace={NAMESPACE}
				validExtensions=".pdf"
			/>
		</>
	);

	return screen.getByLabelText('file-name');
}

async function selectFile(name) {
	await userEvent.upload(
		document.getElementById(`${NAMESPACE}file`),
		new File(['content'], name, {type: 'application/pdf'})
	);

	expect(screen.getByText(name)).toBeInTheDocument();
}

async function removeFile() {
	await userEvent.click(screen.getByRole('button', {name: 'remove'}));

	expect(screen.queryByRole('button', {name: 'remove'})).toBeNull();
}

describe('FileEntryPicker', () => {
	beforeEach(() => {
		window[`${NAMESPACE}updateFileNameAndTitle`] = () => {
			const fileNameInput = document.getElementById(
				`${NAMESPACE}fileName`
			);

			if (!fileNameInput.value) {
				fileNameInput.value = document.getElementById(
					`${NAMESPACE}file`
				).files[0].name;
			}
		};
	});

	afterEach(() => {
		delete window[`${NAMESPACE}updateFileNameAndTitle`];
	});

	it('clears the file name filled in from the removed file', async () => {
		const fileNameInput = renderFileEntryPicker();

		await selectFile('upload.pdf');

		expect(fileNameInput).toHaveValue('upload.pdf');

		await removeFile();

		expect(fileNameInput).toHaveValue('');
	});

	it('clears the file name filled in from a file replaced before removal', async () => {
		const fileNameInput = renderFileEntryPicker();

		await selectFile('first.pdf');
		await selectFile('second.pdf');

		expect(fileNameInput).toHaveValue('first.pdf');

		await removeFile();

		expect(fileNameInput).toHaveValue('');
	});

	it('keeps a file name typed before selecting the file', async () => {
		const fileNameInput = renderFileEntryPicker();

		await userEvent.type(fileNameInput, 'formulir.pdf');

		await selectFile('upload.pdf');
		await removeFile();

		expect(fileNameInput).toHaveValue('formulir.pdf');
	});

	it('keeps the file name when clearing on remove is disabled', async () => {
		const fileNameInput = renderFileEntryPicker({
			clearFileNameOnRemove: false,
		});

		await selectFile('upload.pdf');
		await removeFile();

		expect(fileNameInput).toHaveValue('upload.pdf');
	});
});
