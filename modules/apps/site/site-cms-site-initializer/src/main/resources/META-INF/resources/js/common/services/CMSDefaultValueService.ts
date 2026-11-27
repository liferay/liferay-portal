/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ApiHelper from './ApiHelper';

const BASE_PATH = '/o/cms/default-values';

type CMSDefaultValueObjectEntryDTO = {
	classExternalReferenceCode: string;
	className: string;
	defaultValues: string;
	externalReferenceCode: string;
};

async function addOrUpdateObjectEntry({
	classExternalReferenceCode,
	className,
	defaultValues,
	externalReferenceCode,
	groupId,
}: {
	classExternalReferenceCode: string;
	className: string;
	defaultValues: unknown[];
	externalReferenceCode: string | null;
	groupId: number;
}) {
	if (externalReferenceCode) {
		return await ApiHelper.patch<CMSDefaultValueObjectEntryDTO>(
			{defaultValues: JSON.stringify(defaultValues)},
			`${BASE_PATH}/scopes/${groupId}/by-external-reference-code/${encodeURIComponent(externalReferenceCode)}`
		);
	}

	return await ApiHelper.post<CMSDefaultValueObjectEntryDTO>(
		`${BASE_PATH}/scopes/${groupId}`,
		{
			classExternalReferenceCode,
			className,
			defaultValues: JSON.stringify(defaultValues),
		}
	);
}

export default {
	addOrUpdateObjectEntry,
};
