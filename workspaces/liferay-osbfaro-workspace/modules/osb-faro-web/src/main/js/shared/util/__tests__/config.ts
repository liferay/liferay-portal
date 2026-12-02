import * as data from 'test/data';
import fs from 'fs';
import path from 'path';
import {PAGE_URLS} from 'test/mock-page-context';
import {
	OrderByDirections,
	RangeKeyTimeRanges,
	UserRoleNames,
} from 'shared/util/constants';
import {buildConfig} from '../config';

const SOURCE_DIR = path.resolve(__dirname, '../../..');

const SOURCE_FILES = fs
	.readdirSync(SOURCE_DIR, {recursive: true})
	.map(String)
	.filter(
		(file) => /\.(js|jsx|ts|tsx)$/.test(file) && !file.includes('__tests__')
	);

const CHANNEL = {
	createTime: 0,
	groupIdCount: 0,
	id: '321',
	name: 'Test Property',
	permissionType: 0,
	tokenAuth: false,
};

describe('buildConfig', () => {
	it.each([
		['/segments', 'segmentsURL'],
		['/edit-segment', 'editSegmentURL'],
		['/data-source-onboarding', 'dataSourceOnboardingURL'],
	])('exposes the URL of the %s page as config.%s', (friendlyURL, key) => {
		const config = buildConfig({
			pageURLs: {[friendlyURL]: `/web/my-workspace${friendlyURL}`},
		});

		expect(config[key as `${string}URL`]).toBe(
			`/web/my-workspace${friendlyURL}`
		);
	});

	it('links only to pages that the site initializers create', () => {
		const configKeys = Object.keys(buildConfig({pageURLs: PAGE_URLS}));

		const unknownKeys = SOURCE_FILES.flatMap((file) =>
			Array.from(
				fs
					.readFileSync(path.join(SOURCE_DIR, file), 'utf8')
					.matchAll(/\b(?:config|pageConfig)\.([a-zA-Z]+URL)\b/g),
				([, key]) => key
			)
				.filter(
					(key) => key !== 'uploadURL' && !configKeys.includes(key)
				)
				.map((key) => `${file}: ${key}`)
		);

		expect(unknownKeys).toEqual([]);
	});

	it('reports a page URL that the renderer does not pass', () => {
		const consoleError = jest
			.spyOn(console, 'error')
			.mockImplementation(() => {});

		const config = buildConfig({
			pageURLs: {'/segments': '/web/my-workspace/segments'},
		});

		expect(config.segmentsURL).toBe('/web/my-workspace/segments');
		expect(consoleError).not.toHaveBeenCalled();

		expect(config.segmentURL).toBeUndefined();
		expect(config.segmentURL).toBeUndefined();

		expect(consoleError).toHaveBeenCalledTimes(1);
		expect(consoleError.mock.calls[0][0]).toContain(
			'Unable to find the page for config.segmentURL.'
		);

		consoleError.mockRestore();
	});

	it('keeps the params that have a value', () => {
		const config = buildConfig({
			params: {id: '123', query: '', tabId: undefined},
		});

		expect(config.params).toEqual({id: '123'});
	});

	it('drops the params whose value is not one of their enum values', () => {
		const config = buildConfig({
			params: {rangeKey: 'foo', sortOrder: 'foo'},
		});

		expect(config.params).toEqual({});
	});

	it('keeps the params whose value is one of their enum values', () => {
		const config = buildConfig({
			params: {
				rangeKey: RangeKeyTimeRanges.Last7Days,
				sortOrder: OrderByDirections.Ascending,
			},
		});

		expect(config.params).toEqual({rangeKey: '7', sortOrder: 'ASC'});
	});

	it('keeps the values that the renderer passes', () => {
		const config = buildConfig({
			channelId: '321',
			channels: [CHANNEL],
			currentUser: data.mockUser(23, {roleName: UserRoleNames.Owner}),
			friendlyURL: '/segment',
			groupId: '23',
			ldpEnabled: true,
			navigationItems: [{label: 'Overview'}],
			signOutURL: '/c/portal/logout',
		});

		expect(config.channelId).toBe('321');
		expect(config.channels).toEqual([CHANNEL]);
		expect(config.currentUser.id).toBe(23);
		expect(config.currentUser.isOwner()).toBe(true);
		expect(config.friendlyURL).toBe('/segment');
		expect(config.groupId).toBe('23');
		expect(config.ldpEnabled).toBe(true);
		expect(config.navigationItems).toEqual([{label: 'Overview'}]);
		expect(config.signOutURL).toBe('/c/portal/logout');
	});

	it('defaults the values that the renderer does not pass', () => {
		const config = buildConfig({});

		expect(config.channelId).toBe('');
		expect(config.channels).toBeNull();
		expect(config.currentUser.id).toBeNull();
		expect(config.friendlyURL).toBe('');
		expect(config.groupId).toBe('');
		expect(config.ldpEnabled).toBe(false);
		expect(config.navigationItems).toBeNull();
		expect(config.params).toEqual({});
		expect(config.signOutURL).toBe('');
	});

	it('freezes the config and its params', () => {
		const config = buildConfig({params: {id: '123'}});

		expect(Object.isFrozen(config)).toBe(true);
		expect(Object.isFrozen(config.params)).toBe(true);
	});
});
