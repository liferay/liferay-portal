/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import ImageEditor from '../src/main/resources/META-INF/resources/js/ImageEditor';

import '@testing-library/jest-dom';

let mockEncodedMimeType;

jest.mock('cropperjs', () =>
	jest.fn().mockImplementation((element) => {
		element.cropper = {
			destroy: () => {},
			getCroppedCanvas: () => ({
				toBlob: (callback) =>
					callback(new Blob(['image'], {type: mockEncodedMimeType})),
			}),
		};
	})
);

function renderImageEditor(onSave) {
	render(
		<ImageEditor
			imageId="1"
			imageSrc="image.webp"
			itemReturnType="returnType"
			mimeType="image/webp"
			onSave={onSave}
			saveURL="http://localhost/save"
		/>
	);
}

describe('ImageEditor', () => {
	it('does not save a WebP image that the browser encodes in another format', async () => {
		mockEncodedMimeType = 'image/png';

		const onSave = jest.fn();

		renderImageEditor(onSave);

		await userEvent.click(screen.getByText('save'));

		expect(
			await screen.findByText(
				'this-browser-is-unable-to-save-images-in-the-x-format'
			)
		).toBeInTheDocument();
		expect(fetch).not.toHaveBeenCalled();
		expect(onSave).not.toHaveBeenCalled();
	});

	it('saves a WebP image that the browser encodes as WebP', async () => {
		mockEncodedMimeType = 'image/webp';

		fetch.mockResponseOnce(JSON.stringify({success: true}));

		const onSave = jest.fn();

		renderImageEditor(onSave);

		await userEvent.click(screen.getByText('save'));

		await waitFor(() => expect(onSave).toHaveBeenCalled());
		expect(fetch).toHaveBeenCalledTimes(1);
	});
});
