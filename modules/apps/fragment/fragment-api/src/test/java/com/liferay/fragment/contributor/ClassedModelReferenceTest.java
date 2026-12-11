/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.contributor;

import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Lourdes Fernández Besada
 */
public class ClassedModelReferenceTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-120955")
	public void testEquals() {
		String classExternalReferenceCode = RandomTestUtil.randomString();
		long classNameId = RandomTestUtil.randomLong();
		long classPK = RandomTestUtil.randomLong();

		ClassedModelReference classedModelReference = new ClassedModelReference(
			classExternalReferenceCode, classNameId, classPK);

		Assert.assertEquals(classedModelReference, classedModelReference);
		Assert.assertEquals(
			classedModelReference,
			new ClassedModelReference(
				classExternalReferenceCode, classNameId, classPK));
		Assert.assertNotEquals(classedModelReference, new Object());
		Assert.assertNotEquals(
			classedModelReference,
			new ClassedModelReference(
				RandomTestUtil.randomString(), classNameId, classPK));
		Assert.assertNotEquals(
			classedModelReference,
			new ClassedModelReference(
				classExternalReferenceCode, RandomTestUtil.randomLong(),
				classPK));
		Assert.assertNotEquals(
			classedModelReference,
			new ClassedModelReference(
				classExternalReferenceCode, classNameId,
				RandomTestUtil.randomLong()));
	}

	@Test
	@TestInfo("LPD-120955")
	public void testHashCode() {
		String classExternalReferenceCode = RandomTestUtil.randomString();
		long classNameId = RandomTestUtil.randomLong();
		long classPK = RandomTestUtil.randomLong();

		ClassedModelReference classedModelReference1 =
			new ClassedModelReference(
				classExternalReferenceCode, classNameId, classPK);
		ClassedModelReference classedModelReference2 =
			new ClassedModelReference(
				classExternalReferenceCode, classNameId, classPK);

		Assert.assertEquals(
			classedModelReference1.hashCode(),
			classedModelReference2.hashCode());

		ClassedModelReference
			nullClassExternalReferenceCodeClassedModelReference1 =
				new ClassedModelReference(null, classNameId, classPK);
		ClassedModelReference
			nullClassExternalReferenceCodeClassedModelReference2 =
				new ClassedModelReference(null, classNameId, classPK);

		Assert.assertEquals(
			nullClassExternalReferenceCodeClassedModelReference1.hashCode(),
			nullClassExternalReferenceCodeClassedModelReference2.hashCode());
	}

}