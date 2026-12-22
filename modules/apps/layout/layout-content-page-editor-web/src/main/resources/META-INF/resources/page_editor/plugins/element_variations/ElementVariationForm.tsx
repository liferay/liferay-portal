/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import {LanguagePicker, Option, Picker, SidePanel} from '@clayui/core';
import ClayForm, {ClayCheckbox, ClayInput, ClayToggle} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import ClayMultiSelect from '@clayui/multi-select';
import {useId} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import React, {useState} from 'react';

import CodeEditorField from './CodeEditorField';
import {Action, ElementVariation} from './elementVariationsReducer';
import getAvailableAudiences from './getAvailableAudiences';
import {EditableElementOption} from './getEditableElementOptions';

type ElementVariationFormData = Pick<
	ElementVariation,
	| 'active'
	| 'audienceEntryERCs'
	| 'hide'
	| 'html'
	| 'js'
	| 'key'
	| 'name'
	| 'targetElement'
>;

interface Props {
	audiences: Array<{label: string; value: string}>;
	defaultLanguageId: string;
	dispatch: React.Dispatch<Action>;
	editableElementOptions: EditableElementOption[];
	elementVariation: ElementVariationFormData;
	elementVariations: ElementVariation[];
	experienceAudiencesEntryERC?: string | null;
	languageId: string;
	locales: Array<{id: string; label: string; symbol: string}>;
	onCancel: () => void;
	onChange: (properties: Partial<ElementVariationFormData>) => void;
	onLanguageIdChange: (languageId: string) => void;
	onReloadPreview: () => void;
	onSave: () => void;
}

export default function ElementVariationForm({
	audiences,
	defaultLanguageId,
	dispatch,
	editableElementOptions,
	elementVariation,
	elementVariations,
	experienceAudiencesEntryERC,
	languageId,
	locales,
	onCancel,
	onChange,
	onLanguageIdChange,
	onReloadPreview,
	onSave,
}: Props) {
	const audienceId = useId();
	const nameId = useId();
	const targetElementId = useId();

	const targetElementItems = editableElementOptions.map(
		(editableElementOption, index) => ({
			key: String(index),
			label: editableElementOption.label,
			value: editableElementOption.value,
		})
	);

	const selectedTargetElementItem = targetElementItems.find(
		(targetElementItem) =>
			targetElementItem.value === elementVariation.targetElement
	);

	const availableAudiences = getAvailableAudiences(
		audiences,
		elementVariations,
		elementVariation,
		experienceAudiencesEntryERC
	);

	const editing = elementVariations.some(
		(existingElementVariation) =>
			existingElementVariation.key === elementVariation.key
	);

	const [errors, setErrors] = useState<{
		audience?: boolean;
		name?: boolean;
		targetElement?: boolean;
	}>({});

	const clearError = (field: 'audience' | 'name' | 'targetElement') =>
		setErrors((previousErrors) => ({...previousErrors, [field]: false}));

	const translating = languageId !== defaultLanguageId;

	const notLocalizableHint = translating ? (
		<span className="element-variations__not-localizable-label font-weight-lighter ml-1">
			({Liferay.Language.get('not-localizable')})
		</span>
	) : null;

	return (
		<>
			<SidePanel.Header
				className="border-bottom flex-shrink-0 px-3 py-3"
				closeButtonProps={{hidden: true}}
				messages={{
					backAriaLabel: Liferay.Language.get('back'),
				}}
				onBack={onCancel}
			>
				<div className="align-items-center d-flex">
					<span className="font-weight-bold">
						{editing
							? sub(
									Liferay.Language.get('edit-x'),
									Liferay.Language.get('variation')
								)
							: sub(
									Liferay.Language.get('new-x'),
									Liferay.Language.get('variation')
								)}
					</span>

					<div className="ml-auto">
						<LanguagePicker
							defaultLocaleId={defaultLanguageId}
							hideTriggerText
							locales={locales}
							messages={{
								default: Liferay.Language.get('default'),
								option: Liferay.Language.get('x-language-x'),
								translated: Liferay.Language.get('translated'),
								translating:
									Liferay.Language.get('translating-x-x'),
								trigger: Liferay.Language.get(
									'select-a-language.-current-language-x'
								),
								untranslated:
									Liferay.Language.get('not-translated'),
							}}
							onSelectedLocaleChange={(id) =>
								onLanguageIdChange(String(id))
							}
							selectedLocaleId={languageId}
							small
						/>
					</div>
				</div>
			</SidePanel.Header>

			<SidePanel.Body className="flex-grow-1 overflow-auto p-3">
				<ClayForm.Group
					className={errors.name ? 'has-error' : undefined}
					small
				>
					<label htmlFor={nameId}>
						{Liferay.Language.get('name')}

						<ClayIcon
							className="mr-1 reference-mark"
							symbol="asterisk"
						/>

						{notLocalizableHint}
					</label>

					<ClayInput
						defaultValue={elementVariation.name}
						id={nameId}
						onBlur={(event) => {
							onChange({name: event.target.value});
							clearError('name');
						}}
						readOnly={translating}
						type="text"
					/>

					{errors.name ? <RequiredFieldFeedback /> : null}
				</ClayForm.Group>

				<ClayForm.Group
					className={errors.targetElement ? 'has-error' : undefined}
					small
				>
					<label htmlFor={targetElementId}>
						{Liferay.Language.get('page-element')}

						<ClayIcon
							className="mr-1 reference-mark"
							symbol="asterisk"
						/>

						{notLocalizableHint}
					</label>

					<Picker
						aria-label={Liferay.Language.get('page-element')}
						className="form-control-sm"
						disabled={translating}
						id={targetElementId}
						items={targetElementItems}
						onSelectionChange={(selection) => {
							const targetElementItem = targetElementItems.find(
								(currentTargetElementItem) =>
									currentTargetElementItem.key ===
									String(selection)
							);

							onChange({
								audienceEntryERCs: [],
								targetElement: targetElementItem?.value ?? '',
							});

							clearError('targetElement');
						}}
						selectedKey={selectedTargetElementItem?.key}
					>
						{(item) => (
							<Option key={item.key} textValue={item.label}>
								<span
									className="d-block"
									onMouseEnter={() =>
										dispatch({
											highlightedTargetElement:
												item.value,
											type: 'SET_HIGHLIGHTED_TARGET_ELEMENT',
										})
									}
									onMouseLeave={() =>
										dispatch({
											highlightedTargetElement: null,
											type: 'SET_HIGHLIGHTED_TARGET_ELEMENT',
										})
									}
								>
									{item.label}
								</span>
							</Option>
						)}
					</Picker>

					{errors.targetElement ? <RequiredFieldFeedback /> : null}
				</ClayForm.Group>

				{elementVariation.targetElement ? (
					<>
						<ClayForm.Group
							className={
								errors.audience ? 'has-error' : undefined
							}
							small
						>
							<label htmlFor={audienceId}>
								{Liferay.Language.get('audience')}

								<ClayIcon
									className="mr-1 reference-mark"
									symbol="asterisk"
								/>

								{notLocalizableHint}
							</label>

							<ClayMultiSelect
								disabled={translating}
								id={audienceId}
								items={audiences.filter((audience) =>
									elementVariation.audienceEntryERCs.includes(
										audience.value
									)
								)}
								key={elementVariation.targetElement}
								onItemsChange={(
									items: Array<{
										label: string;
										value: string;
									}>
								) => {
									const existingAudiences = items
										.map((item) =>
											audiences.find(
												(audience) =>
													audience.value ===
													item.value
											)
										)
										.filter(
											(
												audience
											): audience is {
												label: string;
												value: string;
											} => Boolean(audience)
										);

									onChange({
										audienceEntryERCs:
											existingAudiences.map(
												(audience) => audience.value
											),
									});

									clearError('audience');
								}}
								sourceItems={availableAudiences}
							/>

							{errors.audience ? <RequiredFieldFeedback /> : null}
						</ClayForm.Group>

						<ClayForm.Group className="align-items-center d-flex my-4">
							<ClayToggle
								disabled={translating}
								label={Liferay.Language.get(
									'hide-page-element'
								)}
								onToggle={(hide) => {
									const properties: Partial<ElementVariationFormData> =
										{hide};

									if (hide) {
										properties.html = {};
										properties.js = {};
									}

									onChange(properties);
								}}
								toggled={elementVariation.hide}
							/>

							{translating ? (
								<span className="element-variations__not-localizable-label font-weight-lighter mb-1 ml-2 text-2">
									({Liferay.Language.get('not-localizable')})
								</span>
							) : null}
						</ClayForm.Group>

						{elementVariation.hide ? null : (
							<>
								<CodeEditorField
									defaultLanguageValue={
										translating
											? elementVariation.html[
													defaultLanguageId
												] ?? ''
											: undefined
									}
									initialValue={
										elementVariation.html[languageId] ?? ''
									}
									key={`html-${languageId}`}
									label={Liferay.Language.get('html')}
									mode="text/html"
									onChange={(value) =>
										onChange({
											html: {
												...elementVariation.html,
												[languageId]: value,
											},
										})
									}
								/>

								<CodeEditorField
									defaultLanguageValue={
										translating
											? elementVariation.js[
													defaultLanguageId
												] ?? ''
											: undefined
									}
									description={Liferay.Language.get(
										'changes-persist-in-the-preview.-reload-to-update'
									)}
									initialValue={
										elementVariation.js[languageId] ?? ''
									}
									key={`js-${languageId}`}
									label={Liferay.Language.get('javascript')}
									mode="text/javascript"
									onChange={(value) =>
										onChange({
											js: {
												...elementVariation.js,
												[languageId]: value,
											},
										})
									}
								/>

								<div className="mb-4">
									<ClayButton
										displayType="secondary"
										onClick={onReloadPreview}
										size="xs"
									>
										<ClayIcon
											className="mr-2"
											symbol="reload"
										/>

										{Liferay.Language.get('reload')}
									</ClayButton>
								</div>
							</>
						)}

						<ClayForm.Group className="d-flex my-4" small>
							<ClayCheckbox
								checked={!elementVariation.active}
								disabled={translating}
								label={Liferay.Language.get(
									'disable-variation'
								)}
								onChange={(event) =>
									onChange({active: !event.target.checked})
								}
							/>

							{translating ? (
								<span className="element-variations__not-localizable-label font-weight-lighter mb-1 ml-2 text-2">
									({Liferay.Language.get('not-localizable')})
								</span>
							) : null}
						</ClayForm.Group>
					</>
				) : null}
			</SidePanel.Body>

			<SidePanel.Footer className="border-top d-flex flex-shrink-0 p-3">
				<ClayButton
					borderless
					displayType="secondary"
					onClick={onCancel}
					size="sm"
				>
					{Liferay.Language.get('cancel')}
				</ClayButton>

				<ClayButton
					className="ml-2"
					displayType="primary"
					onClick={() => {
						const nextErrors = {
							audience:
								Boolean(elementVariation.targetElement) &&
								!elementVariation.audienceEntryERCs.length,
							name: !elementVariation.name,
							targetElement: !selectedTargetElementItem,
						};

						if (
							nextErrors.audience ||
							nextErrors.name ||
							nextErrors.targetElement
						) {
							setErrors(nextErrors);

							return;
						}

						onSave();
					}}
					size="sm"
				>
					{Liferay.Language.get('save')}
				</ClayButton>
			</SidePanel.Footer>
		</>
	);
}

function RequiredFieldFeedback() {
	return (
		<ClayForm.FeedbackGroup role="alert">
			<ClayForm.FeedbackItem className="text-2">
				<ClayForm.FeedbackIndicator symbol="times-circle-full" />

				{Liferay.Language.get('this-field-is-required')}
			</ClayForm.FeedbackItem>
		</ClayForm.FeedbackGroup>
	);
}
