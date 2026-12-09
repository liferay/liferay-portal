/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {fetch} from 'frontend-js-web';

import {
	PageTreePickerDataSource,
	PageTreePickerItem,
	PageTreePickerPage,
	PageTreePickerSelectionEntry,
} from '../../types/PageTreePicker';

interface ChildrenScan {
	complete: boolean;
	items: Array<PageTreePickerItem<SitePage | null>>;
	nextPage: number;
}

export interface DateModifiedRange {
	endDate?: string;
	startDate?: string;
}

export interface SitePage {
	dateModified?: string;
	externalReferenceCode: string;
	name_i18n?: Record<string, string>;
	parentSitePageExternalReferenceCode?: string | null;
	type?: string;
}

export interface SitePageTreeSelection {
	all?: boolean;
	excludedItems?: string[];
	excludedSubtrees?: string[];
	items?: string[];
	privateLayout: boolean;
	subtrees?: string[];
}

const FIELDS =
	'dateModified,externalReferenceCode,name_i18n,parentSitePageExternalReferenceCode,type';

export const ROOT_ITEM_ID = 'liferay-page-tree-picker-root';

async function fetchPage(
	requestURL: URL
): Promise<{items: SitePage[]; totalCount: number}> {
	const response = await fetch(requestURL.toString(), {
		headers: {Accept: 'application/json'},
	});

	if (!response.ok) {
		throw await getError(response);
	}

	const {items = [], totalCount = 0} = (await response.json()) as {
		items?: SitePage[];
		totalCount?: number;
	};

	return {items, totalCount};
}

function getCachedPromise<T>(
	promises: Map<string, Promise<T>>,
	externalReferenceCode: string,
	createPromise: () => Promise<T>
): Promise<T> {
	let promise = promises.get(externalReferenceCode);

	if (!promise) {
		promise = createPromise();

		promise.catch(() => {
			promises.delete(externalReferenceCode);
		});

		promises.set(externalReferenceCode, promise);
	}

	return promise;
}

function getChildSitePagesPath(externalReferenceCode: string): string {
	return `site-pages/${encodeURIComponent(externalReferenceCode)}/site-pages`;
}

function getDateModifiedFilter(
	dateModifiedRange: DateModifiedRange | undefined
): string | null {
	const filters: string[] = [];

	if (dateModifiedRange?.endDate) {
		filters.push(`dateModified le ${dateModifiedRange.endDate}`);
	}

	if (dateModifiedRange?.startDate) {
		filters.push(`dateModified ge ${dateModifiedRange.startDate}`);
	}

	if (!filters.length) {
		return null;
	}

	return filters.join(' and ');
}

async function getError(response: Response): Promise<Error> {
	try {
		const {message, title} = await response.json();

		return new Error(title ?? message);
	}
	catch {
		return new Error();
	}
}

function getIcon(sitePage: SitePage): string {
	if (sitePage.type === 'ContentPage') {
		return 'page';
	}

	if (
		sitePage.type === 'LinkToPagePage' ||
		sitePage.type === 'LinkToURLPage'
	) {
		return 'link';
	}

	return 'page-template';
}

function getName(sitePage: SitePage): string {
	const nameI18n = sitePage.name_i18n ?? {};

	return (
		nameI18n[Liferay.ThemeDisplay.getBCP47LanguageId()] ??
		Object.values(nameI18n)[0] ??
		''
	);
}

function isInDateModifiedRange(
	sitePage: SitePage,
	dateModifiedRange: DateModifiedRange | undefined
): boolean {
	const {endDate, startDate} = dateModifiedRange ?? {};

	if (!endDate && !startDate) {
		return true;
	}

	if (!sitePage.dateModified) {
		return false;
	}

	const dateModified = Date.parse(sitePage.dateModified);

	return (
		(!endDate || dateModified <= Date.parse(endDate)) &&
		(!startDate || dateModified >= Date.parse(startDate))
	);
}

function toAncestorItems(
	ancestorSitePagesList: SitePage[][],
	dateModifiedRange: DateModifiedRange | undefined
): Array<PageTreePickerItem<SitePage | null>> {
	const ancestorItems = new Map<
		string,
		PageTreePickerItem<SitePage | null>
	>();

	ancestorSitePagesList.forEach((ancestorSitePages) =>
		ancestorSitePages.forEach((ancestorSitePage) =>
			ancestorItems.set(
				ancestorSitePage.externalReferenceCode,
				toItem({
					disabled: !isInDateModifiedRange(
						ancestorSitePage,
						dateModifiedRange
					),
					hasChildren: true,
					sitePage: ancestorSitePage,
				})
			)
		)
	);

	return Array.from(ancestorItems.values());
}

function toItem({
	disabled,
	hasChildren,
	sitePage,
}: {
	disabled: boolean;
	hasChildren: boolean;
	sitePage: SitePage;
}): PageTreePickerItem<SitePage | null> {
	return {
		disabled,
		hasChildren,
		icon: getIcon(sitePage),
		id: sitePage.externalReferenceCode,
		label: getName(sitePage),
		page: sitePage,
		parentId: sitePage.parentSitePageExternalReferenceCode ?? ROOT_ITEM_ID,
		title: disabled
			? Liferay.Language.get(
					'this-page-was-not-modified-in-the-selected-date-range'
				)
			: undefined,
	};
}

function toStubEntries(
	externalReferenceCodes: string[] | undefined,
	excluded: boolean,
	includeDescendants: boolean
): Array<PageTreePickerSelectionEntry<SitePage | null>> {
	return (externalReferenceCodes ?? []).map((externalReferenceCode) => ({
		excluded,
		includeDescendants,
		item: {
			hasChildren: includeDescendants,
			id: externalReferenceCode,
			label: externalReferenceCode,
			page: {externalReferenceCode},
			parentId: ROOT_ITEM_ID,
		},
	}));
}

export type SitePageDataSource = PageTreePickerDataSource<SitePage | null> & {
	getRootItem(): PageTreePickerItem<SitePage | null>;
	toEntries(
		selection: SitePageTreeSelection | null | undefined
	): Array<PageTreePickerSelectionEntry<SitePage | null>>;
	toSelection(
		entries: Array<PageTreePickerSelectionEntry<SitePage | null>>
	): SitePageTreeSelection | null;
};

export default function createSitePageDataSource({
	dateModifiedRange,
	pageSize,
	privateLayout,
	rootLabel,
	siteExternalReferenceCode,
}: {
	dateModifiedRange?: DateModifiedRange;
	pageSize: number;
	privateLayout: boolean;
	rootLabel?: string;
	siteExternalReferenceCode: string;
}): SitePageDataSource {
	const childrenScanPromises = new Map<string, Promise<ChildrenScan>>();
	const dateModifiedFilter = getDateModifiedFilter(dateModifiedRange);
	const descendantCountPromises = new Map<string, Promise<number>>();
	const filterSearchParams: Record<string, string> = dateModifiedFilter
		? {filter: dateModifiedFilter}
		: {};
	const hasChildrenPromises = new Map<string, Promise<boolean>>();
	const sitePagePromises = new Map<string, Promise<SitePage | null>>();

	const siteURL = `/o/headless-admin-site/v1.0/sites/${encodeURIComponent(
		siteExternalReferenceCode
	)}`;

	let sitePagesCountPromise: Promise<number> | null = null;

	function getURL(path: string, searchParams: Record<string, string>): URL {
		const requestURL = new URL(
			`${siteURL}/${path}`,
			window.location.origin
		);

		Object.entries(searchParams).forEach(([name, value]) =>
			requestURL.searchParams.set(name, value)
		);

		return requestURL;
	}

	function fetchSitePage(
		externalReferenceCode: string
	): Promise<SitePage | null> {
		return getCachedPromise(
			sitePagePromises,
			externalReferenceCode,
			async () => {
				const requestURL = getURL(
					`site-pages/${encodeURIComponent(externalReferenceCode)}`,
					{fields: FIELDS}
				);

				const response = await fetch(requestURL.toString(), {
					headers: {Accept: 'application/json'},
				});

				if (response.status === 404) {
					return null;
				}

				if (!response.ok) {
					throw await getError(response);
				}

				return (await response.json()) as SitePage;
			}
		);
	}

	async function getAncestorSitePages(
		sitePage: SitePage
	): Promise<SitePage[]> {
		const ancestorSitePages: SitePage[] = [];

		let parentSitePageExternalReferenceCode =
			sitePage.parentSitePageExternalReferenceCode;

		while (parentSitePageExternalReferenceCode) {
			const parentSitePage: SitePage | null = await fetchSitePage(
				parentSitePageExternalReferenceCode
			);

			if (!parentSitePage) {
				break;
			}

			ancestorSitePages.unshift(parentSitePage);

			parentSitePageExternalReferenceCode =
				parentSitePage.parentSitePageExternalReferenceCode;
		}

		return ancestorSitePages;
	}

	function getChildrenURL(
		parentItem: PageTreePickerItem<SitePage | null>,
		page: number
	): URL {
		const searchParams = {
			fields: FIELDS,
			page: String(page),
			pageSize: String(pageSize),
		};

		return parentItem.id === ROOT_ITEM_ID
			? getURL('site-pages', {
					...searchParams,
					privateLayout: String(privateLayout),
					sort: 'pageSettings/priority:asc',
				})
			: getURL(getChildSitePagesPath(parentItem.id), searchParams);
	}

	function getDescendantCount(
		externalReferenceCode: string
	): Promise<number> {
		return getCachedPromise(
			descendantCountPromises,
			externalReferenceCode,
			() =>
				fetchPage(
					getURL(getChildSitePagesPath(externalReferenceCode), {
						fields: 'externalReferenceCode',
						flatten: 'true',
						pageSize: '1',
						...filterSearchParams,
					})
				).then(({totalCount}) => totalCount)
		);
	}

	function getSitePagesCount(): Promise<number> {
		if (!sitePagesCountPromise) {
			sitePagesCountPromise = fetchPage(
				getURL('site-pages', {
					fields: 'externalReferenceCode',
					flatten: 'true',
					pageSize: '1',
					privateLayout: String(privateLayout),
					...filterSearchParams,
				})
			).then(({totalCount}) => totalCount);

			sitePagesCountPromise.catch(() => {
				sitePagesCountPromise = null;
			});
		}

		return sitePagesCountPromise;
	}

	function hasChildSitePages(
		externalReferenceCode: string
	): Promise<boolean> {
		if (dateModifiedFilter) {
			return getDescendantCount(externalReferenceCode).then(
				(descendantCount) => descendantCount > 0
			);
		}

		return getCachedPromise(
			hasChildrenPromises,
			externalReferenceCode,
			() =>
				fetchPage(
					getURL(getChildSitePagesPath(externalReferenceCode), {
						fields: 'externalReferenceCode',
						pageSize: '1',
					})
				).then(({totalCount}) => totalCount > 0)
		);
	}

	function registerSitePage(sitePage: SitePage) {
		sitePagePromises.set(
			sitePage.externalReferenceCode,
			Promise.resolve(sitePage)
		);
	}

	function scanChildren(
		parentItem: PageTreePickerItem<SitePage | null>,
		itemsCount: number
	): Promise<ChildrenScan> {
		const previousChildrenScanPromise = childrenScanPromises.get(
			parentItem.id
		);

		const childrenScanPromise = (async () => {
			const previousChildrenScan = await previousChildrenScanPromise;

			const childrenScan: ChildrenScan = {
				complete: previousChildrenScan?.complete ?? false,
				items: [...(previousChildrenScan?.items ?? [])],
				nextPage: previousChildrenScan?.nextPage ?? 1,
			};

			while (
				!childrenScan.complete &&
				childrenScan.items.length < itemsCount
			) {
				const {items: sitePages, totalCount} = await fetchPage(
					getChildrenURL(parentItem, childrenScan.nextPage)
				);

				sitePages.forEach((sitePage) => registerSitePage(sitePage));

				const childItems = await toItems(sitePages);

				childrenScan.items.push(
					...childItems.filter(
						(childItem) =>
							!childItem.disabled || childItem.hasChildren
					)
				);
				childrenScan.complete =
					childrenScan.nextPage * pageSize >= totalCount;
				childrenScan.nextPage += 1;
			}

			return childrenScan;
		})();

		childrenScanPromises.set(parentItem.id, childrenScanPromise);

		childrenScanPromise.catch(() => {
			if (
				childrenScanPromises.get(parentItem.id) === childrenScanPromise
			) {
				childrenScanPromises.delete(parentItem.id);
			}
		});

		return childrenScanPromise;
	}

	function toItems(
		sitePages: SitePage[]
	): Promise<Array<PageTreePickerItem<SitePage | null>>> {
		return Promise.all(
			sitePages.map(async (sitePage) =>
				toItem({
					disabled: !isInDateModifiedRange(
						sitePage,
						dateModifiedRange
					),
					hasChildren: await hasChildSitePages(
						sitePage.externalReferenceCode
					),
					sitePage,
				})
			)
		);
	}

	function getRootItem(): PageTreePickerItem<SitePage | null> {
		return {
			alwaysIncludeDescendants: true,
			hasChildren: true,
			icon: 'home',
			id: ROOT_ITEM_ID,
			label:
				rootLabel ??
				(privateLayout
					? Liferay.Language.get('private-pages')
					: Liferay.Language.get('public-pages')),
			page: null,
			parentId: null,
		};
	}

	async function getChildren(
		parentItem: PageTreePickerItem<SitePage | null> | null,
		page: number
	): Promise<PageTreePickerPage<SitePage | null>> {
		if (!parentItem) {
			return {items: [getRootItem()], totalCount: 1};
		}

		if (dateModifiedFilter) {
			const {items} = await scanChildren(parentItem, page * pageSize + 1);

			return {
				items: items.slice((page - 1) * pageSize, page * pageSize),
				totalCount: items.length,
			};
		}

		const {items, totalCount} = await fetchPage(
			getChildrenURL(parentItem, page)
		);

		items.forEach((sitePage) => registerSitePage(sitePage));

		return {items: await toItems(items), totalCount};
	}

	function getSubtreeCount(
		item: PageTreePickerItem<SitePage | null>
	): Promise<number> {
		if (item.id === ROOT_ITEM_ID) {
			return getSitePagesCount();
		}

		return getDescendantCount(item.id);
	}

	async function resolveItems(
		items: Array<PageTreePickerItem<SitePage | null>>
	): Promise<Array<PageTreePickerItem<SitePage | null>>> {
		const sitePages = (
			await Promise.all(
				Array.from(
					new Set(
						items
							.filter((item) => item.id !== ROOT_ITEM_ID)
							.map((item) => item.id)
					)
				).map((externalReferenceCode) =>
					fetchSitePage(externalReferenceCode)
				)
			)
		).filter((sitePage): sitePage is SitePage => sitePage !== null);

		const [ancestorSitePagesList, resolvedItems] = await Promise.all([
			Promise.all(
				sitePages.map((sitePage) => getAncestorSitePages(sitePage))
			),
			toItems(sitePages),
		]);

		return [
			...toAncestorItems(ancestorSitePagesList, dateModifiedRange),
			...resolvedItems,
		];
	}

	async function search(
		query: string,
		page: number
	): Promise<PageTreePickerPage<SitePage | null>> {
		const {items: sitePages, totalCount} = await fetchPage(
			getURL('site-pages', {
				fields: FIELDS,
				flatten: 'true',
				page: String(page),
				pageSize: String(pageSize),
				privateLayout: String(privateLayout),
				search: query,
				...filterSearchParams,
			})
		);

		sitePages.forEach((sitePage) => registerSitePage(sitePage));

		const [ancestorSitePagesList, items] = await Promise.all([
			Promise.all(
				sitePages.map((sitePage) => getAncestorSitePages(sitePage))
			),
			toItems(sitePages),
		]);

		return {
			ancestors: toAncestorItems(
				ancestorSitePagesList,
				dateModifiedRange
			),
			items: items.map((item, index) => ({
				...item,
				path: ancestorSitePagesList[index].map(getName),
			})),
			totalCount,
		};
	}

	function toEntries(
		selection: SitePageTreeSelection | null | undefined
	): Array<PageTreePickerSelectionEntry<SitePage | null>> {
		if (!selection) {
			return [];
		}

		return [
			...(selection.all
				? [
						{
							excluded: false,
							includeDescendants: true,
							item: getRootItem(),
						},
					]
				: []),
			...toStubEntries(selection.items, false, false),
			...toStubEntries(selection.subtrees, false, true),
			...toStubEntries(selection.excludedItems, true, false),
			...toStubEntries(selection.excludedSubtrees, true, true),
		];
	}

	function toSelection(
		entries: Array<PageTreePickerSelectionEntry<SitePage | null>>
	): SitePageTreeSelection | null {
		const all = entries.some(
			(entry) => entry.item.id === ROOT_ITEM_ID && !entry.excluded
		);

		const excludedItems: string[] = [];
		const excludedSubtrees: string[] = [];
		const items: string[] = [];
		const subtrees: string[] = [];

		entries.forEach((entry) => {
			if (!entry.item.page) {
				return;
			}

			if (entry.excluded) {
				if (entry.includeDescendants) {
					excludedSubtrees.push(entry.item.id);
				}
				else {
					excludedItems.push(entry.item.id);
				}
			}
			else if (entry.includeDescendants) {
				subtrees.push(entry.item.id);
			}
			else {
				items.push(entry.item.id);
			}
		});

		if (!all && !items.length && !subtrees.length) {
			return null;
		}

		return {
			...(all && {all: true}),
			...(excludedItems.length && {excludedItems}),
			...(excludedSubtrees.length && {excludedSubtrees}),
			...(items.length && {items}),
			...(subtrees.length && {subtrees}),
			privateLayout,
		};
	}

	return {
		getChildren,
		getRootItem,
		getSubtreeCount,
		resolveItems,
		search,
		toEntries,
		toSelection,
	};
}
