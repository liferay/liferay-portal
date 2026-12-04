/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import UserNameFields from '../src/main/resources/META-INF/resources/js/UserNameFields';

const NAMESPACE = '_com_liferay_login_web_portlet_CreateAccountPortlet_';

const PORTAL_URL = `${window.location.origin}/web/guest/create-account?p_p_id=com_liferay_login_web_portlet_CreateAccountPortlet`;

function renderUserNameFields(baseURL) {
	document.body.innerHTML = `
		<form id="${NAMESPACE}fm">
			<label for="${NAMESPACE}languageId">Language</label>
			<select id="${NAMESPACE}languageId">
				<option value="en_US">English</option>
				<option value="es_ES">Spanish</option>
			</select>
			<div id="${NAMESPACE}userNameFields">
				<label for="${NAMESPACE}firstName">First Name</label>
				<input id="${NAMESPACE}firstName" name="${NAMESPACE}firstName" />
			</div>
		</form>
	`;

	return new UserNameFields({
		baseURL,
		formNode: `#${NAMESPACE}fm`,
		languageIdSelectNode: `#${NAMESPACE}languageId`,
		portletNamespace: NAMESPACE,
		userNameFieldsNode: `#${NAMESPACE}userNameFields`,
	});
}

describe('UserNameFields', () => {
	afterEach(() => {
		jest.restoreAllMocks();
	});

	it('reloads the user name fields for the selected language', async () => {
		fetch.mockImplementationOnce(async () => ({
			text: async () =>
				`
					<div id="${NAMESPACE}userNameFields">
						<label for="${NAMESPACE}lastName">Apellido</label>
						<input id="${NAMESPACE}lastName" name="${NAMESPACE}lastName" />
					</div>
				`,
		}));

		renderUserNameFields(PORTAL_URL);

		await userEvent.selectOptions(
			screen.getByLabelText('Language'),
			'es_ES'
		);

		expect(await screen.findByLabelText('Apellido')).toBeVisible();
		expect(screen.queryByLabelText('First Name')).not.toBeInTheDocument();
	});

	it('keeps the user name fields when the base URL is on another origin', async () => {
		jest.spyOn(console, 'error').mockImplementation(() => {});

		renderUserNameFields(
			'https://www.example.com/?p_p_id=com_liferay_login_web_portlet_CreateAccountPortlet'
		);

		await userEvent.selectOptions(
			screen.getByLabelText('Language'),
			'es_ES'
		);

		await waitFor(() =>
			expect(screen.getByLabelText('First Name')).toBeVisible()
		);

		expect(fetch).not.toHaveBeenCalled();
	});
});
