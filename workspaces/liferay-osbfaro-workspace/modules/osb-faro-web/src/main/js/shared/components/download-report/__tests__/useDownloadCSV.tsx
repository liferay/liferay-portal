import React from 'react';
import {CSVType, useDownloadCSV} from '../utils';
import {RangeKeyTimeRanges} from 'shared/util/constants';
import {renderHook} from '@testing-library/react';
import {WorkspacePage} from 'test/mock-page-context';

const renderDownloadCSV = (
	options: Parameters<typeof useDownloadCSV>[0],
	params: {[name: string]: string} = {}
) =>
	renderHook(() => useDownloadCSV(options), {
		wrapper: ({children}: {children?: React.ReactNode}) => (
			<WorkspacePage
				channelId="123"
				groupId="456"
				params={{title: 'my asset title', ...params}}
			>
				{children}
			</WorkspacePage>
		),
	});

describe('useDownloadCSV', () => {
	it('should return the correct URL for default parameters', () => {
		const {result} = renderDownloadCSV({type: CSVType.Individual});

		const url = result.current({
			rangeEnd: '',
			rangeKey: RangeKeyTimeRanges.Last30Days,
			rangeStart: '',
		});

		expect(url).toBe(
			'/o/faro/main/456/reports/export/csv/individual?channelId=123&rangeKey=30&assetTitle=my%20asset%20title'
		);
	});

	it('should include custom date range in the URL', () => {
		const {result} = renderDownloadCSV({type: CSVType.Individual});

		const url = result.current({
			rangeEnd: '2024-01-31',
			rangeKey: RangeKeyTimeRanges.CustomRange,
			rangeStart: '2024-01-01',
		});
		expect(url).toContain('&rangeKey=CUSTOM');
		expect(url).toContain('&fromDate=2024-01-01');
		expect(url).toContain('&toDate=2024-01-31');
	});

	it('should include optional parameters when provided', () => {
		const {result} = renderDownloadCSV({
			assetId: '12345',
			assetType: 'blog',
			individualId: '67890',
			segmentId: 'segment123',
			type: CSVType.Individual,
		});

		const url = result.current({
			rangeEnd: '',
			rangeKey: RangeKeyTimeRanges.Last30Days,
			rangeStart: '',
		});

		expect(url).toBe(
			'/o/faro/main/456/reports/export/csv/individual?channelId=123&rangeKey=30&assetId=12345&assetTitle=my%20asset%20title&assetType=blog&individualId=67890&segmentId=segment123'
		);
	});

	it('should include the fixed filter and objectType when provided', () => {
		const {result} = renderDownloadCSV({
			filter: "(assetType eq 'blog')",
			objectType: 'ObjectType1',
			type: CSVType.Asset,
		});

		const url = result.current({
			rangeEnd: '',
			rangeKey: RangeKeyTimeRanges.Last30Days,
			rangeStart: '',
		});

		expect(url).toContain(
			`filter=${encodeURIComponent("(assetType eq 'blog')")}`
		);
		expect(url).toContain('objectType=ObjectType1');
	});

	it('should override the fixed filter and query when overrides are provided', () => {
		const {result} = renderDownloadCSV({
			filter: "(assetType eq 'blog')",
			type: CSVType.Asset,
		});

		const url = result.current(
			{
				rangeEnd: '',
				rangeKey: RangeKeyTimeRanges.Last30Days,
				rangeStart: '',
			},
			{filter: "(assetType eq 'webContent')", query: 'liferay'}
		);

		expect(url).toContain(
			`filter=${encodeURIComponent("(assetType eq 'webContent')")}`
		);
		expect(url).toContain('query=liferay');
	});

	it('should fall back to the fixed filter when no override filter is provided', () => {
		const {result} = renderDownloadCSV({
			filter: "(assetType eq 'blog')",
			type: CSVType.Asset,
		});

		const url = result.current({
			rangeEnd: '',
			rangeKey: RangeKeyTimeRanges.Last30Days,
			rangeStart: '',
		});

		expect(url).toContain(
			`filter=${encodeURIComponent("(assetType eq 'blog')")}`
		);
	});

	it('should encode the asset title and the query', () => {
		const {result} = renderDownloadCSV(
			{type: CSVType.Individual},
			{query: 'a&b', title: 'TOP | DSトーク！ | A&B #1'}
		);

		const url = result.current({
			rangeEnd: '',
			rangeKey: RangeKeyTimeRanges.Last30Days,
			rangeStart: '',
		});

		const searchParams = new URL(url, 'http://localhost').searchParams;

		expect(searchParams.get('assetTitle')).toBe(
			'TOP | DSトーク！ | A&B #1'
		);
		expect(searchParams.get('query')).toBe('a&b');
		expect(url).not.toContain('|');
	});

	it('should include order by fields if field and sortOrder are present', () => {
		const {result} = renderDownloadCSV(
			{type: CSVType.Individual},
			{field: 'name', page: '1', sortOrder: 'DESC'}
		);

		const url = result.current({
			rangeEnd: '',
			rangeKey: RangeKeyTimeRanges.Last30Days,
			rangeStart: '',
		});

		expect(url).toBe(
			'/o/faro/main/456/reports/export/csv/individual?channelId=123&rangeKey=30&assetTitle=my%20asset%20title&orderByFields=%5B%7B%22fieldName%22%3A%22givenName%22%2C%22orderBy%22%3A%22desc%22%2C%22system%22%3Afalse%7D%2C%7B%22fieldName%22%3A%22familyName%22%2C%22orderBy%22%3A%22desc%22%2C%22system%22%3Afalse%7D%5D'
		);
	});
});
