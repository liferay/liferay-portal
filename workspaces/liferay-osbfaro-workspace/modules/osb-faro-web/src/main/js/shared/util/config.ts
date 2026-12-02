import type {Channel} from 'shared/components/channels-menu';
import User from 'shared/util/records/User';
import {OrderByDirections, RangeKeyTimeRanges} from 'shared/util/constants';
import {camelCase} from 'lodash';
import {fromJS} from 'immutable';

// Params that only accept the values of an enum. Any other value, from an
// edited or outdated URL, would reach the server as is, so it is dropped and
// the screen uses its default.

const ENUM_PARAMS: {[name: string]: {[key: string]: string}} = {
	rangeKey: RangeKeyTimeRanges,
	sortOrder: OrderByDirections,
};

function isValidParam(name: string, value: string) {
	const values = ENUM_PARAMS[name];

	return !values || Object.values(values).includes(value);
}

export interface INavigationItem {
	active?: boolean;
	data?: {[key: string]: boolean | string};
	deprecated?: boolean;
	href?: string;
	icon?: string;
	label: string;
	navigationItems?: INavigationItem[];
}

export interface IDismissedAlerts {
	maintenanceDate?: string | null;
	unassignedSegments?: boolean;
}

export interface IBackendConfig {
	channelId?: string;
	channels?: Channel[] | null;
	currentUser?: {[key: string]: unknown} | null;
	dismissedAlerts?: IDismissedAlerts | null;
	friendlyURL?: string;
	groupId?: string;
	ldpEnabled?: boolean;
	navigationItems?: INavigationItem[] | null;
	pageURLs?: {[friendlyURL: string]: string};
	params?: {[name: string]: string | undefined} | null;
	signOutURL?: string;
}

export type Config = {
	readonly [key: `${string}URL`]: string;
} & {
	readonly channelId: string;
	readonly channels: Channel[] | null;
	readonly currentUser: User;
	readonly dismissedAlerts: {
		readonly maintenanceDate: string;
		readonly unassignedSegments: boolean;
	};
	readonly friendlyURL: string;
	readonly groupId: string;
	readonly ldpEnabled: boolean;
	readonly navigationItems: INavigationItem[] | null;
	readonly params: Readonly<{[name: string]: string}>;
	readonly signOutURL: string;
};

export function buildConfig({
	channelId = '',
	channels,
	currentUser,
	dismissedAlerts,
	friendlyURL = '',
	groupId = '',
	ldpEnabled = false,
	navigationItems,
	pageURLs = {},
	params,
	signOutURL = '',
}: IBackendConfig): Config {
	const pageParams: {[name: string]: string} = {};

	for (const [name, value] of Object.entries(params ?? {})) {
		if (value && isValidParam(name, value)) {
			pageParams[name] = value;
		}
	}

	const urls: {[key: string]: string} = {};

	for (const [pageFriendlyURL, url] of Object.entries(pageURLs)) {
		urls[`${camelCase(pageFriendlyURL)}URL`] = url;
	}

	const config = Object.freeze({
		...urls,
		channelId,
		channels: channels ?? null,
		currentUser: new User(fromJS(currentUser ?? {})),
		dismissedAlerts: Object.freeze({
			maintenanceDate: dismissedAlerts?.maintenanceDate ?? '',
			unassignedSegments: dismissedAlerts?.unassignedSegments ?? false,
		}),
		friendlyURL,
		groupId,
		ldpEnabled,
		navigationItems: navigationItems ?? null,
		params: Object.freeze(pageParams),
		signOutURL,
	});

	// The page URLs come from the pages the server found. Reading one that is
	// not there would silently link to the current page, so report it.

	const reportedKeys = new Set<string>();

	return new Proxy(config, {
		get(target, key, receiver) {
			if (
				typeof key === 'string' &&
				key.endsWith('URL') &&
				!(key in target) &&
				!reportedKeys.has(key)
			) {
				reportedKeys.add(key);

				// eslint-disable-next-line no-console
				console.error(
					`Unable to find the page for config.${key}. Its links point to the current page.`
				);
			}

			return Reflect.get(target, key, receiver);
		},
	}) as Config;
}
