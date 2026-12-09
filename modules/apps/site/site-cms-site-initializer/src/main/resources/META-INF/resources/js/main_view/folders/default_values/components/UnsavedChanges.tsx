/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {sub} from 'frontend-js-web';
import React from 'react';

import {UnsavedChange} from '../types/EditFolder';

function getFieldLabel(field: string) {
	if (field === 'description') {
		return Liferay.Language.get('description');
	}
	else if (field === 'name') {
		return Liferay.Language.get('name');
	}
	else if (field === 'title') {
		return Liferay.Language.get('title');
	}

	return field;
}

function getMessage(type: UnsavedChange['type']) {
	if (type === 'added') {
		return Liferay.Language.get('x-colon-added');
	}
	else if (type === 'removed') {
		return Liferay.Language.get('x-colon-removed');
	}

	return Liferay.Language.get('x-colon-value-changed');
}

export default function UnsavedChanges({
	unsavedChanges,
}: {
	unsavedChanges: UnsavedChange[];
}) {
	return (
		<section className="bg-white border c-p-3 rounded-lg">
			<h2 className="font-weight-semi-bold mb-1 text-1 text-secondary text-uppercase">
				{Liferay.Language.get('unsaved-changes')}
			</h2>

			<div aria-atomic="false" role="status">
				{unsavedChanges.length ? (
					<ul className="c-pl-3 mb-0 text-2 text-dark">
						{unsavedChanges.map(
							({field, key, label, navigation, type}) => (
								<li
									key={`${navigation}#${key ?? field}#${type}`}
								>
									{sub(
										getMessage(type),
										label ?? getFieldLabel(field)
									)}
								</li>
							)
						)}
					</ul>
				) : (
					<p className="mb-0 text-2 text-dark">
						{Liferay.Language.get('nothing-changed-yet')}
					</p>
				)}
			</div>
		</section>
	);
}
