/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.translation.util;

import com.liferay.info.field.InfoField;
import com.liferay.info.field.type.HTMLInfoFieldType;
import com.liferay.info.field.type.NumberInfoFieldType;
import com.liferay.info.field.type.TextInfoFieldType;

import java.util.Objects;

/**
 * @author Alejandro Tardín
 */
public class TranslationInfoFieldCheckerUtil {

	public static boolean isTranslatable(InfoField infoField) {
		if (!infoField.isLocalizable()) {
			return false;
		}

		if (Objects.equals(
				infoField.getInfoFieldType(), HTMLInfoFieldType.INSTANCE) ||
			Objects.equals(
				infoField.getInfoFieldType(), NumberInfoFieldType.INSTANCE) ||
			Objects.equals(
				infoField.getInfoFieldType(), TextInfoFieldType.INSTANCE)) {

			return true;
		}

		return false;
	}

}