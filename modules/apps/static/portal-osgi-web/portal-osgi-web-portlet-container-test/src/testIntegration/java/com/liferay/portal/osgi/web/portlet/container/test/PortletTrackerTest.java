/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.osgi.web.portlet.container.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.io.unsync.UnsyncByteArrayOutputStream;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.instance.PortalInstancePool;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.model.PortletCategory;
import com.liferay.portal.kernel.portlet.PortletURLFactoryUtil;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.PortletLocalServiceUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.osgi.web.portlet.container.test.util.PortletContainerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.util.WebAppPool;

import jakarta.portlet.PortletException;
import jakarta.portlet.PortletRequest;
import jakarta.portlet.PortletURL;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Daniel Sanz
 */
@RunWith(Arquillian.class)
public class PortletTrackerTest extends BasePortletContainerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		if (PropsValues.DATABASE_PARTITION_ENABLED) {
			_safeCloseable = CompanyThreadLocal.setCompanyIdWithSafeCloseable(
				PortalInstancePool.getDefaultCompanyId());
		}

		_company1 = CompanyTestUtil.addCompany();
		_company2 = CompanyTestUtil.addCompany();
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		CompanyLocalServiceUtil.deleteCompany(_company2);

		CompanyLocalServiceUtil.deleteCompany(_company1);

		if (_safeCloseable != null) {
			_safeCloseable.close();
		}
	}

	@Before
	public void setUp() throws Exception {
		if (!PropsValues.DATABASE_PARTITION_ENABLED) {
			super.setUp();
		}
	}

	@Test
	public void testLoadGetPortlets() throws Exception {
		try {
			String portletName = RandomTestUtil.randomString();

			setUpPortlet(
				_internalClassTestPortlet,
				HashMapDictionaryBuilder.<String, Object>put(
					"com.liferay.portlet.display-category",
					RandomTestUtil.randomString()
				).build(),
				portletName, false);

			_assertPortletDeployed(_company1, portletName);
			_assertPortletDeployed(_company2, portletName);
		}
		finally {
			for (ServiceRegistration<?> serviceRegistration :
					serviceRegistrations) {

				serviceRegistration.unregister();
			}

			serviceRegistrations.clear();
		}
	}

	@Test
	public void testLoadGetPortletsByCompany() throws Exception {
		try {
			String portletName = RandomTestUtil.randomString();

			setUpPortlet(
				_internalClassTestPortlet,
				HashMapDictionaryBuilder.<String, Object>put(
					"com.liferay.portlet.company", _company1.getCompanyId()
				).put(
					"com.liferay.portlet.display-category",
					RandomTestUtil.randomString()
				).build(),
				portletName, false);

			_assertPortletDeployed(_company1, portletName);
			_assertPortletNotDeployed(_company2, portletName);
		}
		finally {
			for (ServiceRegistration<?> serviceRegistration :
					serviceRegistrations) {

				serviceRegistration.unregister();
			}

			serviceRegistrations.clear();
		}
	}

	@Test
	public void testLoadGetPortletsByCompanyWithReload() throws Exception {
		Company company = null;

		try {
			String portletName = RandomTestUtil.randomString();

			setUpPortlet(
				_internalClassTestPortlet,
				HashMapDictionaryBuilder.<String, Object>put(
					"com.liferay.portlet.company", _company1.getCompanyId()
				).put(
					"com.liferay.portlet.display-category",
					RandomTestUtil.randomString()
				).build(),
				portletName, false);

			company = CompanyTestUtil.addCompany();

			_assertPortletDeployed(_company1, portletName);
			_assertPortletNotDeployed(company, portletName);
		}
		finally {
			for (ServiceRegistration<?> serviceRegistration :
					serviceRegistrations) {

				serviceRegistration.unregister();
			}

			serviceRegistrations.clear();

			if (company != null) {
				_companyLocalService.deleteCompany(company);
			}
		}
	}

	@Test
	public void testModifiedService() throws Exception {
		Assume.assumeFalse(PropsValues.DATABASE_PARTITION_ENABLED);

		setUpPortlet(
			_internalClassTestPortlet, new HashMapDictionary<String, Object>(),
			"modifiedserviceportlet", false);

		ServiceRegistration<?> serviceRegistration = serviceRegistrations.get(
			serviceRegistrations.size() - 1);

		String displayName = RandomTestUtil.randomString();

		serviceRegistration.setProperties(
			HashMapDictionaryBuilder.<String, Object>put(
				"jakarta.portlet.display-name", displayName
			).put(
				"jakarta.portlet.name", "modifiedserviceportlet"
			).build());

		Portlet portlet = _portletLocalService.getPortletById(
			"modifiedserviceportlet");

		Assert.assertEquals(displayName, portlet.getDisplayName());
		Assert.assertTrue(portlet.isReady());

		serviceRegistration.unregister();

		serviceRegistrations.remove(serviceRegistration);

		Assert.assertFalse(portlet.isReady());
	}

	@Test
	public void testPortletDisplayCategory() throws Exception {
		String displayCategory = RandomTestUtil.randomString();

		try {
			setUpPortlet(
				_internalClassTestPortlet,
				HashMapDictionaryBuilder.<String, Object>put(
					"com.liferay.portlet.display-category", displayCategory
				).build(),
				RandomTestUtil.randomString(), false);

			PortletCategory rootCategory1 = (PortletCategory)WebAppPool.get(
				_company1.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			PortletCategory portletCategory1 = rootCategory1.getCategory(
				displayCategory);

			Assert.assertEquals(displayCategory, portletCategory1.getName());
			Assert.assertEquals(
				"root//" + displayCategory, portletCategory1.getPath());

			PortletCategory rootCategory2 = (PortletCategory)WebAppPool.get(
				_company2.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			PortletCategory portletCategory2 = rootCategory2.getCategory(
				displayCategory);

			Assert.assertEquals(displayCategory, portletCategory2.getName());
			Assert.assertEquals(
				"root//" + displayCategory, portletCategory2.getPath());

			Company company = CompanyTestUtil.addCompany();

			try {
				PortletCategory rootCategory3 = (PortletCategory)WebAppPool.get(
					company.getCompanyId(), WebKeys.PORTLET_CATEGORY);

				PortletCategory portletCategory3 = rootCategory3.getCategory(
					displayCategory);

				Assert.assertEquals(
					displayCategory, portletCategory3.getName());
				Assert.assertEquals(
					"root//" + displayCategory, portletCategory3.getPath());
			}
			finally {
				_companyLocalService.deleteCompany(company);
			}
		}
		finally {
			for (ServiceRegistration<?> serviceRegistration :
					serviceRegistrations) {

				serviceRegistration.unregister();
			}

			serviceRegistrations.clear();
		}
	}

	@Test
	public void testPortletDisplayCategoryByCompany() throws Exception {
		String displayCategory = RandomTestUtil.randomString();

		try {
			setUpPortlet(
				_internalClassTestPortlet,
				HashMapDictionaryBuilder.<String, Object>put(
					"com.liferay.portlet.company", _company1.getCompanyId()
				).put(
					"com.liferay.portlet.display-category", displayCategory
				).build(),
				RandomTestUtil.randomString(), false);

			PortletCategory portletCategory1 = (PortletCategory)WebAppPool.get(
				_company1.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			Assert.assertNotNull(portletCategory1.getCategory(displayCategory));

			PortletCategory portletCategory2 = (PortletCategory)WebAppPool.get(
				_company2.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			Assert.assertNull(portletCategory2.getCategory(displayCategory));

			Company company = CompanyTestUtil.addCompany();

			try {
				PortletCategory portletCategory3 =
					(PortletCategory)WebAppPool.get(
						company.getCompanyId(), WebKeys.PORTLET_CATEGORY);

				Assert.assertNull(
					portletCategory3.getCategory(displayCategory));
			}
			finally {
				_companyLocalService.deleteCompany(company);
			}
		}
		finally {
			for (ServiceRegistration<?> serviceRegistration :
					serviceRegistrations) {

				serviceRegistration.unregister();
			}

			serviceRegistrations.clear();
		}
	}

	@Test
	public void testPortletDisplayCategoryWithNestedCategories()
		throws Exception {

		String childCategoryName = RandomTestUtil.randomString();
		String parentCategoryName = RandomTestUtil.randomString();

		String displayCategory = StringBundler.concat(
			parentCategoryName, StringPool.DOUBLE_SLASH, childCategoryName);

		try {
			setUpPortlet(
				_internalClassTestPortlet,
				HashMapDictionaryBuilder.<String, Object>put(
					"com.liferay.portlet.display-category", displayCategory
				).build(),
				RandomTestUtil.randomString(), false);

			PortletCategory rootCategory1 = (PortletCategory)WebAppPool.get(
				_company1.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			PortletCategory parentCategory1 = rootCategory1.getCategory(
				parentCategoryName);

			Assert.assertEquals(parentCategoryName, parentCategory1.getName());
			Assert.assertEquals(
				"root//" + parentCategoryName, parentCategory1.getPath());

			PortletCategory childCategory1 = parentCategory1.getCategory(
				childCategoryName);

			Assert.assertEquals(childCategoryName, childCategory1.getName());
			Assert.assertEquals(
				"root//" + displayCategory, childCategory1.getPath());

			PortletCategory rootCategory2 = (PortletCategory)WebAppPool.get(
				_company2.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			PortletCategory parentCategory2 = rootCategory2.getCategory(
				parentCategoryName);

			Assert.assertEquals(parentCategoryName, parentCategory2.getName());
			Assert.assertEquals(
				"root//" + parentCategoryName, parentCategory2.getPath());

			PortletCategory childCategory2 = parentCategory2.getCategory(
				childCategoryName);

			Assert.assertEquals(childCategoryName, childCategory2.getName());
			Assert.assertEquals(
				"root//" + displayCategory, childCategory2.getPath());

			Company company = CompanyTestUtil.addCompany();

			PortletCategory rootCategory3 = (PortletCategory)WebAppPool.get(
				company.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			PortletCategory parentCategory3 = rootCategory3.getCategory(
				parentCategoryName);

			Assert.assertEquals(parentCategoryName, parentCategory3.getName());
			Assert.assertEquals(
				"root//" + parentCategoryName, parentCategory3.getPath());

			PortletCategory childCategory3 = parentCategory3.getCategory(
				childCategoryName);

			Assert.assertEquals(childCategoryName, childCategory3.getName());
			Assert.assertEquals(
				"root//" + displayCategory, childCategory3.getPath());

			_companyLocalService.deleteCompany(company);
		}
		finally {
			for (ServiceRegistration<?> serviceRegistration :
					serviceRegistrations) {

				serviceRegistration.unregister();
			}

			serviceRegistrations.clear();
		}
	}

	@Test
	public void testPortletTrackerBundleStopCleanup() throws Exception {
		Assume.assumeFalse(PropsValues.DATABASE_PARTITION_ENABLED);

		Bundle bundle = FrameworkUtil.getBundle(PortletTrackerTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		Bundle testBundle = bundleContext.installBundle(
			"test-bundle-stop-cleanup-bundle",
			_createBundle("test-bundle-stop-cleanup-bundle"));

		try {
			testBundle.start();

			Portlet testBundleTestPortlet =
				PortletLocalServiceUtil.getPortletById(
					TestBundleActivator.TEST_BUNDLE_TEST_PORTLET_NAME);

			Assert.assertNotNull(testBundleTestPortlet);
		}
		finally {
			testBundle.uninstall();
		}
	}

	@Test
	public void testPortletTrackerRegistrationCompanyScope() throws Exception {
		try {
			String displayCategory = RandomTestUtil.randomString();
			String portletName = RandomTestUtil.randomString();

			setUpPortlet(
				_internalClassTestPortlet,
				HashMapDictionaryBuilder.<String, Object>put(
					"com.liferay.portlet.company", _company1.getCompanyId()
				).put(
					"com.liferay.portlet.display-category", displayCategory
				).build(),
				portletName, false);

			PortletCategory portletCategory1 = (PortletCategory)WebAppPool.get(
				_company1.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			PortletCategory companyScopePortletCategory =
				portletCategory1.getCategory(displayCategory);

			Set<String> portletIds =
				companyScopePortletCategory.getPortletIds();

			Assert.assertTrue(
				portletIds.toString(), portletIds.contains(portletName));

			PortletCategory portletCategory2 = (PortletCategory)WebAppPool.get(
				_company2.getCompanyId(), WebKeys.PORTLET_CATEGORY);

			Assert.assertNull(portletCategory2.getCategory(displayCategory));
		}
		finally {
			for (ServiceRegistration<?> serviceRegistration :
					serviceRegistrations) {

				serviceRegistration.unregister();
			}

			serviceRegistrations.clear();
		}
	}

	@Test
	public void testPortletTrackerRegistrationUsingPortletClassName()
		throws Exception {

		Assume.assumeFalse(PropsValues.DATABASE_PARTITION_ENABLED);

		_testPortletTrackerRegistration(
			"com_liferay_portal_osgi_web_portlet_container_test_" +
				"PortletTrackerTest_InternalClassTestPortlet");
	}

	@Test
	public void testPortletTrackerRegistrationUsingPortletNameWithDollar()
		throws Exception {

		Assume.assumeFalse(PropsValues.DATABASE_PARTITION_ENABLED);

		_testPortletTrackerRegistration("dollar$portlet", "dollar_portlet");
	}

	@Test
	public void testPortletTrackerRegistrationUsingPortletNameWithDot()
		throws Exception {

		Assume.assumeFalse(PropsValues.DATABASE_PARTITION_ENABLED);

		_testPortletTrackerRegistration("dot.portlet", "dot_portlet");
	}

	@Test
	public void testPortletTrackerRegistrationUsingPortletNameWithHyphen()
		throws Exception {

		Assume.assumeFalse(PropsValues.DATABASE_PARTITION_ENABLED);

		_testPortletTrackerRegistration("hyphen-portlet", "hyphenportlet");
	}

	@Test
	public void testPortletTrackerRegistrationUsingPortletNameWithSpace()
		throws Exception {

		Assume.assumeFalse(PropsValues.DATABASE_PARTITION_ENABLED);

		_testPortletTrackerRegistration("space portlet", "spaceportlet");
	}

	@Test
	public void testPortletTrackerRegistrationUsingSimpleName()
		throws Exception {

		Assume.assumeFalse(PropsValues.DATABASE_PARTITION_ENABLED);

		_testPortletTrackerRegistration("simplename", "simplename");
	}

	public static class TestBundleActivator implements BundleActivator {

		public static final String TEST_BUNDLE_TEST_PORTLET_NAME =
			"TEST_BUNDLE_TEST_PORTLET_NAME";

		@Override
		public void start(BundleContext bundleContext) throws Exception {
			bundleContext.registerService(
				jakarta.portlet.Portlet.class,
				(jakarta.portlet.Portlet)ProxyUtil.newProxyInstance(
					jakarta.portlet.Portlet.class.getClassLoader(),
					new Class<?>[] {jakarta.portlet.Portlet.class},
					(proxy, method, args) -> method.getDefaultValue()),
				MapUtil.singletonDictionary(
					"jakarta.portlet.name", TEST_BUNDLE_TEST_PORTLET_NAME));
		}

		@Override
		public void stop(BundleContext bundleContext) {
		}

	}

	private void _assertPortletDeployed(Company company, String portletId) {
		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					company.getCompanyId())) {

			Map<String, Portlet> portlets =
				_portletLocalService.loadGetPortletsMap(company.getCompanyId());

			Assert.assertTrue(
				portlets.toString(), portlets.containsKey(portletId));

			Assert.assertNotNull(
				_portletLocalService.getPortletById(portletId));
		}
	}

	private void _assertPortletNotDeployed(Company company, String portletId) {
		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					company.getCompanyId())) {

			Map<String, Portlet> portlets =
				_portletLocalService.loadGetPortletsMap(company.getCompanyId());

			Assert.assertFalse(
				portlets.toString(), portlets.containsKey(portletId));

			if (PropsValues.DATABASE_PARTITION_ENABLED) {
				Assert.assertNull(
					_portletLocalService.getPortletById(portletId));
			}
			else {
				Assert.assertNotNull(
					_portletLocalService.getPortletById(portletId));
			}
		}
	}

	private InputStream _createBundle(String bundleSymbolicName)
		throws Exception {

		try (UnsyncByteArrayOutputStream unsyncByteArrayOutputStream =
				new UnsyncByteArrayOutputStream()) {

			try (JarOutputStream jarOutputStream = new JarOutputStream(
					unsyncByteArrayOutputStream)) {

				_writeManifest(
					bundleSymbolicName, jarOutputStream,
					TestBundleActivator.class);

				_writeClasses(jarOutputStream, TestBundleActivator.class);
			}

			return new UnsyncByteArrayInputStream(
				unsyncByteArrayOutputStream.unsafeGetByteArray(), 0,
				unsyncByteArrayOutputStream.size());
		}
	}

	private void _testPortletIsAvailable(String expectedPortletId)
		throws Exception {

		Portlet registeredLiferayPortlet =
			PortletLocalServiceUtil.getPortletById(expectedPortletId);

		Assert.assertNotNull(registeredLiferayPortlet);

		LayoutTestUtil.addPortletToLayout(
			TestPropsValues.getUserId(), layout, expectedPortletId, "column-1",
			new HashMap<String, String[]>());

		PortletURL portletURL = PortletURLFactoryUtil.create(
			PortletContainerTestUtil.getHttpServletRequest(group, layout),
			expectedPortletId, layout.getPlid(), PortletRequest.RENDER_PHASE);

		PortletContainerTestUtil.Response response =
			PortletContainerTestUtil.request(portletURL.toString());

		Assert.assertEquals(200, response.getCode());

		Assert.assertTrue(_internalClassTestPortlet.isCalledRender());

		_internalClassTestPortlet.reset();
	}

	private void _testPortletTrackerRegistration(String expectedPortletId)
		throws Exception {

		// Register portlet using class name

		registerService(
			jakarta.portlet.Portlet.class, _internalClassTestPortlet, null);

		_testPortletIsAvailable(expectedPortletId);
	}

	private void _testPortletTrackerRegistration(
			String givenPortletId, String expectedPortletId)
		throws Exception {

		// Register portlet using actual portlet ID

		setUpPortlet(
			_internalClassTestPortlet, new HashMapDictionary<String, Object>(),
			givenPortletId, false);

		_testPortletIsAvailable(expectedPortletId);
	}

	private void _writeClasses(
			JarOutputStream jarOutputStream, Class<?>... classes)
		throws IOException {

		for (Class<?> clazz : classes) {
			String className = clazz.getName();

			String path = StringUtil.replace(
				className, CharPool.PERIOD, CharPool.SLASH);

			String resourcePath = path.concat(".class");

			jarOutputStream.putNextEntry(new ZipEntry(resourcePath));

			ClassLoader classLoader = clazz.getClassLoader();

			StreamUtil.transfer(
				classLoader.getResourceAsStream(resourcePath), jarOutputStream,
				false);

			jarOutputStream.closeEntry();
		}
	}

	private void _writeManifest(
			String bundleSymbolicName, JarOutputStream jarOutputStream,
			Class<?> bundleActivatorClass)
		throws IOException {

		Manifest manifest = new Manifest();

		Attributes attributes = manifest.getMainAttributes();

		attributes.putValue(
			Constants.BUNDLE_ACTIVATOR, bundleActivatorClass.getName());
		attributes.putValue(Constants.BUNDLE_MANIFESTVERSION, "2");
		attributes.putValue(Constants.BUNDLE_SYMBOLICNAME, bundleSymbolicName);
		attributes.putValue(Constants.BUNDLE_VERSION, "1.0.0");
		attributes.putValue(
			Constants.IMPORT_PACKAGE,
			"com.liferay.portal.kernel.util,jakarta.portlet," +
				"org.osgi.framework");

		attributes.putValue("Manifest-Version", "2");

		jarOutputStream.putNextEntry(new ZipEntry(JarFile.MANIFEST_NAME));

		manifest.write(jarOutputStream);

		jarOutputStream.closeEntry();
	}

	private static Company _company1;
	private static Company _company2;
	private static SafeCloseable _safeCloseable;

	@Inject
	private CompanyLocalService _companyLocalService;

	private final InternalClassTestPortlet _internalClassTestPortlet =
		new InternalClassTestPortlet();

	@Inject
	private PortletLocalService _portletLocalService;

	private class InternalClassTestPortlet extends TestPortlet {

		@Override
		public void render(
				RenderRequest renderRequest, RenderResponse renderResponse)
			throws IOException, PortletException {

			super.render(renderRequest, renderResponse);

			PrintWriter printWriter = renderResponse.getWriter();

			Class<?> clazz = getClass();

			printWriter.write(clazz.getName());

			printWriter.write(getPortletName());
		}

	}

}