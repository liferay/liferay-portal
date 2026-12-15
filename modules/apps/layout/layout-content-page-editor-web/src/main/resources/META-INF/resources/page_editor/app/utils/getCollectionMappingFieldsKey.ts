/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import getMappingFieldsKey from './getMappingFieldsKey';

export default function getCollectionMappingFieldsKey(collection: {
	classNameId?: string;
	classPK?: string;
	fieldName?: string;
	key?: string;
}): string | undefined {
	if (collection.classNameId) {
		return getMappingFieldsKey(collection);
	}

	if (collection.fieldName) {
		return `${collection.key}-${collection.fieldName}`;
	}

	return collection.key;
}
