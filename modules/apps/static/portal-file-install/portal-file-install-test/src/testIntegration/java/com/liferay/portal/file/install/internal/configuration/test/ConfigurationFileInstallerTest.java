/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.file.install.internal.configuration.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.file.install.FileInstaller;
import com.liferay.portal.file.install.properties.ConfigurationProperties;
import com.liferay.portal.file.install.properties.TypedProperties;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.instance.PortalInstancePool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.File;
import java.io.FileReader;
import java.io.Reader;
import java.io.StringWriter;

import java.nio.file.Files;

import java.util.Dictionary;
import java.util.Objects;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * @author Tina Tian
 */
@RunWith(Arquillian.class)
public class ConfigurationFileInstallerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testCanTransformURL() {
		Bundle bundle = FrameworkUtil.getBundle(
			ConfigurationFileInstallerTest.class);

		try (ServiceTrackerList<FileInstaller> serviceTrackerList =
				ServiceTrackerListFactory.open(
					bundle.getBundleContext(), FileInstaller.class)) {

			FileInstaller configurationFileInstaller = null;

			for (FileInstaller fileInstaller : serviceTrackerList.toList()) {
				Class<?> clazz = fileInstaller.getClass();

				if (Objects.equals(
						clazz.getName(),
						"com.liferay.portal.file.install.internal." +
							"configuration.ConfigurationFileInstaller")) {

					configurationFileInstaller = fileInstaller;

					break;
				}
			}

			Assert.assertNotNull(configurationFileInstaller);

			File configFile = new File(
				PropsValues.MODULE_FRAMEWORK_CONFIGS_DIR, "test.config");

			Assert.assertTrue(
				StringBundler.concat(
					"Configuration file ", configFile, " which is in ",
					PropsValues.MODULE_FRAMEWORK_CONFIGS_DIR,
					" folder should transformed by ConfigurationFileInstaller"),
				configurationFileInstaller.canTransformURL(configFile));

			configFile = new File(
				PropsValues.MODULE_FRAMEWORK_MODULES_DIR, "test.config");

			Assert.assertFalse(
				StringBundler.concat(
					"Configuration file ", configFile, " which is not in ",
					PropsValues.MODULE_FRAMEWORK_CONFIGS_DIR,
					" folder should not be transformed by ",
					"ConfigurationFileInstaller"),
				configurationFileInstaller.canTransformURL(configFile));
		}
	}

	@Test
	public void testGetCompanyId() throws PortalException {
		if (!PropsValues.DATABASE_PARTITION_ENABLED) {
			return;
		}

		Bundle bundle = FrameworkUtil.getBundle(
			ConfigurationFileInstallerTest.class);

		String fileName = RandomTestUtil.randomString();

		try (ServiceTrackerList<FileInstaller> serviceTrackerList =
				ServiceTrackerListFactory.open(
					bundle.getBundleContext(), FileInstaller.class)) {

			FileInstaller configurationFileInstaller = null;

			for (FileInstaller fileInstaller : serviceTrackerList.toList()) {
				Class<?> clazz = fileInstaller.getClass();

				if (Objects.equals(
						clazz.getName(),
						"com.liferay.portal.file.install.internal." +
							"configuration.ConfigurationFileInstaller")) {

					configurationFileInstaller = fileInstaller;

					break;
				}
			}

			Assert.assertNotNull(configurationFileInstaller);

			long companyId = ReflectionTestUtil.invoke(
				configurationFileInstaller, "_getCompanyId",
				new Class<?>[] {Dictionary.class, String.class},
				HashMapDictionaryBuilder.put(
					"companyId", TestPropsValues.getCompanyId()
				).build(),
				fileName);

			Assert.assertEquals(TestPropsValues.getCompanyId(), companyId);

			companyId = ReflectionTestUtil.invoke(
				configurationFileInstaller, "_getCompanyId",
				new Class<?>[] {Dictionary.class, String.class},
				HashMapDictionaryBuilder.put(
					"companyId", TestPropsValues.getCompanyId()
				).put(
					"groupId", TestPropsValues.getGroupId()
				).build(),
				fileName);

			Assert.assertEquals(TestPropsValues.getCompanyId(), companyId);

			ReflectionTestUtil.invoke(
				configurationFileInstaller, "_getCompanyId",
				new Class<?>[] {Dictionary.class, String.class},
				HashMapDictionaryBuilder.put(
					"groupId", TestPropsValues.getGroupId()
				).build(),
				fileName);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			Assert.assertEquals(
				StringBundler.concat(
					"Unable to process group scoped configuration ", fileName,
					" because required property \"companyId\" is missing"),
				illegalArgumentException.getMessage());
		}
	}

	@Test
	public void testReplacePortableIdentifiers() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(
			ConfigurationFileInstallerTest.class);

		try (ServiceTrackerList<FileInstaller> serviceTrackerList =
				ServiceTrackerListFactory.open(
					bundle.getBundleContext(), FileInstaller.class)) {

			FileInstaller configurationFileInstaller = null;

			for (FileInstaller fileInstaller : serviceTrackerList.toList()) {
				Class<?> clazz = fileInstaller.getClass();

				if (Objects.equals(
						clazz.getName(),
						"com.liferay.portal.file.install.internal." +
							"configuration.ConfigurationFileInstaller")) {

					configurationFileInstaller = fileInstaller;

					break;
				}
			}

			Assert.assertNotNull(configurationFileInstaller);

			String webId = PortalInstancePool.getWebId(
				TestPropsValues.getCompanyId());

			File file = _addFile(
				StringBundler.concat("companyWebId=\"", webId, "\""));

			ConfigurationProperties configurationProperties =
				_replacePortableIdentifiers(configurationFileInstaller, file);

			Assert.assertEquals(
				TestPropsValues.getCompanyId(),
				configurationProperties.get("companyId"));
			Assert.assertNull(configurationProperties.get("companyWebId"));
			Assert.assertEquals(
				_toString(configurationProperties),
				Files.readString(file.toPath()));

			Group group = _groupLocalService.getGroup(
				TestPropsValues.getGroupId());

			file = _addFile(
				StringBundler.concat(
					"groupKey=\"", webId, "--", group.getGroupKey(), "\""));

			configurationProperties = _replacePortableIdentifiers(
				configurationFileInstaller, file);

			Assert.assertEquals(
				TestPropsValues.getCompanyId(),
				configurationProperties.get("companyId"));
			Assert.assertEquals(
				group.getGroupId(), configurationProperties.get("groupId"));
			Assert.assertNull(configurationProperties.get("groupKey"));
			Assert.assertEquals(
				_toString(configurationProperties),
				Files.readString(file.toPath()));

			String groupKey = RandomTestUtil.randomString();

			file = _addFile(
				StringBundler.concat(
					"groupKey=\"", webId, "--", groupKey, "\""));

			try {
				_replacePortableIdentifiers(configurationFileInstaller, file);

				Assert.fail();
			}
			catch (IllegalArgumentException illegalArgumentException) {
				Assert.assertEquals(
					StringBundler.concat(
						"Unable to process ", file.getName(),
						" because group key ", groupKey,
						" does not exist for company ID ",
						TestPropsValues.getCompanyId()),
					illegalArgumentException.getMessage());
			}

			String content = StringBundler.concat(
				"companyWebId=\"", webId, "\"");

			file = _addFile(content);

			file.setReadOnly();

			configurationProperties = _replacePortableIdentifiers(
				configurationFileInstaller, file);

			Assert.assertEquals(
				TestPropsValues.getCompanyId(),
				configurationProperties.get("companyId"));

			Assert.assertEquals(content, Files.readString(file.toPath()));
		}
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private File _addFile(String content) throws Exception {
		File file = temporaryFolder.newFile(
			RandomTestUtil.randomString() + ".config");

		Files.writeString(file.toPath(), content);

		return file;
	}

	private ConfigurationProperties _replacePortableIdentifiers(
			FileInstaller configurationFileInstaller, File file)
		throws Exception {

		ConfigurationProperties configurationProperties = new TypedProperties();

		try (Reader reader = new FileReader(file)) {
			configurationProperties.load(reader);
		}

		ReflectionTestUtil.invoke(
			configurationFileInstaller, "_replacePortableIdentifiers",
			new Class<?>[] {ConfigurationProperties.class, File.class},
			configurationProperties, file);

		return configurationProperties;
	}

	private String _toString(ConfigurationProperties configurationProperties)
		throws Exception {

		StringWriter stringWriter = new StringWriter();

		configurationProperties.save(stringWriter);

		return stringWriter.toString();
	}

	@Inject
	private GroupLocalService _groupLocalService;

}