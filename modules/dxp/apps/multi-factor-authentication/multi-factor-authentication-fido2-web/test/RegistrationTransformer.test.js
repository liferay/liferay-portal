/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fireEvent, screen, waitFor} from '@testing-library/react';

import RegistrationTransformer from '../src/main/resources/META-INF/resources/js/RegistrationTransformer';

const PKCC_OPTIONS = JSON.stringify({
	challenge: 'AQID',
	excludeCredentials: [],
	user: {id: 'AQID'},
});

const renderButton = () => {
	document.body.innerHTML = `
		<form>
			<div id="_portlet_messageContainer"></div>

			<button type="button">register</button>

			<input id="_portlet_responseJSON" type="hidden" />
		</form>
	`;

	const button = screen.getByRole('button', {name: 'register'});

	const {onClick} = RegistrationTransformer({
		additionalProps: {pkccOptions: PKCC_OPTIONS},
		portletNamespace: '_portlet_',
	});

	button.addEventListener('click', onClick);

	return button;
};

describe('RegistrationTransformer', () => {
	let create;
	let submit;

	beforeEach(() => {
		create = jest.fn();

		Object.defineProperty(navigator, 'credentials', {
			configurable: true,
			value: {create},
		});

		submit = jest
			.spyOn(HTMLFormElement.prototype, 'submit')
			.mockImplementation(() => {});
	});

	afterEach(() => {
		delete navigator.credentials;

		document.body.innerHTML = '';

		jest.restoreAllMocks();
	});

	it('shows an error when the authenticator does not create a credential', async () => {
		create.mockRejectedValue(new Error());

		fireEvent.click(renderButton());

		expect(
			await screen.findByText(
				'your-authenticator-was-unable-to-create-a-credential'
			)
		).toBeInTheDocument();
		expect(submit).not.toHaveBeenCalled();
	});

	it('submits the credential when the button does not have focus', async () => {
		create.mockResolvedValue({
			getClientExtensionResults: () => ({}),
			id: 'credentialId',
			response: {
				attestationObject: new Uint8Array([1, 2, 3]),
				clientDataJSON: new Uint8Array([1, 2, 3]),
			},
			type: 'public-key',
		});

		const button = renderButton();

		// Unlike userEvent, fireEvent does not move the focus to the button

		fireEvent.click(button);

		expect(button).not.toHaveFocus();

		await waitFor(() => expect(submit).toHaveBeenCalledTimes(1));

		expect(submit.mock.instances[0]).toBe(button.form);
		expect(
			JSON.parse(document.getElementById('_portlet_responseJSON').value)
		).toEqual(expect.objectContaining({id: 'credentialId'}));
	});
});
