/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {toDateModifiedRange} from '../../../../src/main/resources/META-INF/resources/revamp/js/utils/toDateModifiedRange';

const NOW = Date.parse('2026-11-12T12:00:00.000Z');

describe('toDateModifiedRange', () => {
	it('does not limit the range without a date filter', () => {
		expect(toDateModifiedRange(undefined, NOW)).toBeUndefined();
	});

	it('keeps the dates of the date range', () => {
		expect(
			toDateModifiedRange(
				{
					endDate: '2026-11-10T00:00:00.000Z',
					startDate: '2026-11-01T00:00:00.000Z',
					type: 'DateRange',
				},
				NOW
			)
		).toEqual({
			endDate: '2026-11-10T00:00:00.000Z',
			startDate: '2026-11-01T00:00:00.000Z',
		});
	});

	it('keeps a date range with a single date', () => {
		expect(
			toDateModifiedRange(
				{startDate: '2026-11-01T00:00:00.000Z', type: 'DateRange'},
				NOW
			)
		).toEqual({endDate: undefined, startDate: '2026-11-01T00:00:00.000Z'});
	});

	it('does not limit the range for a date range without dates', () => {
		expect(toDateModifiedRange({type: 'DateRange'}, NOW)).toBeUndefined();
	});

	it('starts the last hours range the given hours before now', () => {
		expect(
			toDateModifiedRange({hours: 24, type: 'LastHours'}, NOW)
		).toEqual({startDate: '2026-11-11T12:00:00.000Z'});
	});

	it('does not limit the range from the last publish date', () => {
		expect(
			toDateModifiedRange({type: 'FromLastPublishDate'}, NOW)
		).toBeUndefined();
	});
});
