/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import getLocalizedValues from '../../../../src/main/resources/META-INF/resources/js/content_editor/utils/getLocalizedValues';

function createForm(html: string) {
	const form = document.createElement('form');

	form.innerHTML = html;

	return form;
}

describe('getLocalizedValues', () => {
	it('collects the value of each language of a localized field', () => {
		const form = createForm(`
			<input name="ObjectField_title" value="Hello" />
			<input name="ObjectField_title_en_US" value="Hello" />
			<input name="ObjectField_title_es_ES" value="Hola" />
		`);

		expect(
			getLocalizedValues(form, [{localized: true, name: 'title'}])
		).toEqual({title_i18n: {en_US: 'Hello', es_ES: 'Hola'}});
	});

	it('does not mix fields that share a name prefix', () => {
		const form = createForm(`
			<input name="ObjectField_title_en_US" value="Hello" />
			<input name="ObjectField_titleExtra_en_US" value="Other" />
		`);

		expect(
			getLocalizedValues(form, [{localized: true, name: 'title'}])
		).toEqual({title_i18n: {en_US: 'Hello'}});
	});

	it('ignores fields that are not localized', () => {
		const form = createForm(`
			<input name="ObjectField_price_en_US" value="10" />
		`);

		expect(
			getLocalizedValues(form, [
				{localized: false, name: 'price'},
				{name: 'quantity'},
			])
		).toEqual({});
	});

	it('reads textareas and returns an empty map when the field has no controls', () => {
		const form = createForm(`
			<textarea name="ObjectField_description_pt_BR">Olá</textarea>
		`);

		expect(
			getLocalizedValues(form, [
				{localized: true, name: 'description'},
				{localized: true, name: 'summary'},
			])
		).toEqual({
			description_i18n: {pt_BR: 'Olá'},
			summary_i18n: {},
		});
	});

	it('skips languages with a blank value', () => {
		const form = createForm(`
			<input name="ObjectField_title_en_US" value="Hello" />
			<input name="ObjectField_title_es_ES" value="   " />
			<input name="ObjectField_title_fr_FR" value="" />
		`);

		expect(
			getLocalizedValues(form, [{localized: true, name: 'title'}])
		).toEqual({title_i18n: {en_US: 'Hello'}});
	});
});
