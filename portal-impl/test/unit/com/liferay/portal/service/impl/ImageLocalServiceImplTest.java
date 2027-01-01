/**
 * SPDX-FileCopyrightText: (c) 2027 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.service.impl;

import com.liferay.document.library.kernel.exception.NoSuchFileException;
import com.liferay.document.library.kernel.store.Store;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.InputStream;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Shuyang Zhou
 */
public class ImageLocalServiceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			Store.class,
			(Store)ProxyUtil.newProxyInstance(
				Store.class.getClassLoader(), new Class<?>[] {Store.class},
				(proxy, method, arguments) -> _invoke(
					method.getName(), arguments)),
			HashMapDictionaryBuilder.<String, Object>put(
				"default", "true"
			).build());
	}

	@After
	public void tearDown() {
		_serviceRegistration.unregister();
	}

	@Test
	public void testGetImageInputStream() throws Exception {
		_inputStreams.put("1/0/2.png/1.0", _inputStream);

		ImageLocalServiceImpl imageLocalServiceImpl =
			new ImageLocalServiceImpl();

		Assert.assertSame(
			_inputStream,
			imageLocalServiceImpl.getImageInputStream(1, 2, "png"));

		Assert.assertEquals(
			Arrays.asList("getFileAsStream 1/0/2.png/1.0"), _calls);
	}

	@Test
	public void testGetImageInputStreamFromDefaultCompany() throws Exception {
		_inputStreams.put("0/0/2.png/", _inputStream);

		ImageLocalServiceImpl imageLocalServiceImpl =
			new ImageLocalServiceImpl();

		Assert.assertSame(
			_inputStream,
			imageLocalServiceImpl.getImageInputStream(1, 2, "png"));

		Assert.assertEquals(
			Arrays.asList(
				"getFileAsStream 1/0/2.png/1.0", "getFileAsStream 0/0/2.png/"),
			_calls);
	}

	@Test
	public void testGetImageInputStreamWithMissingFile() throws Exception {
		ImageLocalServiceImpl imageLocalServiceImpl =
			new ImageLocalServiceImpl();

		try {
			imageLocalServiceImpl.getImageInputStream(1, 2, "png");

			Assert.fail();
		}
		catch (NoSuchFileException noSuchFileException) {
			Assert.assertEquals(
				new NoSuchFileException(
					0, 0, "2.png", StringPool.BLANK
				).getMessage(),
				noSuchFileException.getMessage());
		}
	}

	private Object _invoke(String methodName, Object[] arguments)
		throws Exception {

		String key = StringBundler.concat(
			arguments[0], StringPool.SLASH, arguments[1], StringPool.SLASH,
			arguments[2], StringPool.SLASH, arguments[3]);

		_calls.add(methodName + StringPool.SPACE + key);

		InputStream inputStream = _inputStreams.get(key);

		if (inputStream == null) {
			throw new NoSuchFileException(
				(long)arguments[0], (long)arguments[1], (String)arguments[2],
				(String)arguments[3]);
		}

		return inputStream;
	}

	private final List<String> _calls = new ArrayList<>();
	private final InputStream _inputStream = new UnsyncByteArrayInputStream(
		new byte[0]);
	private final Map<String, InputStream> _inputStreams = new HashMap<>();
	private ServiceRegistration<Store> _serviceRegistration;

}