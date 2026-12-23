/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayForm, {ClayCheckbox} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import ClayMultiSelect from '@clayui/multi-select';
import React, {useId, useState} from 'react';

import {AIAssistantActionOutcome, requestActionOutcome} from '../api';
import {
	AgentComponent,
	AgentComponentOption,
	HttpRequestAction,
} from '../types';
import AIAssistantMessageBalloonIcon from './AIAssistantMessageBalloonIcon';

import '../chat.scss';

export interface MultiselectComponentMessageBalloonProps {
	component: AgentComponent;
	getContext?: () => Record<string, unknown>;
	onAction?: (outcome: AIAssistantActionOutcome) => void;
	setIsGenerating: React.Dispatch<React.SetStateAction<boolean>>;
}

function getOptionContext(option: AgentComponentOption) {
	return (option.action['http-request'].body?.context ?? {}) as Record<
		string,
		unknown
	>;
}

const MultiselectComponentMessageBalloon: React.FC<
	MultiselectComponentMessageBalloonProps
> = ({component, getContext, onAction, setIsGenerating}) => {
	const [inputValue, setInputValue] = useState('');
	const [selectedIndexes, setSelectedIndexes] = useState<number[]>(() =>
		component.options.flatMap((option, index) =>
			option.selected ? [index] : []
		)
	);
	const [submitted, setSubmitted] = useState(false);

	const titleId = useId();

	const items = component.options.map((option, index) => ({
		label: option.label,
		value: String(index),
	}));

	const {secondaryButton} = component;

	const showSubmitButton =
		component.displayStyle === 'checkbox' || !!selectedIndexes.length;

	async function handleSecondaryButtonClick(option: AgentComponentOption) {
		const {body, ...httpRequest} = option.action['http-request'];

		await sendAction({
			...httpRequest,
			body: {
				...body,
				context: {
					...getOptionContext(option),
					...getContext?.(),
				},
			},
		});
	}

	async function handleSubmit() {
		const selectedOptions = selectedIndexes.map(
			(index) => component.options[index]
		);

		const keys = new Set(
			component.options.flatMap((option) =>
				Object.keys(getOptionContext(option))
			)
		);

		const {body, ...httpRequest} =
			component.options[0].action['http-request'];

		await sendAction({
			...httpRequest,
			body: {
				...body,
				context: {
					...Object.fromEntries(
						Array.from(keys).map((key) => [
							key,
							JSON.stringify(
								selectedOptions.map((option) =>
									String(getOptionContext(option)[key])
								)
							),
						])
					),
					...getContext?.(),
				},
			},
		});
	}

	async function sendAction(httpRequestAction: HttpRequestAction) {
		setSubmitted(true);

		setIsGenerating(true);

		const outcome = await requestActionOutcome(httpRequestAction);

		if (!outcome.success) {
			setIsGenerating(false);

			setSubmitted(false);
		}

		onAction?.(outcome);
	}

	function toggle(index: number) {
		setSelectedIndexes((previousIndexes) =>
			previousIndexes.includes(index)
				? previousIndexes.filter(
						(previousIndex) => previousIndex !== index
					)
				: [...previousIndexes, index]
		);
	}

	return (
		<>
			<div className="ai-assistant-chat__ai-assistant-message-balloon ai-assistant-chat__content-generation-balloon">
				<div className="ai-assistant-chat__content-generation-balloon-header">
					<AIAssistantMessageBalloonIcon />

					<span
						className="ai-assistant-chat__content-generation-balloon-title"
						id={titleId}
					>
						{component.title}
					</span>
				</div>

				<div className="ai-assistant-chat__content-generation-balloon-form">
					<ClayForm.Group
						aria-labelledby={titleId}
						className="ai-assistant-chat__multiselect mb-0"
						role="group"
					>
						{component.displayStyle === 'checkbox' ? (
							items.map((item, index) => (
								<ClayCheckbox
									checked={selectedIndexes.includes(index)}
									disabled={submitted}
									key={item.value}
									label={item.label}
									onChange={() => toggle(index)}
								/>
							))
						) : (
							<ClayMultiSelect
								allowsCustomLabel={false}
								aria-labelledby={titleId}
								disabled={submitted}
								items={selectedIndexes.map(
									(index) => items[index]
								)}
								onChange={setInputValue}
								onItemsChange={(selectedItems) =>
									setSelectedIndexes(
										selectedItems.map((item) =>
											Number(item.value)
										)
									)
								}
								placeholder={component.placeholder}
								sourceItems={items}
								spritemap={Liferay.Icons.spritemap}
								value={inputValue}
							>
								{(item) => {
									const {icon} =
										component.options[Number(item.value)];

									return (
										<ClayMultiSelect.Item
											key={item.value}
											onClick={(event) => {
												event.preventDefault();

												toggle(Number(item.value));

												setInputValue('');
											}}
											style={{cursor: 'pointer'}}
											textValue={item.label}
										>
											{icon && (
												<ClayIcon
													className="ai-assistant-chat__option-icon"
													spritemap={
														Liferay.Icons.spritemap
													}
													symbol={icon.toLowerCase()}
												/>
											)}

											{item.label}
										</ClayMultiSelect.Item>
									);
								}}
							</ClayMultiSelect>
						)}
					</ClayForm.Group>
				</div>
			</div>

			{(showSubmitButton || secondaryButton) && (
				<div className="ai-assistant-chat__multiselect-submit">
					{showSubmitButton && (
						<ClayButton
							disabled={submitted}
							displayType="primary"
							onClick={handleSubmit}
							size="sm"
						>
							{component.submitLabel ??
								Liferay.Language.get('submit')}
						</ClayButton>
					)}

					{secondaryButton && (
						<ClayButton
							disabled={submitted}
							displayType="secondary"
							onClick={() =>
								handleSecondaryButtonClick(secondaryButton)
							}
							size="sm"
						>
							{secondaryButton.icon && (
								<ClayIcon
									className="ai-assistant-chat__option-icon"
									spritemap={Liferay.Icons.spritemap}
									symbol={secondaryButton.icon.toLowerCase()}
								/>
							)}

							{secondaryButton.label}
						</ClayButton>
					)}
				</div>
			)}
		</>
	);
};

export default MultiselectComponentMessageBalloon;
