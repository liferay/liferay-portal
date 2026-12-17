/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	getBulkActionTaskFailureMessage,
	getBulkActionTaskMessage,
} from '../../../../../src/main/resources/META-INF/resources/js/main_view/bulk_actions_monitor/util/notifications';

jest.mock('frontend-js-web', () => ({
	sub: (key: string, args: Array<number | string>) =>
		[key, ...args].join(' '),
}));

describe('getBulkActionTaskFailureMessage', () => {
	it('returns the structure message for a copy blocked by structure scope', () => {
		expect(
			getBulkActionTaskFailureMessage(
				'CopyObjectBulkSelectionAction',
				JSON.stringify([
					{
						id: 'structureNotInDestinationSpace',
						type: 'simpleError',
					},
				])
			)
		).toBe(
			'some-items-could-not-be-copied.-please-ensure-their-structures-exist-in-the-destination-space'
		);
	});

	it('returns null for an unmapped action', () => {
		expect(
			getBulkActionTaskFailureMessage(
				'DeleteObjectBulkSelectionAction',
				JSON.stringify([
					{
						id: 'structureNotInDestinationSpace',
						type: 'simpleError',
					},
				])
			)
		).toBeNull();
	});

	it('returns null when there is no task result', () => {
		expect(
			getBulkActionTaskFailureMessage('MoveObjectBulkSelectionAction', '')
		).toBeNull();
	});

	it('reads the error id from the task result JSON', () => {
		expect(
			getBulkActionTaskFailureMessage(
				'MoveObjectBulkSelectionAction',
				JSON.stringify([
					{
						id: 'structureNotInDestinationSpace',
						type: 'simpleError',
					},
				])
			)
		).toBe(
			'some-items-could-not-be-moved.-please-ensure-their-structures-exist-in-the-destination-space'
		);
	});

	it('returns the first mapped error when several failures are listed', () => {
		expect(
			getBulkActionTaskFailureMessage(
				'MoveObjectBulkSelectionAction',
				JSON.stringify([
					{id: 'someOtherFailure', type: 'simpleError'},
					{
						id: 'structureNotInDestinationSpace',
						type: 'simpleError',
					},
				])
			)
		).toBe(
			'some-items-could-not-be-moved.-please-ensure-their-structures-exist-in-the-destination-space'
		);
	});

	it('returns null when no listed error is mapped', () => {
		expect(
			getBulkActionTaskFailureMessage(
				'MoveObjectBulkSelectionAction',
				JSON.stringify([{id: 'someOtherFailure', type: 'simpleError'}])
			)
		).toBeNull();
	});
});

describe('getBulkActionTaskMessage', () => {
	it('says all when every item is selected', () => {
		expect(
			getBulkActionTaskMessage(
				'DeleteObjectBulkSelectionAction',
				'info',
				{excludedKeyValues: [], selectAll: true, selectedItemsCount: 22}
			)
		).toBe('delete-action-started-for-all-assets');
	});

	it('says how many items are left when some are unchecked after Select All', () => {
		expect(
			getBulkActionTaskMessage(
				'DeleteObjectBulkSelectionAction',
				'info',
				{
					excludedKeyValues: [1],
					selectAll: true,
					selectedItemsCount: 21,
				}
			)
		).toBe('delete-action-started-for-x-assets <strong>21</strong>');
	});
});
