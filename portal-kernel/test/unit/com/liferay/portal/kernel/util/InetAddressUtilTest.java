/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.util;

import java.net.InetAddress;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Jiefeng Wu
 */
public class InetAddressUtilTest {

	@BeforeClass
	public static void setUpClass() {
		_propsUtilMockedStatic.when(
			() -> PropsUtil.get(PropsKeys.DNS_SECURITY_THREAD_LIMIT)
		).thenReturn(
			"1"
		);

		_propsUtilMockedStatic.when(
			() -> PropsUtil.get(PropsKeys.DNS_SECURITY_THREAD_QUEUE_LIMIT)
		).thenReturn(
			"1"
		);
	}

	@AfterClass
	public static void tearDownClass() {
		_propsUtilMockedStatic.close();
	}

	@Test
	public void testIsLocalInetAddress() throws Exception {
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("0.0.0.0")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("10.0.0.1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("100.127.255.255")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("100.128.0.0")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("100.63.255.255")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("100.64.0.0")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("101.64.0.0")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("127.0.0.1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("169.254.0.1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("172.16.0.1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("192.168.0.1")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("2001:db8::1")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("2002:808:808::1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("2002:a00:1::")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("2002:a9fe:a9fe::1")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("2003:a9fe:a9fe::1")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("64:ff9b:1::a9fe:a9fe")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("64:ff9b::10.0.0.1")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("64:ff9b::808:808")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("64:ff9b::a9fe:a9fe")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("8.8.8.8")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("99.64.0.0")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(InetAddress.getByName("::")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(InetAddress.getByName("::1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("::ffff:10.0.0.1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("::ffff:100.64.0.1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("::ffff:127.0.0.1")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("::ffff:8.8.8.8")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName(
					"fbff:ffff:ffff:ffff:ffff:ffff:ffff:ffff")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("fc00::")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName(
					"fdff:ffff:ffff:ffff:ffff:ffff:ffff:ffff")));
		Assert.assertFalse(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("fe00::")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("fe80::1")));
		Assert.assertTrue(
			InetAddressUtil.isLocalInetAddress(
				InetAddress.getByName("fec0::1")));
	}

	private static final MockedStatic<PropsUtil> _propsUtilMockedStatic =
		Mockito.mockStatic(PropsUtil.class);

}