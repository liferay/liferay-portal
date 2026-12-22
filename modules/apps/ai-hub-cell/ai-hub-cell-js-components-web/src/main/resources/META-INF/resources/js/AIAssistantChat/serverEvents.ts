/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {EventSource} from 'eventsource';

import {COMMIT_EVENT} from '../Categorization/events';

export const CONTENT_CHANGED_EVENT = 'cms:aiAssistant:contentChanged';

const CONTENT_CHANGED_DELAY = 2000;

const SERVER_EVENT_NAMES = ['Content Created', 'Content Updated'];

const VALUES_CONFIRMED_SERVER_EVENT_NAME = 'Values Confirmed';

export function fireContentChanged(data?: string) {
	setTimeout(() => {
		Liferay.fire(CONTENT_CHANGED_EVENT, {data});
	}, CONTENT_CHANGED_DELAY);
}

function fireValuesConfirmed(data: string) {
	try {
		const {agentDefinitionExternalReferenceCodes = [], data: valuesData} =
			JSON.parse(data);

		const {spaceId, values = []} = JSON.parse(valuesData);

		if (!agentDefinitionExternalReferenceCodes.length || !values.length) {
			return;
		}

		Liferay.fire(COMMIT_EVENT, {
			agent: agentDefinitionExternalReferenceCodes[0],
			scopeId: spaceId,
			suggestions: values,
		});
	}
	catch (error) {
		console.error(error);
	}
}

export function subscribeToServerEvents(eventSource: EventSource): () => void {
	const unsubscribes = SERVER_EVENT_NAMES.map((serverEventName) => {
		const listener = (event: MessageEvent) =>
			fireContentChanged(event.data);

		eventSource.addEventListener(serverEventName, listener);

		return () => eventSource.removeEventListener(serverEventName, listener);
	});

	const valuesConfirmedListener = (event: MessageEvent) =>
		fireValuesConfirmed(event.data);

	eventSource.addEventListener(
		VALUES_CONFIRMED_SERVER_EVENT_NAME,
		valuesConfirmedListener
	);

	unsubscribes.push(() =>
		eventSource.removeEventListener(
			VALUES_CONFIRMED_SERVER_EVENT_NAME,
			valuesConfirmedListener
		)
	);

	return () => unsubscribes.forEach((unsubscribe) => unsubscribe());
}
