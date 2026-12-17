/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayIcon from '@clayui/icon';
import {PopoverTooltip} from '@liferay/layout-js-components-web';
import {useId} from 'frontend-js-components-web';
import React from 'react';

export default function ImageDescriptionLabel({
	htmlFor,
	showLabel = true,
}: {
	htmlFor: string;
	showLabel?: boolean;
}) {
	const tooltipId = useId();

	return (
		<label className={showLabel ? undefined : 'sr-only'} htmlFor={htmlFor}>
			<span>{Liferay.Language.get('image-description')}</span>

			{showLabel && (
				<PopoverTooltip
					content={Liferay.Language.get(
						'this-value-is-used-for-alt-text'
					)}
					header={Liferay.Language.get('image-description')}
					id={tooltipId}
					trigger={
						<ClayIcon
							aria-label={Liferay.Language.get('show-more')}
							className="ml-2"
							symbol="question-circle-full"
						/>
					}
				/>
			)}
		</label>
	);
}
