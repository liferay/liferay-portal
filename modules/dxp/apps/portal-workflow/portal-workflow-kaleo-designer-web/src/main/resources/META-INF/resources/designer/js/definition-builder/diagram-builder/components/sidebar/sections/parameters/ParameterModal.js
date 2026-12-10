/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayForm, {ClayInput} from '@clayui/form';
import ClayModal, {useModal} from '@clayui/modal';
import PropTypes from 'prop-types';
import React, {useState} from 'react';

import getModelParameterValueError from '../../../../../util/getModelParameterValueError';

const FieldFeedback = ({message}) => (
	<ClayForm.FeedbackGroup>
		<ClayForm.FeedbackItem>
			<ClayForm.FeedbackIndicator symbol="exclamation-full" />

			{message}
		</ClayForm.FeedbackItem>
	</ClayForm.FeedbackGroup>
);

const ParameterModal = ({
	modelParameters,
	onClose,
	onSave,
	parameter,
	parameterNames,
}) => {
	const [name, setName] = useState(parameter?.name ?? '');
	const [submitted, setSubmitted] = useState(false);
	const [value, setValue] = useState(parameter?.value ?? '');

	const {observer} = useModal({onClose});

	const trimmedName = name.trim();

	const duplicated =
		trimmedName !== parameter?.name && parameterNames.includes(trimmedName);

	let nameError = null;

	if (submitted && !trimmedName) {
		nameError = Liferay.Language.get('this-field-is-required');
	}
	else if (submitted && duplicated) {
		nameError = Liferay.Language.get('this-parameter-is-already-set');
	}

	const trimmedValue = value.trim();

	const modelParameter = modelParameters.find(
		(currentModelParameter) => currentModelParameter.name === trimmedName
	);

	let valueError = null;

	if (submitted && !trimmedValue) {
		valueError = Liferay.Language.get('this-field-is-required');
	}
	else if (submitted && modelParameter) {
		valueError = getModelParameterValueError(modelParameter, trimmedValue);
	}

	const save = () => {
		setSubmitted(true);

		if (
			!trimmedName ||
			duplicated ||
			!trimmedValue ||
			(modelParameter &&
				getModelParameterValueError(modelParameter, trimmedValue))
		) {
			return;
		}

		onSave({name: trimmedName, value: trimmedValue});
	};

	return (
		<ClayModal center observer={observer} size="md">
			<ClayModal.Header
				closeButtonAriaLabel={Liferay.Language.get('close')}
			>
				{parameter
					? Liferay.Language.get('edit-parameter')
					: Liferay.Language.get('add-parameter')}
			</ClayModal.Header>

			<ClayModal.Body>
				<ClayForm.Group className={nameError ? 'has-error' : ''}>
					<label htmlFor="parameterName">
						{Liferay.Language.get('parameter')}

						<span className="ml-1 text-warning">*</span>
					</label>

					<ClayInput
						id="parameterName"
						onChange={({target}) => setName(target.value)}
						type="text"
						value={name}
					/>

					{nameError && <FieldFeedback message={nameError} />}
				</ClayForm.Group>

				<ClayForm.Group className={valueError ? 'has-error' : ''}>
					<label htmlFor="parameterValue">
						{Liferay.Language.get('value')}

						<span className="ml-1 text-warning">*</span>
					</label>

					<ClayInput
						id="parameterValue"
						onChange={({target}) => setValue(target.value)}
						type="text"
						value={value}
					/>

					{valueError && <FieldFeedback message={valueError} />}
				</ClayForm.Group>
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton displayType="secondary" onClick={onClose}>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton onClick={save}>
							{Liferay.Language.get('save')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
};

ParameterModal.propTypes = {
	modelParameters: PropTypes.arrayOf(
		PropTypes.shape({
			max: PropTypes.number,
			min: PropTypes.number,
			name: PropTypes.string,
			type: PropTypes.string,
		})
	).isRequired,
	onClose: PropTypes.func.isRequired,
	onSave: PropTypes.func.isRequired,
	parameter: PropTypes.shape({
		name: PropTypes.string,
		value: PropTypes.string,
	}),
	parameterNames: PropTypes.arrayOf(PropTypes.string).isRequired,
};

export default ParameterModal;
