/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import '@testing-library/jest-dom';

import SegmentsEntryDeprecationFeatureIndicator from '../../../../src/main/resources/META-INF/resources/js/components/SegmentsEntryDeprecationFeatureIndicator/index';

const LEARN_RESOURCE_CONTEXT = {
	'frontend-js-components-web': {
		'deprecated-features': {
			en_US: {
				message: 'Learn more about deprecated features.',
				url: 'https://learn.liferay.com/deprecated-features',
			},
		},
	},
};

const renderSegmentsEntryDeprecationFeatureIndicator = (props) =>
	render(
		<SegmentsEntryDeprecationFeatureIndicator
			learnResourceContext={LEARN_RESOURCE_CONTEXT}
			{...props}
		/>
	);

describe('SegmentsEntryDeprecationFeatureIndicator', () => {
	it('links to the audience administration when the audiences URL is given', async () => {
		renderSegmentsEntryDeprecationFeatureIndicator({
			audiencesURL: 'audiencesURL',
		});

		await userEvent.click(screen.getByRole('button'));

		expect(
			screen.getByText(
				'segments-are-deprecated-and-will-be-replaced-by-audiences',
				{exact: false}
			)
		).toBeInTheDocument();
		expect(
			screen.getByText('Learn more about deprecated features.')
		).toBeInTheDocument();
		expect(
			screen.getByText(
				'convert-this-segment-to-an-audience-in-the-audience-administration',
				{exact: false}
			)
		).toBeInTheDocument();
	});

	it('does not link to the audience administration without the audiences URL', async () => {
		renderSegmentsEntryDeprecationFeatureIndicator();

		await userEvent.click(screen.getByRole('button'));

		expect(
			screen.getByText(
				'segments-are-deprecated-and-will-be-replaced-by-audiences',
				{exact: false}
			)
		).toBeInTheDocument();
		expect(
			screen.getByText('Learn more about deprecated features.')
		).toBeInTheDocument();
		expect(
			screen.queryByText(
				'convert-this-segment-to-an-audience-in-the-audience-administration',
				{exact: false}
			)
		).not.toBeInTheDocument();
	});
});
