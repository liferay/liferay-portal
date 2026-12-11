/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {openModal} from 'frontend-js-components-web';

export default function ({
	namespace,
	redirectEntryPermanent,
	redirectEntrySourceURL,
	submitButtonLabel,
}) {
	const form = document[`${namespace}fm`];
	form.addEventListener('submit', savePatternRedirectEntry);

	function savePatternRedirectEntry() {
		const destinationURL = form.elements[`${namespace}destinationURL`];
		const sourceURL = form.elements[`${namespace}sourceURL`];

		if (!sourceURL.value) {
			sourceURL.focus();
		}
		else if (
			!destinationURL.value ||
			destinationURL
				.closest('.form-group')
				.classList.contains('has-error')
		) {
			destinationURL.focus();
			destinationURL.blur();
		}
		else if (
			form.elements[`${namespace}permanent`].value === 'true' &&
			(!redirectEntryPermanent ||
				sourceURL.value !== redirectEntrySourceURL)
		) {
			openModal({
				bodyHTML: Liferay.Language.get(
					'browsers-and-search-engines-cache-permanent-redirects-so-a-mistake-in-this-pattern-cannot-be-fully-undone.-consider-testing-the-pattern-as-a-temporary-redirect-first'
				),
				buttons: [
					{
						displayType: 'secondary',
						label: Liferay.Language.get('cancel'),
						type: 'cancel',
					},
					{
						displayType: 'primary',
						label: submitButtonLabel,
						onClick: ({processClose}) => {
							processClose();

							submitForm(form);
						},
					},
				],
				size: 'md',
				status: 'warning',
				title: Liferay.Language.get('permanent-redirect'),
			});
		}
		else {
			submitForm(form);
		}
	}
}
