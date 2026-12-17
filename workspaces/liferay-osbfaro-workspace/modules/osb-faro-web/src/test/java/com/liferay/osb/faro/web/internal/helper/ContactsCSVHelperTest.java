/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.helper;

import com.liferay.document.library.kernel.model.DLFileVersion;
import com.liferay.document.library.kernel.service.DLFileVersionLocalService;
import com.liferay.osb.faro.constants.ContactsConstants;
import com.liferay.osb.faro.engine.client.model.DataSourceField;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import java.nio.charset.StandardCharsets;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Eudaldo Alonso
 */
public class ContactsCSVHelperTest {

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_dlFileVersionLocalService.getDLFileVersion(_FILE_VERSION_ID)
		).thenReturn(
			_dlFileVersion
		);

		Mockito.when(
			_dlFileVersion.getRepositoryId()
		).thenReturn(
			_REPOSITORY_ID
		);

		ReflectionTestUtils.setField(
			_contactsCSVHelper, "_dlFileVersionLocalService",
			_dlFileVersionLocalService);

		ReflectionTestUtils.setField(
			_contactsCSVHelper, "_portletFileRepository",
			_portletFileRepository);
	}

	@Test
	public void testGetDataSourceFields() throws Exception {
		String name = RandomTestUtil.randomString();
		String value = RandomTestUtil.randomString();

		String csv = name + StringPool.NEW_LINE + value;

		Mockito.when(
			_dlFileVersion.getContentStream(false)
		).thenReturn(
			new UnsyncByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8))
		);

		_setUpPortletRepository(_REPOSITORY_ID);

		List<DataSourceField> dataSourceFields =
			_contactsCSVHelper.getDataSourceFields(
				_GROUP_ID, _FILE_VERSION_ID, null, 1, true);

		DataSourceField dataSourceField = dataSourceFields.getFirst();

		Assert.assertEquals(name, dataSourceField.getName());
		Assert.assertEquals(
			Collections.singletonList(value), dataSourceField.getValues());

		Assert.assertEquals(
			dataSourceFields.toString(), 1, dataSourceFields.size());
	}

	@Test
	public void testGetDataSourceFieldsWithFileVersionOfAnotherRepository()
		throws Exception {

		_setUpPortletRepository(RandomTestUtil.randomLong());

		List<DataSourceField> dataSourceFields =
			_contactsCSVHelper.getDataSourceFields(
				_GROUP_ID, _FILE_VERSION_ID, null, 1, true);

		Assert.assertEquals(
			dataSourceFields.toString(), 0, dataSourceFields.size());

		Mockito.verify(
			_dlFileVersion, Mockito.never()
		).getContentStream(
			Mockito.anyBoolean()
		);
	}

	@Test
	public void testGetNextHeaderName() {
		String header = RandomTestUtil.randomString();
		Map<String, Integer> headerIndexes = new HashMap<>();
		Set<String> previousHeaders = new HashSet<>();

		Assert.assertEquals(
			header,
			_contactsCSVHelper.getNextHeaderName(
				header, headerIndexes, previousHeaders));

		previousHeaders.add(header);

		Assert.assertEquals(
			header + " (2)",
			_contactsCSVHelper.getNextHeaderName(
				header, headerIndexes, previousHeaders));

		previousHeaders.add(header + " (2)");
		previousHeaders.add(header + " (3)");

		Assert.assertEquals(
			header + " (4)",
			_contactsCSVHelper.getNextHeaderName(
				header, headerIndexes, previousHeaders));

		Assert.assertEquals(Integer.valueOf(4), headerIndexes.get(header));
	}

	private void _setUpPortletRepository(long repositoryId) throws Exception {
		Mockito.when(
			_portletFileRepository.getPortletRepository(
				_GROUP_ID, ContactsConstants.SERVICE_NAME)
		).thenReturn(
			_repository
		);

		Mockito.when(
			_repository.getRepositoryId()
		).thenReturn(
			repositoryId
		);
	}

	private static final long _FILE_VERSION_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final long _REPOSITORY_ID = RandomTestUtil.randomLong();

	private final ContactsCSVHelper _contactsCSVHelper =
		new ContactsCSVHelper();
	private final DLFileVersion _dlFileVersion = Mockito.mock(
		DLFileVersion.class);
	private final DLFileVersionLocalService _dlFileVersionLocalService =
		Mockito.mock(DLFileVersionLocalService.class);
	private final PortletFileRepository _portletFileRepository = Mockito.mock(
		PortletFileRepository.class);
	private final Repository _repository = Mockito.mock(Repository.class);

}