/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import getPermissionChanges from '../../../../src/main/resources/META-INF/resources/js/main_view/permissions/getPermissionChanges';

describe('getPermissionChanges', () => {
	it('lists the actions granted and revoked for each role', () => {
		expect(
			getPermissionChanges(
				{Owner: ['VIEW'], User: ['UPDATE', 'VIEW']},
				{Guest: ['VIEW'], User: ['DELETE', 'VIEW']}
			)
		).toEqual([
			{actionId: 'VIEW', granted: false, roleName: 'Owner'},
			{actionId: 'DELETE', granted: true, roleName: 'User'},
			{actionId: 'UPDATE', granted: false, roleName: 'User'},
			{actionId: 'VIEW', granted: true, roleName: 'Guest'},
		]);
	});

	it('ignores the order of the actions', () => {
		expect(
			getPermissionChanges(
				{User: ['UPDATE', 'VIEW']},
				{User: ['VIEW', 'UPDATE']}
			)
		).toEqual([]);
	});
});
