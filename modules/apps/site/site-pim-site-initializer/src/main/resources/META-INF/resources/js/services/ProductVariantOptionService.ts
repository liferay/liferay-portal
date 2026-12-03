/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fetch} from 'frontend-js-web';

export type ProductVariantOption = {
	label: string;
	name: string;
	productVariantOptionValues: {key: string; label: string}[];
	value?: string;
};

export function getProductVariantOptionsAPIURL({
	className,
	externalReferenceCode,
	scopeKey,
}: {
	className: string;
	externalReferenceCode: string;
	scopeKey: string;
}): string {
	return `/o/headless-pim/v1.0/scopes/${scopeKey}/product-variant-options?className=${encodeURIComponent(
		className
	)}&externalReferenceCode=${encodeURIComponent(externalReferenceCode)}`;
}

export function getProductVariantOptionsCount(
	productVariantOptionsAPIURL: string
): Promise<number> {
	return fetch(`${productVariantOptionsAPIURL}&pageSize=1`)
		.then((response) => response.json())
		.then((page) => page?.totalCount || 0);
}
