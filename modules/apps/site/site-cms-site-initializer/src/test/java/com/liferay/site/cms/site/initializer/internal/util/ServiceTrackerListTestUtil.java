/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.util;

import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * @author Shuyang Zhou
 */
public class ServiceTrackerListTestUtil {

	public static <T> ServiceTrackerList<T> create(List<T> list) {
		return new ServiceTrackerList<T>() {

			@Override
			public void close() {
			}

			@Override
			public Iterator<T> iterator() {
				return list.iterator();
			}

			@Override
			public int size() {
				return list.size();
			}

			@Override
			public <E> E[] toArray(E[] array) {
				return list.toArray(array);
			}

			@Override
			public List<T> toList() {
				return new ArrayList<>(list);
			}

		};
	}

}