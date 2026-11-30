/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

const DL_FILE_ENTRY_CLASS_NAME =
	'com.liferay.document.library.kernel.model.DLFileEntry';

const DL_FOLDER_CLASS_NAME =
	'com.liferay.document.library.kernel.model.DLFolder';

function buildSearchURL(params: Record<string, string>) {
	const url = new URL('/o/search/v1.0/search', location.origin);

	url.search = new URLSearchParams({
		emptySearch: 'true',
		nestedFields: 'description,embedded,file.mimeType,file.thumbnailURL',
		...params,
	}).toString();

	return url.toString();
}

export function buildDLApiURL(
	extensions: string[],
	siteId: number,
	folderId: number | null
): string {
	const predicates = [
		`(scopeGroupId eq ${siteId})`,
		`(folderId eq ${folderId ?? 0})`,
		'(status eq 0)',
	];

	// DL folders have no extension field, so "extension eq null" keeps them
	// while files are filtered by extension.

	if (extensions.length) {
		const extList = extensions.map((ext) => `'${ext}'`).join(',');

		predicates.push(`(extension in (${extList}) or extension eq null)`);
	}

	return buildSearchURL({
		entryClassNames: `${DL_FILE_ENTRY_CLASS_NAME},${DL_FOLDER_CLASS_NAME}`,
		filter: predicates.join(' and '),
	});
}

export function buildSpacesApiURL({
	filters = [],
	folderId,
}: {
	filters?: string[];
	folderId?: number | null;
}) {
	const predicates = folderId
		? [`(folderId eq ${folderId})`]
		: [
				'(cmsRoot eq true)',
				"(cmsSection eq 'files')",
				'(rootDescendantNode eq false)',
			];

	predicates.push('(status in (0, 2, 3))');

	filters.filter(Boolean).forEach((f) => predicates.push(f));

	return buildSearchURL({filter: predicates.join(' and ')});
}
