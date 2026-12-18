/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {PermissionsSource} from '../../../../src/main/resources/META-INF/resources/js/main_view/permissions/PermissionsPageConfig';
import savePermissionsSource from '../../../../src/main/resources/META-INF/resources/js/main_view/permissions/savePermissionsSource';

function getSource(save: PermissionsSource['save']): PermissionsSource {
	return {errorMessage: 'error', load: jest.fn(), save: jest.fn(save)};
}

describe('savePermissionsSource', () => {
	it('saves and returns only the given sections', async () => {
		const source = getSource(async (changes) => ({
			...changes,
			L_FILES: {User: ['VIEW']},
		}));

		expect(
			await savePermissionsSource({
				draftPermissions: {
					L_CONTENTS: {User: ['UPDATE', 'VIEW']},
					L_FILES: {User: ['DELETE']},
				},
				sections: [{actions: [], key: 'L_CONTENTS', label: 'Contents'}],
				source,
			})
		).toEqual({L_CONTENTS: {User: ['UPDATE', 'VIEW']}});

		expect(source.save).toHaveBeenCalledWith({
			L_CONTENTS: {User: ['UPDATE', 'VIEW']},
		});
	});

	it('returns null when the source fails to save', async () => {
		const source = getSource(async () => {
			throw new Error('error');
		});

		expect(
			await savePermissionsSource({
				draftPermissions: {L_CONTENTS: {User: ['VIEW']}},
				sections: [{actions: [], key: 'L_CONTENTS', label: 'Contents'}],
				source,
			})
		).toBeNull();
	});
});
