/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {LocationMap as ObjectLocationMap} from '@liferay/object-js-components-web';
import classNames from 'classnames';
import React from 'react';

import './LocationMap.scss';

type Props = React.ComponentProps<typeof ObjectLocationMap> & {
	displayAddress: boolean;
	editMode: boolean;
};

export function LocationMap({displayAddress, editMode, ...props}: Props) {
	return (
		<div className="d-flex flex-column h-100 location-map">
			<div
				className={classNames(
					'd-flex flex-column flex-grow-1 location-map-container',
					{
						'location-map-container--inert': editMode,
					}
				)}
			>
				<ObjectLocationMap {...props} />
			</div>

			{displayAddress && props.value.address && (
				<p className="mb-0 mt-2 text-secondary">
					{props.value.address}
				</p>
			)}
		</div>
	);
}
