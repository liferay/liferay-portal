/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import React from 'react';

import '@testing-library/jest-dom';

import {EXECUTION_MODES} from '../../src/main/resources/META-INF/resources/js/constants';
import ConfirmationModalBody from '../../src/main/resources/META-INF/resources/js/execution_options/ConfirmationModalBody';

describe('ConfirmationModalBody', () => {
	it('hides the view disk space link without disk space', () => {
		render(
			<ConfirmationModalBody
				cmd="reindex"
				executionMode={EXECUTION_MODES.CONCURRENT.value}
				portletNamespace="_namespace_"
			/>
		);

		expect(
			screen.queryByRole('button', {name: 'view-disk-space'})
		).not.toBeInTheDocument();
	});

	it('shows the view disk space link with disk space', () => {
		render(
			<ConfirmationModalBody
				availableDiskSpace={Math.random() * 100}
				cmd="reindex"
				executionMode={EXECUTION_MODES.CONCURRENT.value}
				isLowOnDiskSpace={false}
				portletNamespace="_namespace_"
				usedDiskSpace={Math.random() * 100}
			/>
		);

		expect(
			screen.getByRole('button', {name: 'view-disk-space'})
		).toBeInTheDocument();
	});
});
