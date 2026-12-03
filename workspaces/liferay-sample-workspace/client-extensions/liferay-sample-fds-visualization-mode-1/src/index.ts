/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import css from './styles/index.css';

import type {
	FDSVisualizationMode,
	FDSVisualizationModeArgs,
	FDSVisualizationModeItem,
} from '@liferay/js-api/data-set';

const STYLE_ELEMENT_ID = 'liferay-sample-fds-timeline-style';

function addStyle() {
	if (document.getElementById(STYLE_ELEMENT_ID)) {
		return;
	}

	const style = document.createElement('style');

	style.id = STYLE_ELEMENT_ID;
	style.textContent = css;

	document.head.append(style);
}

function createEntry(
	dateTimeFormat: Intl.DateTimeFormat,
	item: FDSVisualizationModeItem,
	{getItemValue, selection}: FDSVisualizationModeArgs
) {
	const entry = document.createElement('li');

	entry.className = 'liferay-sample-fds-timeline-entry';

	const dates = document.createElement('div');

	dates.className = 'liferay-sample-fds-timeline-date small text-secondary';

	// The names are the sections of client-extension.yaml. The labels are only
	// for the dates drawn here, not the ones the Data Set Manager shows.

	[
		['Created', 'createdDate'],
		['Modified', 'modifiedDate'],
	].forEach(([label, name]) => {
		const dateValue = getItemValue(item, name);

		const date = typeof dateValue === 'string' ? new Date(dateValue) : null;

		if (!date || isNaN(date.getTime())) {
			return;
		}

		const time = document.createElement('time');

		time.className = 'd-block';
		time.dateTime = date.toISOString();
		time.textContent = `${label}: ${dateTimeFormat.format(date)}`;

		dates.append(time);
	});

	if (dates.childElementCount) {
		entry.append(dates);
	}

	const title = document.createElement(selection ? 'label' : 'div');

	title.className = 'd-flex font-weight-semi-bold mb-1';

	if (selection) {
		const checkbox = document.createElement('input');

		checkbox.checked = selection.isSelected(item);
		checkbox.className = 'mr-2';
		checkbox.type = 'checkbox';

		checkbox.addEventListener('change', () => selection.toggleItem(item));

		title.append(checkbox);
	}

	title.append(String(getItemValue(item, 'title') ?? ''));

	entry.append(title);

	const descriptionValue = getItemValue(item, 'description');

	if (descriptionValue) {
		const description = document.createElement('p');

		description.className = 'mb-0 text-secondary';
		description.textContent = String(descriptionValue);

		entry.append(description);
	}

	return entry;
}

const fdsVisualizationMode: FDSVisualizationMode = (container, {locale}) => {

	// Items are created within the same second, so show the milliseconds.

	const dateTimeFormat = new Intl.DateTimeFormat(locale, {
		day: 'numeric',
		fractionalSecondDigits: 3,
		hour: 'numeric',
		minute: 'numeric',
		month: 'short',
		second: 'numeric',
		year: 'numeric',
	});

	addStyle();

	const timeline = document.createElement('ol');

	timeline.ariaLabel = 'Timeline';
	timeline.className = 'liferay-sample-fds-timeline';

	container.append(timeline);

	// The data set hides its pagination and gives this visualization mode only
	// the first page. The pages loaded after it are kept here and drawn after
	// the data set's items every time update() is called, for example when an
	// item is selected. The next page loads when the sentinel, always the last
	// entry, scrolls into view.

	const loadedItems: Array<FDSVisualizationModeItem> = [];

	let args: FDSVisualizationModeArgs | undefined;
	let failed = false;
	let loading = false;
	let nextPage = 2;
	let pagesLeft = true;

	const sentinel = document.createElement('li');

	sentinel.ariaHidden = 'true';
	sentinel.className = 'liferay-sample-fds-timeline-sentinel';

	let observer: IntersectionObserver | undefined;

	const render = (nextArgs: FDSVisualizationModeArgs) => {
		args = nextArgs;

		const items = [...nextArgs.items, ...loadedItems];

		timeline.replaceChildren(
			...items.map((item) => createEntry(dateTimeFormat, item, nextArgs))
		);

		if (pagesLeft && items.length < nextArgs.total) {
			timeline.append(sentinel);
		}

		// Observing again reports the sentinel even if it never left the view,
		// which a page that does not fill the viewport needs.

		observer?.unobserve(sentinel);
		observer?.observe(sentinel);
	};

	const loadNextPage = () => {
		if (!args || loading || failed || !pagesLeft) {
			return;
		}

		loading = true;

		const {getItemKey, items} = args;

		args.loadPage(nextPage)
			.then((page) => {
				if (page.stale) {
					return;
				}

				const keys = new Set(
					[...items, ...loadedItems].map((item) => getItemKey(item))
				);

				loadedItems.push(
					...page.items.filter((item) => !keys.has(getItemKey(item)))
				);

				nextPage = page.page + 1;
				pagesLeft = !!page.items.length && page.page < page.lastPage;
			})
			.catch(() => {
				failed = true;

				sentinel.textContent = 'Could not load more items';
			})
			.finally(() => {
				loading = false;

				if (observer && args) {
					render(args);
				}
			});
	};

	observer = new IntersectionObserver((entries) => {
		if (entries.some((entry) => entry.isIntersecting)) {
			loadNextPage();
		}
	});

	return {
		destroy: () => {
			observer?.disconnect();
			observer = undefined;
		},
		update: render,
	};
};

export default fdsVisualizationMode;
