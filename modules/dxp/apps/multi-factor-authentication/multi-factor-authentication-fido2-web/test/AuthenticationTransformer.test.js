/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fireEvent, screen, waitFor} from '@testing-library/react';

import AuthenticationTransformer from '../src/main/resources/META-INF/resources/js/AuthenticationTransformer';

const ASSERTION_REQUEST = JSON.stringify({
	publicKeyCredentialRequestOptions: {challenge: 'AQID'},
});

const CREDENTIAL = {
	getClientExtensionResults: () => ({}),
	id: 'credentialId',
	response: {
		authenticatorData: new Uint8Array([1, 2, 3]),
		clientDataJSON: new Uint8Array([1, 2, 3]),
		signature: new Uint8Array([1, 2, 3]),
		userHandle: null,
	},
	type: 'public-key',
};

const renderButton = () => {
	document.body.innerHTML = `
		<form>
			<div id="_portlet_messageContainer"></div>

			<button type="button">verify</button>

			<input id="_portlet_responseJSON" type="hidden" />
		</form>
	`;

	const button = screen.getByRole('button', {name: 'verify'});

	const {onClick} = AuthenticationTransformer({
		additionalProps: {assertionRequest: ASSERTION_REQUEST},
		portletNamespace: '_portlet_',
	});

	button.addEventListener('click', onClick);

	return button;
};

describe('AuthenticationTransformer', () => {
	let get;
	let submit;

	beforeEach(() => {
		get = jest.fn();

		Object.defineProperty(navigator, 'credentials', {
			configurable: true,
			value: {get},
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

	it('submits the credential when the button does not have focus', async () => {
		get.mockResolvedValue(CREDENTIAL);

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

	it('verifies the credential again after a failed attempt', async () => {
		get.mockRejectedValueOnce(new Error()).mockResolvedValueOnce(
			CREDENTIAL
		);

		const button = renderButton();

		fireEvent.click(button);

		expect(
			await screen.findByText(
				'your-authenticator-was-unable-to-verify-your-credential'
			)
		).toBeInTheDocument();
		expect(submit).not.toHaveBeenCalled();

		fireEvent.click(button);

		await waitFor(() => expect(submit).toHaveBeenCalledTimes(1));
	});
});
