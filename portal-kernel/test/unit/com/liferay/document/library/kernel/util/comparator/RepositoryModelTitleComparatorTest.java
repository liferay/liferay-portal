/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.kernel.util.comparator;

import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryWrapper;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderWrapper;
import com.liferay.petra.function.transform.TransformUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class RepositoryModelTitleComparatorTest {

	@Test
	public void testCompare() {
		List<Object> repositoryModels = new ArrayList<>(
			Arrays.asList(
				_createDLFileEntry("B"), _createDLFolder("b"),
				_createDLFileEntry("a"), _createDLFolder("A")));

		RepositoryModelTitleComparator<Object> repositoryModelTitleComparator =
			new RepositoryModelTitleComparator<>(true, true);

		repositoryModels.sort(repositoryModelTitleComparator);

		List<String> names = TransformUtil.transform(
			repositoryModels, repositoryModelTitleComparator::getName);

		Assert.assertEquals(Arrays.asList("A", "b", "a", "B"), names);
	}

	private DLFileEntry _createDLFileEntry(String title) {
		return new DLFileEntryWrapper(null) {

			@Override
			public String getTitle() {
				return title;
			}

		};
	}

	private DLFolder _createDLFolder(String name) {
		return new DLFolderWrapper(null) {

			@Override
			public String getName() {
				return name;
			}

		};
	}

}