/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.contributor;

import com.liferay.petra.lang.HashUtil;

import java.util.Objects;

/**
 * @author Lourdes Fernández Besada
 */
public class ClassedModelReference {

	public ClassedModelReference(
		String classExternalReferenceCode, long classNameId, long classPK) {

		_classExternalReferenceCode = classExternalReferenceCode;
		_classNameId = classNameId;
		_classPK = classPK;
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof ClassedModelReference)) {
			return false;
		}

		ClassedModelReference classedModelReference =
			(ClassedModelReference)object;

		if (Objects.equals(
				_classExternalReferenceCode,
				classedModelReference._classExternalReferenceCode) &&
			(_classNameId == classedModelReference._classNameId) &&
			(_classPK == classedModelReference._classPK)) {

			return true;
		}

		return false;
	}

	public String getClassExternalReferenceCode() {
		return _classExternalReferenceCode;
	}

	public long getClassNameId() {
		return _classNameId;
	}

	public long getClassPK() {
		return _classPK;
	}

	@Override
	public int hashCode() {
		int hash = HashUtil.hash(0, _classExternalReferenceCode);

		hash = HashUtil.hash(hash, _classNameId);

		return HashUtil.hash(hash, _classPK);
	}

	private final String _classExternalReferenceCode;
	private final long _classNameId;
	private final long _classPK;

}