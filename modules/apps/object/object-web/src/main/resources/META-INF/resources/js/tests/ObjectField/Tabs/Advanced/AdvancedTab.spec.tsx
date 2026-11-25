/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import React from 'react';

import {AdvancedTab} from '../../../../components/ObjectField/Tabs/Advanced/AdvancedTab';

describe('AdvancedTab', () => {
	it('enables the read only section when the field is required', () => {
		render(
			<AdvancedTab
				containerWrapper={({children}) => <>{children}</>}
				creationLanguageId="en_US"
				decimalSeparator="."
				defaultValueSidebarElements={[]}
				errors={{}}
				isDefaultStorageType
				isRootDescendantNode={false}
				learnResources={{}}
				readOnlySidebarElements={[]}
				setValues={jest.fn()}
				values={{
					businessType: 'Text',
					objectFieldSettings: [],
					readOnly: 'false',
					required: true,
				}}
			/>
		);

		expect(screen.getByLabelText('true')).toBeEnabled();
		expect(screen.getByLabelText('false')).toBeEnabled();
	});
});
