/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	buildDLApiURL,
	buildSpacesApiURL,
} from '../../src/main/resources/META-INF/resources/utils/searchApiURL';
import {decodeSearchURL} from '../__lib__';

describe('buildSpacesApiURL', () => {
	it('uses root predicates when no folderId is given', () => {
		const url = decodeSearchURL(buildSpacesApiURL({}));

		expect(url).toContain('(cmsRoot eq true)');
		expect(url).toContain("(cmsSection eq 'files')");
		expect(url).toContain('(rootDescendantNode eq false)');
		expect(url).not.toContain('folderId eq');
	});

	it('scopes to folderId when given', () => {
		const url = decodeSearchURL(buildSpacesApiURL({folderId: 42}));

		expect(url).toContain('(folderId eq 42)');
		expect(url).not.toContain('(cmsRoot eq true)');
	});

	it('includes extra filters', () => {
		const url = decodeSearchURL(
			buildSpacesApiURL({
				filters: ["(extension in ('mp4'))", '(videoURL ne null)'],
			})
		);

		expect(url).toContain("(extension in ('mp4'))");
		expect(url).toContain('(videoURL ne null)');
	});

	it('always adds the status filter', () => {
		const url = decodeSearchURL(buildSpacesApiURL({}));

		expect(url).toContain('(status in (0, 2, 3))');
	});
});

describe('buildDLApiURL', () => {
	it('scopes to the given site via scopeGroupId', () => {
		const url = decodeSearchURL(buildDLApiURL([], 456, null));

		expect(url).toContain('(scopeGroupId eq 456)');
	});

	it('defaults to folder 0 (DL root) when folderId is null', () => {
		const url = decodeSearchURL(buildDLApiURL([], 456, null));

		expect(url).toContain('(folderId eq 0)');
	});

	it('scopes to the given folderId', () => {
		const url = decodeSearchURL(buildDLApiURL([], 456, 42));

		expect(url).toContain('(folderId eq 42)');
	});

	it('adds an extension filter that lets folders pass through', () => {
		const url = decodeSearchURL(buildDLApiURL(['mp4', 'avi'], 456, null));

		expect(url).toContain(
			"(extension in ('mp4','avi') or extension eq null)"
		);
	});

	it('omits the extension filter when no extensions are given', () => {
		const url = decodeSearchURL(buildDLApiURL([], 456, null));

		expect(url).not.toContain('extension in');
	});

	it('includes both DL file entries and DL folders', () => {
		const url = decodeSearchURL(buildDLApiURL([], 456, null));

		expect(url).toContain(
			'com.liferay.document.library.kernel.model.DLFileEntry'
		);
		expect(url).toContain(
			'com.liferay.document.library.kernel.model.DLFolder'
		);
	});
});
