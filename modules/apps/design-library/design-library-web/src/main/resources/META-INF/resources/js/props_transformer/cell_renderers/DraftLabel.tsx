/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLabel from '@clayui/label';
import React from 'react';

export default function DraftLabel({id}: {id?: string}) {
	return (
		<ClayLabel
			className="c-ml-2 flex-shrink-0"
			displayType="secondary"
			id={id}
		>
			{Liferay.Language.get('draft')}
		</ClayLabel>
	);
}
