/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ImageProcessor from '../../../../src/main/resources/META-INF/resources/page_editor/app/processors/ImageProcessor';
import {openImageSelector} from '../../../../src/main/resources/META-INF/resources/page_editor/common/openImageSelector';

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/app/config/index',
	() => ({
		config: {
			defaultLanguageId: 'en_US',
		},
	})
);

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/common/openImageSelector',
	() => ({
		openImageSelector: jest.fn(),
	})
);

const IMAGE = {
	title: 'sample-image.jpg',
	url: 'sample-image.jpg',
};

function selectImage(editableConfig, languageId) {
	openImageSelector.mockImplementation((changeCallback) =>
		changeCallback(IMAGE)
	);

	const changeCallback = jest.fn();

	ImageProcessor.createEditor(
		null,
		changeCallback,
		() => {},
		{},
		'',
		editableConfig,
		languageId
	);

	return changeCallback;
}

describe('ImageProcessor', () => {
	describe('createEditor', () => {
		it('clears the alt of only the current language when an image is selected', () => {
			expect(
				selectImage({alt: {de_DE: 'TestDE', en_US: 'TestEN'}}, 'de_DE')
			).toHaveBeenCalledWith(IMAGE, {alt: {de_DE: '', en_US: 'TestEN'}});
		});

		it('adds an empty alt for the current language when an image is selected without a config', () => {
			expect(selectImage(undefined, 'de_DE')).toHaveBeenCalledWith(
				IMAGE,
				{
					alt: {de_DE: ''},
				}
			);
		});

		it('keeps a non-localized alt as the default language alt when an image is selected', () => {
			expect(selectImage({alt: 'TestEN'}, 'de_DE')).toHaveBeenCalledWith(
				IMAGE,
				{alt: {de_DE: '', en_US: 'TestEN'}}
			);
		});

		it('calls destroyCallback if the selector is closed without choosing an image', () => {
			openImageSelector.mockImplementation(
				(changeCallback, destroyCallback) => destroyCallback()
			);

			const destroyCallback = jest.fn();

			ImageProcessor.createEditor(null, () => {}, destroyCallback, {});
			expect(destroyCallback).toHaveBeenCalled();
		});
	});

	describe('render', () => {
		it('sets the editable image src', () => {
			const element = document.createElement('img');

			ImageProcessor.render(element, 'sandro-cv-photo.png');
			expect(element.getAttribute('src')).toBe('sandro-cv-photo.png');
		});

		it('sets the manual alt text', () => {
			const element = document.createElement('img');

			ImageProcessor.render(
				element,
				'image.png',
				{alt: {en_US: 'Manual alt'}},
				'en_US'
			);
			expect(element.alt).toBe('Manual alt');
		});

		it('keeps the alt text rendered by the server when the description comes from an image field', () => {
			const element = document.createElement('img');

			element.alt = 'Field alt';

			ImageProcessor.render(
				element,
				'image.png',
				{alt: {}, altFieldId: 'FileEntry_description'},
				'en_US'
			);
			expect(element.alt).toBe('Field alt');
		});

		it('looks for a child image if the editable element is not an image', () => {
			const element = document.createElement('div');
			const image = document.createElement('img');

			element.appendChild(image);
			ImageProcessor.render(element, 'default-image.gif');
			expect(image.getAttribute('src')).toBe('default-image.gif');
		});

		it('sets a configuration href and target if the editable element is a link', () => {
			const anchor = document.createElement('a');
			const image = document.createElement('img');

			anchor.appendChild(image);

			ImageProcessor.render(anchor, 'apple-pie.webp', {
				href: 'http://localpie',
				target: '_blank',
			});

			expect(anchor.getAttribute('href')).toBe('http://localpie');
			expect(anchor.getAttribute('target')).toBe('_blank');
			expect(image.getAttribute('src')).toBe('apple-pie.webp');
		});

		it('wraps everything with an anchor if the editable element is not a link', () => {
			const element = document.createElement('div');
			const image = document.createElement('img');

			element.appendChild(image);

			ImageProcessor.render(element, 'apple-pie.webp', {
				href: 'http://localpie',
				target: '_blank',
			});

			expect(image.parentElement instanceof HTMLAnchorElement).toBe(true);
			expect(image.parentElement.getAttribute('href')).toBe(
				'http://localpie'
			);
			expect(image.parentElement.getAttribute('target')).toBe('_blank');
			expect(image.getAttribute('src')).toBe('apple-pie.webp');
		});

		it('sets prefix to the href', () => {
			const div = document.createElement('div');
			const image = document.createElement('img');

			div.appendChild(image);

			ImageProcessor.render(div, 'apple-pie.webp', {
				href: 'pablo@pablo.me',
				prefix: 'mailto:',
				target: '_blank',
			});

			expect(image.parentElement.getAttribute('href')).toBe(
				'mailto:pablo@pablo.me'
			);
			expect(image.parentElement.getAttribute('target')).toBe('_blank');
			expect(image.getAttribute('src')).toBe('apple-pie.webp');
		});
	});
});
