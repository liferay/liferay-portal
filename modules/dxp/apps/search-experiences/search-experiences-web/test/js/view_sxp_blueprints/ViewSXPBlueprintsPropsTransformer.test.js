/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import propsTransformer from '../../../src/main/resources/META-INF/resources/sxp_blueprint_admin/js/view_sxp_blueprints/ViewSXPBlueprintsPropsTransformer';

function getVisibleActionIds(item) {
	const {itemsActions} = propsTransformer({
		itemsActions: [
			{data: {id: 'disableAsACollectionProvider'}},
			{data: {id: 'enableAsACollectionProvider'}},
		],
	});

	return itemsActions
		.filter((action) => action.isVisible(item))
		.map((action) => action.data.id);
}

describe('ViewSXPBlueprintsPropsTransformer', () => {
	it('offers to enable a blueprint whose configuration has no general configuration', () => {
		expect(
			getVisibleActionIds({
				configuration: {
					sortConfiguration: {
						sorts: [{title_sortable: 'asc'}],
					},
				},
			})
		).toEqual(['enableAsACollectionProvider']);
	});

	it('offers to disable a blueprint that is a collection provider', () => {
		expect(
			getVisibleActionIds({
				configuration: {
					generalConfiguration: {collectionProvider: true},
				},
			})
		).toEqual(['disableAsACollectionProvider']);
	});
});
