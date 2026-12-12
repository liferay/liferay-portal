/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import css from './styles/index.css';

import type {
	FDSVisualizationMode,
	FDSVisualizationModeArgs,
	FDSVisualizationModeItem,
	FDSVisualizationModeSelection,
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
	getItemValue: FDSVisualizationModeArgs['getItemValue'],
	selection?: FDSVisualizationModeSelection,
	toggleItem?: () => void
) {
	const entry = document.createElement('li');

	entry.className = 'liferay-sample-fds-timeline-entry';

	const dates = document.createElement('div');

	dates.className = 'liferay-sample-fds-timeline-date small text-secondary';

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

		// Items are created within the same second, so show milliseconds.

		time.textContent = `${label}: ${dateTimeFormat.format(date)}.${String(
			date.getMilliseconds()
		).padStart(3, '0')}`;

		dates.append(time);
	});

	if (dates.childElementCount) {
		entry.append(dates);
	}

	let checkbox: HTMLInputElement | undefined;

	const title = document.createElement(selection ? 'label' : 'div');

	title.className = 'd-flex font-weight-semi-bold mb-1';

	if (selection) {
		checkbox = document.createElement('input');

		checkbox.className = 'mr-2';
		checkbox.type = 'checkbox';

		checkbox.addEventListener('change', () => toggleItem?.());

		title.append(checkbox);

		checkbox.checked = selection.isSelected(item);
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

	return {checkbox, entry};
}

const fdsVisualizationMode: FDSVisualizationMode = (container, {locale}) => {
	const dateTimeFormat = new Intl.DateTimeFormat(locale, {
		day: 'numeric',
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

	// The data set shows only its first page, with its own pagination hidden by
	// the view. This visualization mode keeps the pages it loads after it, and
	// loads the next one when the sentinel, always the last entry, scrolls into
	// view. Selecting an item calls update() again on this same instance, so
	// the pages kept here are drawn again with the data set's.

	const loadedItems: Array<FDSVisualizationModeItem> = [];

	let args: FDSVisualizationModeArgs | undefined;
	let destroyed = false;
	let failed = false;
	let loading = false;
	let nextPage = 2;
	let pagesLeft = true;

	const sentinel = document.createElement('li');

	sentinel.ariaHidden = 'true';
	sentinel.className = 'liferay-sample-fds-timeline-sentinel';

	const entries: Array<{
		checkbox?: HTMLInputElement;
		entry: HTMLElement;
		hasSelection: boolean;
		item: FDSVisualizationModeItem;
	}> = [];

	const getItems = () => [...(args?.items ?? []), ...loadedItems];

	let observer: IntersectionObserver | undefined;

	const draw = (nextArgs: FDSVisualizationModeArgs) => {
		args = nextArgs;

		const items = getItems();

		// The observer is made here because loading a page draws again.

		observer ??= new IntersectionObserver((entries) => {
			if (
				!args ||
				!entries.some((entry) => entry.isIntersecting) ||
				!pagesLeft ||
				loading ||
				failed
			) {
				return;
			}

			loading = true;

			args.loadPage(nextPage)
				.then((page) => {
					if (page.stale) {
						return;
					}

					const getItemKey = args?.getItemKey;

					const loadedKeys = new Set(
						getItems().map((item) => getItemKey?.(item))
					);

					loadedItems.push(
						...page.items.filter(
							(item) => !loadedKeys.has(getItemKey?.(item))
						)
					);

					nextPage = page.page + 1;
					pagesLeft =
						!!page.items.length && page.page < page.lastPage;
				})
				.catch(() => {
					failed = true;

					sentinel.textContent = 'Could not load more items';
				})
				.finally(() => {
					loading = false;

					if (args && !destroyed) {
						draw(args);
					}
				});
		});

		// Entries are kept by position, which is stable within an instance
		// because a reload creates a new one, so a page that loads adds only
		// its own entries. An entry is made again only when its item or the
		// presence of a selection changes; a selection change only toggles
		// the checkboxes.

		items.forEach((item, index) => {
			const current = entries[index];

			if (
				current &&
				current.item === item &&
				current.hasSelection === !!nextArgs.selection
			) {
				if (current.checkbox && nextArgs.selection) {
					current.checkbox.checked =
						nextArgs.selection.isSelected(item);
				}

				return;
			}

			const {checkbox, entry} = createEntry(
				dateTimeFormat,
				item,
				nextArgs.getItemValue,
				nextArgs.selection,
				() => args?.selection?.toggleItem(item)
			);

			const created = {
				checkbox,
				entry,
				hasSelection: !!nextArgs.selection,
				item,
			};

			if (current) {
				current.entry.replaceWith(entry);
			}
			else {
				if (sentinel.parentNode === timeline) {
					sentinel.before(entry);
				}
				else {
					timeline.append(entry);
				}
			}

			entries[index] = created;
		});

		entries.splice(items.length).forEach(({entry}) => entry.remove());

		if (pagesLeft && items.length < nextArgs.total) {
			timeline.append(sentinel);
		}
		else {
			sentinel.remove();
		}

		// Observing again reports the sentinel even if it never left the view,
		// which a page that does not fill the viewport needs.

		observer.unobserve(sentinel);
		observer.observe(sentinel);
	};

	return {
		destroy: () => {
			destroyed = true;

			observer?.disconnect();
		},
		update: draw,
	};
};

export default fdsVisualizationMode;
