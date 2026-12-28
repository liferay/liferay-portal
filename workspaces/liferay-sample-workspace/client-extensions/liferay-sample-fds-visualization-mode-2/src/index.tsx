/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React from 'react';
import {createRoot} from 'react-dom/client';

import Kanban from './components/Kanban';

import type {FDSVisualizationMode} from '@liferay/js-api/data-set';

// The data set calls this function once for each Kanban it shows, and then
// calls update() with the items every time they change. React does the
// drawing: update() only hands it the new arguments.

const fdsVisualizationMode: FDSVisualizationMode = (container) => {
	const root = createRoot(container);

	return {
		destroy: () => root.unmount(),
		update: (args) => root.render(<Kanban args={args} />),
	};
};

export default fdsVisualizationMode;
