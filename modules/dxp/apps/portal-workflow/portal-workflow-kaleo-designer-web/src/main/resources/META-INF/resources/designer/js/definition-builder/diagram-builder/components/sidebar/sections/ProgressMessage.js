/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayForm, {ClayInput} from '@clayui/form';
import React, {useContext} from 'react';

import {DefinitionBuilderContext} from '../../../../DefinitionBuilderContext';
import {defaultLanguageId} from '../../../../constants';
import {DiagramBuilderContext} from '../../../DiagramBuilderContext';
import HelpIcon from './shared-components/HelpIcon';

export default function ProgressMessage() {
	const {selectedLanguageId} = useContext(DefinitionBuilderContext);
	const {selectedItem, setSelectedItem} = useContext(DiagramBuilderContext);

	const languageId = selectedLanguageId || defaultLanguageId;

	return (
		<ClayForm.Group>
			<label htmlFor="progressMessage">
				{Liferay.Language.get('progress-message')}

				<HelpIcon
					className="ml-1"
					message={Liferay.Language.get('progress-message-help')}
				/>
			</label>

			<ClayInput
				id="progressMessage"
				onChange={({target}) =>
					setSelectedItem({
						...selectedItem,
						data: {
							...selectedItem.data,
							progressMessage: {
								...selectedItem.data.progressMessage,
								[languageId]: target.value,
							},
						},
					})
				}
				type="text"
				value={selectedItem.data.progressMessage?.[languageId] || ''}
			/>
		</ClayForm.Group>
	);
}
