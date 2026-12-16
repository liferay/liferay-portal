/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useLayoutEffect, useState} from 'react';

import type {CollectionState} from '../collection/types';

type Item = Record<string, any> | string;

function findStoredKey(has: (key: React.Key) => boolean, key?: React.Key) {
	if (key === undefined) {
		return undefined;
	}

	if (has(key)) {
		return key;
	}

	return has(String(key)) ? String(key) : undefined;
}

function getActiveTabStopKey({
	isActive,
	isExpanded,
	items,
}: {
	isActive: (item: Item) => boolean;
	isExpanded: (item: Item) => boolean;
	items: Array<Item>;
}): React.Key | undefined {
	for (const item of items) {
		if (isActive(item)) {
			return getItemKey(item);
		}

		const key = getActiveTabStopKey({
			isActive,
			isExpanded,
			items: getChildren(item),
		});

		if (key !== undefined) {
			return isExpanded(item) ? key : getItemKey(item);
		}
	}

	return undefined;
}

function getChildren(item: Item): Array<Item> {
	if (isObjectItem(item) && Array.isArray(item['items'])) {
		return item['items'];
	}

	return [];
}

function getItemKey(item: Item): React.Key | undefined {
	if (isObjectItem(item)) {
		return item['_key'] ?? item['id'];
	}

	return item;
}

function isObjectItem(item: Item): item is Record<string, any> {
	return typeof item !== 'string';
}

export function useTabStopKey({
	active,
	collection,
	expandedKeys,
	hasDepthActive,
	items,
}: {
	active?: React.Key;
	collection: CollectionState;
	expandedKeys: Set<React.Key>;
	hasDepthActive: boolean;
	items?: Array<Item>;
}) {
	const isActive = (item: Item) => {
		if (active !== undefined) {
			const key = getItemKey(item);

			return key !== undefined && String(key) === String(active);
		}

		return hasDepthActive && isObjectItem(item) && !!item['active'];
	};

	const isExpanded = (item: Item) => {
		if (
			isObjectItem(item) &&
			typeof item['initialExpanded'] === 'boolean'
		) {
			return item['initialExpanded'];
		}

		return (
			findStoredKey((key) => expandedKeys.has(key), getItemKey(item)) !==
			undefined
		);
	};

	const activeKey = items
		? getActiveTabStopKey({isActive, isExpanded, items})
		: active;

	const firstKey =
		items
			?.map((item) => findStoredKey(collection.hasItem, getItemKey(item)))
			.find((key) => key !== undefined) ?? collection.getFirstItem().key;

	const registeredActiveKey = findStoredKey(collection.hasItem, activeKey);

	const [nestedActiveKey, setNestedActiveKey] = useState<React.Key>();

	useLayoutEffect(function recheckOnceNestedItemsRegister() {
		if (registeredActiveKey !== undefined) {
			return;
		}

		const key = findStoredKey(collection.hasItem, activeKey);

		if (key !== nestedActiveKey) {
			setNestedActiveKey(key);
		}
	});

	return registeredActiveKey ?? nestedActiveKey ?? firstKey;
}
