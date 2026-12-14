/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.importer;

import com.liferay.fragment.importer.FragmentsImportStrategy;
import com.liferay.fragment.importer.FragmentsImporterResultEntry;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.processor.FragmentEntryProcessorRegistry;
import com.liferay.fragment.service.FragmentCollectionLocalServiceWrapper;
import com.liferay.fragment.service.FragmentCollectionServiceWrapper;
import com.liferay.fragment.service.FragmentEntryLocalServiceWrapper;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.File;
import java.io.FileOutputStream;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author Shuyang Zhou
 */
public class FragmentsImporterImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_fragmentsImporterImpl, "_jsonFactory", new JSONFactoryImpl());
		ReflectionTestUtil.setFieldValue(
			_fragmentsImporterImpl, "_portletResourcePermission",
			ProxyFactory.newDummyInstance(PortletResourcePermission.class));
	}

	@Test
	public void testImportFragmentEntries() throws Exception {
		File file1 = _createZipFile(
			Collections.singletonMap(
				"fragment-1/fragment.json",
				"{\"name\": \"Fragment 1\", \"type\": \"react\"}"));
		File file2 = _createZipFile(
			Collections.singletonMap(
				"fragment-2/fragment.json",
				"{\"name\": \"Fragment 2\", \"type\": \"react\"}"));

		AtomicReference<List<FragmentsImporterResultEntry>>
			fragmentsImporterResultEntriesAtomicReference =
				new AtomicReference<>();

		ReflectionTestUtil.setFieldValue(
			_fragmentsImporterImpl, "_fragmentCollectionService",
			new FragmentCollectionServiceWrapper() {

				@Override
				public FragmentCollection fetchFragmentCollection(
					long fragmentCollectionId) {

					return ProxyFactory.newDummyInstance(
						FragmentCollection.class);
				}

			});
		ReflectionTestUtil.setFieldValue(
			_fragmentsImporterImpl, "_fragmentEntryLocalService",
			new FragmentEntryLocalServiceWrapper() {

				@Override
				public FragmentEntry fetchFragmentEntry(
					long groupId, String fragmentEntryKey) {

					return null;
				}

			});
		ReflectionTestUtil.setFieldValue(
			_fragmentsImporterImpl, "_fragmentEntryProcessorRegistry",
			ProxyUtil.newProxyInstance(
				FragmentEntryProcessorRegistry.class.getClassLoader(),
				new Class<?>[] {FragmentEntryProcessorRegistry.class},
				(proxy, method, arguments) -> {
					if (fragmentsImporterResultEntriesAtomicReference.
							compareAndSet(null, Collections.emptyList())) {

						fragmentsImporterResultEntriesAtomicReference.set(
							_importFragmentEntries(file2));
					}

					throw new PortalException();
				}));

		Assert.assertEquals(
			Arrays.asList("Fragment 1"),
			_getNames(_importFragmentEntries(file1)));
		Assert.assertEquals(
			Arrays.asList("Fragment 2"),
			_getNames(fragmentsImporterResultEntriesAtomicReference.get()));
	}

	@Test
	public void testValidateFragmentEntries() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_fragmentsImporterImpl, "_fragmentCollectionLocalService",
			new FragmentCollectionLocalServiceWrapper() {

				@Override
				public FragmentCollection fetchFragmentCollection(
					long groupId, String fragmentCollectionKey) {

					return null;
				}

			});
		ReflectionTestUtil.setFieldValue(
			_fragmentsImporterImpl, "_fragmentEntryLocalService",
			new FragmentEntryLocalServiceWrapper() {

				@Override
				public FragmentEntry fetchFragmentEntry(
					long groupId, String fragmentEntryKey) {

					if (Objects.equals(fragmentEntryKey, "fragment-1")) {
						return ProxyFactory.newDummyInstance(
							FragmentEntry.class);
					}

					return null;
				}

			});

		Assert.assertFalse(
			_fragmentsImporterImpl.validateFragmentEntries(
				RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
				RandomTestUtil.randomLong(),
				_createZipFile(
					HashMapBuilder.put(
						"collection-1/collection.json",
						"{\"name\": \"" + RandomTestUtil.randomString() + "\"}"
					).put(
						"collection-1/fragment-1/fragment.json",
						"{\"name\": \"" + RandomTestUtil.randomString() + "\"}"
					).build())));
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private File _createZipFile(Map<String, String> entries) throws Exception {
		File file = temporaryFolder.newFile();

		try (ZipOutputStream zipOutputStream = new ZipOutputStream(
				new FileOutputStream(file))) {

			for (Map.Entry<String, String> entry : entries.entrySet()) {
				zipOutputStream.putNextEntry(new ZipEntry(entry.getKey()));

				String value = entry.getValue();

				zipOutputStream.write(value.getBytes());

				zipOutputStream.closeEntry();
			}
		}

		return file;
	}

	private List<String> _getNames(
		List<FragmentsImporterResultEntry> fragmentsImporterResultEntries) {

		return TransformUtil.transform(
			fragmentsImporterResultEntries,
			FragmentsImporterResultEntry::getName);
	}

	private List<FragmentsImporterResultEntry> _importFragmentEntries(File file)
		throws Exception {

		return _fragmentsImporterImpl.importFragmentEntries(
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomLong(), file,
			FragmentsImportStrategy.DO_NOT_OVERWRITE, false);
	}

	private final FragmentsImporterImpl _fragmentsImporterImpl =
		new FragmentsImporterImpl();

}