/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.util;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;

import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;

/**
 * @author Amos Fong
 */
public class LicenseUtil {

	public static final String LICENSE_REPOSITORY_DIR =
		PropsValues.LIFERAY_HOME.concat("/data/license");

	public static Set<String> getIpAddresses() {
		return _ipAddresses;
	}

	public static Set<String> getMacAddresses() {
		return _macAddresses;
	}

	public static int getProcessorCores() {
		Runtime runtime = Runtime.getRuntime();

		return runtime.availableProcessors();
	}

	private static final Log _log = LogFactoryUtil.getLog(LicenseUtil.class);

	private static final Set<String> _ipAddresses;
	private static final Set<String> _macAddresses;

	static {
		Set<String> ipAddresses = new HashSet<>();

		Set<String> macAddresses = new HashSet<>();

		try {
			Enumeration<NetworkInterface> networkInterfaceEnumeration =
				NetworkInterface.getNetworkInterfaces();

			while (networkInterfaceEnumeration.hasMoreElements()) {
				NetworkInterface networkInterface =
					networkInterfaceEnumeration.nextElement();

				Enumeration<InetAddress> inetAddressEnumeration =
					networkInterface.getInetAddresses();

				while (inetAddressEnumeration.hasMoreElements()) {
					InetAddress inetAddress =
						inetAddressEnumeration.nextElement();

					if (inetAddress.isLinkLocalAddress() ||
						inetAddress.isLoopbackAddress() ||
						!(inetAddress instanceof Inet4Address)) {

						continue;
					}

					ipAddresses.add(inetAddress.getHostAddress());
				}

				byte[] hardwareAddress = networkInterface.getHardwareAddress();

				if (ArrayUtil.isEmpty(hardwareAddress)) {
					continue;
				}

				StringBundler sb = new StringBundler(
					(hardwareAddress.length * 3) - 1);

				String hexString = StringUtil.bytesToHexString(hardwareAddress);

				for (int i = 0; i < hexString.length(); i += 2) {
					if (i != 0) {
						sb.append(CharPool.COLON);
					}

					sb.append(Character.toLowerCase(hexString.charAt(i)));
					sb.append(Character.toLowerCase(hexString.charAt(i + 1)));
				}

				macAddresses.add(sb.toString());
			}
		}
		catch (SocketException socketException) {
			_log.error(
				"Unable to read local server network interfaces",
				socketException);
		}

		_ipAddresses = Collections.unmodifiableSet(ipAddresses);

		_macAddresses = Collections.unmodifiableSet(macAddresses);
	}

}