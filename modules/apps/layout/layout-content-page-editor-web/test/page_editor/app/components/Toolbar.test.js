/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import React from 'react';

import Toolbar from '../../../../src/main/resources/META-INF/resources/page_editor/app/components/Toolbar';
import {config} from '../../../../src/main/resources/META-INF/resources/page_editor/app/config/index';
import StoreMother from '../../../../src/main/resources/META-INF/resources/page_editor/test_utils/StoreMother';

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/app/config/index',
	() => ({
		config: {
			addLaunchEntryOptions: {enabled: false},
			cmsBackURL: null,
			isCMS: true,
			toolbarId: 'toolbar',
		},
	})
);

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/app/js-index',
	() => ({
		ExperienceToolbarSection: () => null,
		ExperimentsLabel: () => null,
		HideSidebarButton: () => null,
		NetworkStatusBar: () => null,
		ToolbarActionsDropdown: () => null,
		Translation: () => null,
		Undo: () => null,
		ZoomAlert: () => null,
		useDropClear: () => null,
	})
);

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/app/components/DiscardDraftButton',
	() => () => null
);

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/app/components/EditModeSelector',
	() => () => null
);

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/app/components/PublishButton',
	() => () => null
);

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/app/components/ToggleConfigurationSidebarButton',
	() => () => null
);

jest.mock(
	'../../../../src/main/resources/META-INF/resources/page_editor/app/components/ViewportSizeSelector',
	() => () => null
);

const renderComponent = () => {
	const container = document.createElement('div');

	container.id = config.toolbarId;

	document.body.appendChild(container);

	return render(
		<StoreMother.Component getState={() => ({network: {status: null}})}>
			<Toolbar />
		</StoreMother.Component>
	);
};

describe('Toolbar', () => {
	afterEach(() => {
		config.cmsBackURL = null;

		document.getElementById(config.toolbarId)?.remove();

		window.history.replaceState({}, '', '/');
	});

	it('renders the back link with the CMS back URL', () => {
		config.cmsBackURL = '/web/cms/contents';

		renderComponent();

		expect(screen.getByRole('link', {name: 'back'})).toHaveAttribute(
			'href',
			'/web/cms/contents'
		);
	});

	it('does not render the back link with the backURL parameter of the page', () => {
		window.history.replaceState(
			{},
			'',
			'/?backURL=' + encodeURIComponent('/web/cms/contents')
		);

		renderComponent();

		expect(
			screen.queryByRole('link', {name: 'back'})
		).not.toBeInTheDocument();
	});
});
