/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.dao.db;

import com.liferay.petra.function.UnsafeConsumer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * @author Shuyang Zhou
 */
public class DBInParametersUtil {

	public static <T, E extends Throwable> void forEach(
			Collection<T> values, int batchSize,
			UnsafeConsumer<Collection<T>, E> unsafeConsumer)
		throws E {

		if (values.isEmpty()) {
			return;
		}

		if ((batchSize <= 0) || (values.size() <= batchSize)) {
			unsafeConsumer.accept(values);

			return;
		}

		List<T> batch = new ArrayList<>(batchSize);

		for (T value : values) {
			batch.add(value);

			if (batch.size() < batchSize) {
				continue;
			}

			unsafeConsumer.accept(batch);

			batch = new ArrayList<>(batchSize);
		}

		if (!batch.isEmpty()) {
			unsafeConsumer.accept(batch);
		}
	}

	public static <T, E extends Throwable> void forEach(
			Collection<T> values,
			UnsafeConsumer<Collection<T>, E> unsafeConsumer)
		throws E {

		forEach(values, DBManagerUtil.getDBInMaxParameters(), unsafeConsumer);
	}

	public static <T, E extends Throwable> void forEach(
			T[] values, UnsafeConsumer<T[], E> unsafeConsumer)
		throws E {

		if (values.length == 0) {
			return;
		}

		int batchSize = DBManagerUtil.getDBInMaxParameters();

		if ((batchSize <= 0) || (values.length <= batchSize)) {
			unsafeConsumer.accept(values);

			return;
		}

		for (int index = 0; index < values.length; index += batchSize) {
			unsafeConsumer.accept(
				Arrays.copyOfRange(
					values, index, Math.min(index + batchSize, values.length)));
		}
	}

}