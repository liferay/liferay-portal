/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export default function propsTransformer({items, ...props}: {items: any}) {
	return {
		...props,
		items: items.map((item: any) => ({
			...item,
			onClick() {
				if (item.data?.action === 'delete') {

					// @ts-ignore

					submitForm(

						// @ts-ignore

						document.hrefFm,
						item.data?.deleteConfigActionURL
					);
				}
			},
		})),
	};
}
