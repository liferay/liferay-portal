/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {EditFolderValues} from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/types/EditFolder';
import getUnsavedChanges from '../../../../../../src/main/resources/META-INF/resources/js/main_view/folders/default_values/utils/getUnsavedChanges';

const INITIAL_VALUES: EditFolderValues = {
	defaultValues: [
		{
			name: 'description',
			type: 'RichText',
			value: {en_US: 'Description', it_IT: ''},
		},
		{
			name: 'title',
			type: 'Text',
			value: {en_US: 'Title'},
		},
	],
	description: 'Folder description',
	name: {en_US: 'Folder', es_ES: 'Carpeta'},
};

describe('getUnsavedChanges', () => {
	it('returns no changes when nothing changed', () => {
		expect(getUnsavedChanges(INITIAL_VALUES, INITIAL_VALUES)).toEqual([]);
	});

	it('returns the changed general fields', () => {
		expect(
			getUnsavedChanges(INITIAL_VALUES, {
				...INITIAL_VALUES,
				description: 'New folder description',
				name: {en_US: 'Folder', es_ES: 'Nueva carpeta'},
			})
		).toEqual([
			{field: 'description', navigation: 'general', type: 'changed'},
			{field: 'name', navigation: 'general', type: 'changed'},
		]);
	});

	it('ignores the name translations that only lost an empty value', () => {
		expect(
			getUnsavedChanges(
				{...INITIAL_VALUES, name: {en_US: 'Folder'}},
				{...INITIAL_VALUES, name: {en_US: 'Folder', es_ES: ''}}
			)
		).toEqual([]);
	});

	it('returns the added, changed and removed default values', () => {
		expect(
			getUnsavedChanges(INITIAL_VALUES, {
				...INITIAL_VALUES,
				defaultValues: [
					{
						name: 'title',
						type: 'Text',
						value: {en_US: 'Title', it_IT: 'Titolo'},
					},
					{
						listTypeDefinitionERC: 'list',
						name: 'category',
						type: 'Picklist',
						value: 'key',
					},
				],
			})
		).toEqual([
			{
				field: 'title',
				key: '#title#Text',
				navigation: 'default-values',
				type: 'changed',
			},
			{
				field: 'category',
				key: 'list#category#Picklist',
				navigation: 'default-values',
				type: 'added',
			},
			{
				field: 'description',
				key: '#description#RichText',
				navigation: 'default-values',
				type: 'removed',
			},
		]);
	});

	it('treats a default value without any language as removed', () => {
		expect(
			getUnsavedChanges(INITIAL_VALUES, {
				...INITIAL_VALUES,
				defaultValues: [
					{
						name: 'description',
						type: 'RichText',
						value: {en_US: '', it_IT: ''},
					},
					INITIAL_VALUES.defaultValues[1],
				],
			})
		).toEqual([
			{
				field: 'description',
				key: '#description#RichText',
				navigation: 'default-values',
				type: 'removed',
			},
		]);
	});

	it('ignores empty languages', () => {
		expect(
			getUnsavedChanges(INITIAL_VALUES, {
				...INITIAL_VALUES,
				defaultValues: [
					{
						name: 'description',
						type: 'RichText',
						value: {en_US: 'Description', es_ES: ''},
					},
					{
						name: 'title',
						type: 'Text',
						value: {en_US: 'Title'},
					},
				],
			})
		).toEqual([]);
	});

	it('distinguishes default values with the same name and a different type', () => {
		expect(
			getUnsavedChanges(INITIAL_VALUES, {
				...INITIAL_VALUES,
				defaultValues: [
					INITIAL_VALUES.defaultValues[0],
					{
						name: 'title',
						type: 'LongText',
						value: {en_US: 'Title'},
					},
				],
			})
		).toEqual([
			{
				field: 'title',
				key: '#title#LongText',
				navigation: 'default-values',
				type: 'added',
			},
			{
				field: 'title',
				key: '#title#Text',
				navigation: 'default-values',
				type: 'removed',
			},
		]);
	});
});
