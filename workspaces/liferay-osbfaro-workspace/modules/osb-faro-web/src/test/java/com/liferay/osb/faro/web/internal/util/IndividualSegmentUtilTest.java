/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.util;

import com.liferay.osb.faro.web.internal.exception.FaroException;

import java.util.List;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Eudaldo Alonso
 */
public class IndividualSegmentUtilTest {

	@Test
	public void testGetBinRanges() throws Exception {
		List<Double[]> binRanges = IndividualSegmentUtil.getBinRanges(
			2, 0, 0, 5);

		Assert.assertArrayEquals(
			new Double[][] {{0.0, 2.0}, {2.0, 4.0}, {4.0, 5.0}},
			binRanges.toArray(new Double[0][]));

		Assert.assertThrows(
			FaroException.class,
			() -> IndividualSegmentUtil.getBinRanges(
				1, 0, 1.0E17, 1.0E17 + 64));
	}

}