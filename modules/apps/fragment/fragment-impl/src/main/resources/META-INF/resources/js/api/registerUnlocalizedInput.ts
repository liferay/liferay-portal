/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {getCurrentLanguageId} from './getCurrentLanguageId';

type Args = {
	availableLanguageIds?: string[];
	changeTextDirection?: boolean;
	customLocaleChangeHandler?: boolean;
	defaultLanguageId: Liferay.Language.Locale;
	inputElement?: HTMLInputElement;
	onLocaleChange?: (languageId: string) => void;
	readOnlyInputLabel?: HTMLSpanElement;
	unlocalizedFieldsState: 'disabled' | 'read-only';
	unlocalizedLabelTextContainer?: HTMLElement;
	unlocalizedMessageContainer: HTMLElement;
};

export function registerUnlocalizedInput({
	availableLanguageIds,
	changeTextDirection = true,
	customLocaleChangeHandler = false,
	defaultLanguageId,
	inputElement,
	onLocaleChange,
	readOnlyInputLabel,
	unlocalizedFieldsState,
	unlocalizedLabelTextContainer,
	unlocalizedMessageContainer,
}: Args) {
	const handleLocaleChange = ({
		languageId,
	}: {
		languageId: Liferay.Language.Locale;
	}) => {
		onLocaleChange?.(languageId);

		const editingDefaultLanguage = languageId === defaultLanguageId;

		// Show unlocalized icon and unlocalized label text for non-default language

		[unlocalizedMessageContainer, unlocalizedLabelTextContainer].forEach(
			(element) => {
				element?.classList.toggle('d-none', editingDefaultLanguage);
			}
		);

		if (changeTextDirection) {
			inputElement?.setAttribute(
				'dir',
				Liferay.Language.direction[languageId]!
			);
		}

		const isReadOnlyFieldState = unlocalizedFieldsState === 'read-only';

		if (isReadOnlyFieldState) {

			// Show "(Read Only)" label in input label

			readOnlyInputLabel?.classList.toggle(
				'd-none',
				editingDefaultLanguage
			);
		}
		else {

			// Remove disable attribute before submit to include the value in the form

			inputElement?.closest('form')?.addEventListener(
				'submit',
				() => {
					inputElement?.removeAttribute('disabled');
				},
				true
			);
		}

		if (customLocaleChangeHandler) {
			return;
		}

		// Change state of the input to disabled/readonly for non default language

		if (editingDefaultLanguage) {
			inputElement?.removeAttribute(
				isReadOnlyFieldState ? 'readonly' : 'disabled'
			);
		}
		else {
			inputElement?.setAttribute(
				isReadOnlyFieldState ? 'readonly' : 'disabled',
				''
			);
		}
	};

	const currentLanguageId = getCurrentLanguageId({
		availableLanguageIds,
		defaultLanguageId,
		inputElement,
	});

	if (currentLanguageId !== defaultLanguageId) {
		handleLocaleChange({languageId: currentLanguageId});
	}

	Liferay.on('localizationSelect:localeChanged', handleLocaleChange);
}
