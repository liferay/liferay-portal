/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.engine.thread.local.BatchEngineThreadLocal;
import com.liferay.change.tracking.configuration.CTSettingsConfiguration;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.fragment.configuration.FragmentEntryVersionConfiguration;
import com.liferay.fragment.configuration.FragmentServiceConfiguration;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.constants.FragmentPortletKeys;
import com.liferay.fragment.exception.DuplicateFragmentEntryExternalReferenceCodeException;
import com.liferay.fragment.exception.FragmentEntryPreviewFileEntryIdException;
import com.liferay.fragment.exception.NoSuchEntryException;
import com.liferay.fragment.exception.RequiredFragmentEntryException;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.model.FragmentEntryVersion;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.fragment.test.util.FragmentEntryTestUtil;
import com.liferay.fragment.test.util.FragmentTestUtil;
import com.liferay.fragment.util.comparator.FragmentEntryCreateDateComparator;
import com.liferay.fragment.util.comparator.FragmentEntryNameComparator;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.CentralizedThreadLocal;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepositoryUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.sql.Timestamp;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Kyle Miho
 */
@RunWith(Arquillian.class)
public class FragmentEntryLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_fragmentCollection = FragmentTestUtil.addFragmentCollection(
			_group.getGroupId());

		_updatedFragmentCollection = FragmentTestUtil.addFragmentCollection(
			_group.getGroupId());
	}

	@Test
	public void testAddFragmentEntry() throws Exception {
		_testAddFragmentEntry();
		_testAddFragmentEntryWithExistingExternalReferenceCode();
		_testAddFragmentEntryWithFragmentEntryKeyNameCssHtmlJsConfigurationPreviewFileEntryIdTypeAndStatus();
		_testAddFragmentEntryWithFragmentEntryKeyNameCssHtmlJsPreviewFileEntryIdAndStatus();
		_testAddFragmentEntryWithFragmentEntryKeyNameCssHtmlJsPreviewFileEntryIdTypeAndStatus();
		_testAddFragmentEntryWithFragmentEntryKeyNameCssHtmlJsTypeAndStatus();
		_testAddFragmentEntryWithFragmentEntryKeyNamePreviewFileEntryIdTypeAndStatus();
		_testAddFragmentEntryWithHtmlWithAmpersand();
		_testAddFragmentEntryWithInputType();
		_testAddFragmentEntryWithNameCssHtmlJsAndStatus();
		_testAddFragmentEntryWithNameCssHtmlJsPreviewFileEntryIdAndStatus();
		_testAddFragmentEntryWithNameCssHtmlJsPreviewFileEntryIdTypeAndStatus();
		_testAddFragmentEntryWithNameCssHtmlJsTypeAndStatus();
	}

	@Test
	public void testCopyFragmentEntry() throws Exception {
		_testCopyFragmentEntry();
		_testCopyFragmentEntryToDifferentCollection();
		_testCopyFragmentEntryWithFragmentCollectionResourcesFromDifferentGroup();
		_testCopyFragmentEntryWithInputType();
	}

	@Test
	@TestInfo("LPD-119425")
	public void testDeleteFragmentEntry() throws Exception {
		_testDeleteFragmentEntry();
		_testDeleteFragmentEntryByExternalReferenceCode();
		_testDeleteFragmentEntryDraftByExternalReferenceCode();
		_testDeleteFragmentEntryInUse();
		_testDeleteFragmentEntryNonexistentByExternalReferenceCode();
	}

	@Test
	public void testFetchFragmentEntry() throws Exception {
		_testFetchFragmentEntryByFragmentEntryId();
		_testFetchFragmentEntryByGroupIdAndFragmentEntryKey();
	}

	@Test
	public void testGenerateFragmentEntryKey() throws Exception {
		_fragmentEntryLocalService.addFragmentEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			_fragmentCollection.getFragmentCollectionId(), "test-key",
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), false,
			"{fieldSets: []}", null, 0, false, false,
			FragmentConstants.TYPE_COMPONENT, null,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		String fragmentEntryKey =
			_fragmentEntryLocalService.generateFragmentEntryKey(
				_group.getGroupId(), "Test Key");

		Assert.assertEquals("test-key-0", fragmentEntryKey);
	}

	@Test
	public void testGetDraft() throws Exception {
		FragmentEntry fragmentEntry =
			FragmentEntryTestUtil.addFragmentEntryByStatus(
				_fragmentCollection.getFragmentCollectionId(),
				WorkflowConstants.STATUS_APPROVED);

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry);

		Assert.assertEquals(
			WorkflowConstants.STATUS_DRAFT, draftFragmentEntry.getStatus());
	}

	@Test
	public void testGetFragmentEntries() throws Exception {
		_testGetFragmentEntriesByFragmentCollectionId();
		_testGetFragmentEntriesByGroupIdFragmentCollectionIdAndNameOrderByCreateDateComparator();
		_testGetFragmentEntriesByGroupIdFragmentCollectionIdAndNameOrderByNameComparator();
		_testGetFragmentEntriesByGroupIdFragmentCollectionIdAndStatus();
	}

	@Test
	public void testMoveFragmentEntry() throws Exception {
		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		FragmentCollection targetFragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		fragmentEntry = _fragmentEntryLocalService.moveFragmentEntry(
			fragmentEntry.getFragmentEntryId(),
			targetFragmentCollection.getFragmentCollectionId());

		Assert.assertEquals(
			targetFragmentCollection.getFragmentCollectionId(),
			fragmentEntry.getFragmentCollectionId());

		_testMoveFragmentEntryWithDraft();
	}

	@Test
	@TestInfo("LPD-122242")
	public void testPublishDraft() throws Exception {
		_testPublishDraftWithPreviewFileEntryId();
	}

	@Test
	@TestInfo({"LPD-75909", "LPD-98882", "LPD-115706", "LPD-122242"})
	public void testUpdateFragmentEntry() throws Exception {
		_testUpdateFragmentEntryFragmentCollectionId();
		_testUpdateFragmentEntryName();
		_testUpdateFragmentEntryNameCssHtmlJsConfigurationAndStatus();
		_testUpdateFragmentEntryNameCssHtmlJsConfigurationPreviewFileEntryIdAndStatus();
		_testUpdateFragmentEntryPreviewFileEntryId();
		_testUpdateFragmentEntryPreviewFileEntryIdWithPreviewFileEntryFromPublishedFragmentEntry();
		_testUpdateFragmentEntryVersions();
		_testUpdateFragmentEntryVersionsWithMaximumVersionsPerEntryDisabled();
		_testUpdateFragmentEntryWithCacheable();
		_testUpdateFragmentEntryWithHtmlWithAmpersand();
		_testUpdateFragmentEntryWithPreviewFileEntryFromDifferentGroup();
		_testUpdateFragmentEntryWithPreviewFileEntryId();
		_testUpdateFragmentEntryWithPropagateChanges();
	}

	private DepotEntry _addDesignLibraryDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			Collections.emptyMap(), DepotConstants.TYPE_DESIGN_LIBRARY,
			ServiceContextTestUtil.getServiceContext());
	}

	private FragmentEntry _addFragmentEntry(long groupId) throws Exception {
		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(groupId);

		return FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId());
	}

	private FragmentEntryLink _addFragmentEntryLink(
			FragmentEntry fragmentEntry, Layout layout,
			long segmentsExperienceId)
		throws Exception {

		FragmentEntryLink fragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				null, fragmentEntry.getCss(), fragmentEntry.getConfiguration(),
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), layout.getGroupId()),
				fragmentEntry.getHtml(), fragmentEntry.getJs(), layout,
				fragmentEntry.getFragmentEntryKey(), fragmentEntry.getType(),
				null, 0, segmentsExperienceId);

		Assert.assertEquals(
			fragmentEntry.getHtml(), fragmentEntryLink.getHtml());

		return fragmentEntryLink;
	}

	private void _assertCopyFragmentEntry(
		FragmentEntry fragmentEntry, FragmentEntry copyFragmentEntry) {

		Assert.assertEquals(
			fragmentEntry.getGroupId(), copyFragmentEntry.getGroupId());
		Assert.assertEquals(
			fragmentEntry.getName() + " (Copy)", copyFragmentEntry.getName());
		Assert.assertEquals(fragmentEntry.getCss(), copyFragmentEntry.getCss());
		Assert.assertEquals(
			fragmentEntry.getHtml(), copyFragmentEntry.getHtml());
		Assert.assertEquals(fragmentEntry.getJs(), copyFragmentEntry.getJs());
		Assert.assertEquals(
			fragmentEntry.getStatus(), copyFragmentEntry.getStatus());
		Assert.assertEquals(
			fragmentEntry.getType(), copyFragmentEntry.getType());
	}

	private void _assertFragmentEntryLinksHTML(
		String expectedHtml, long... fragmentEntryLinkIds) {

		for (long fragmentEntryLinkId : fragmentEntryLinkIds) {
			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
					fragmentEntryLinkId);

			Assert.assertEquals(expectedHtml, fragmentEntryLink.getHtml());
		}
	}

	private void _assertUpdateFragmentEntryVersions(
		FragmentEntry fragmentEntry, String expectedName, int expectedSize) {

		List<FragmentEntryVersion> fragmentEntryVersions =
			_fragmentEntryLocalService.getVersions(fragmentEntry);

		Assert.assertEquals(
			fragmentEntryVersions.toString(), expectedSize,
			fragmentEntryVersions.size());

		if (expectedName != null) {
			for (FragmentEntryVersion fragmentEntryVersion :
					fragmentEntryVersions) {

				Assert.assertEquals(
					expectedName, fragmentEntryVersion.getName());
			}
		}
	}

	private void _deleteFragmentEntry(
			boolean batchImportInProcess, FragmentEntry fragmentEntry,
			boolean layoutDataDeletionImportInProcess)
		throws Exception {

		try (SafeCloseable safeCloseable1 =
				BatchEngineThreadLocal.setBatchImportInProcessWithSafeCloseable(
					batchImportInProcess);
			SafeCloseable safeCloseable2 =
				_setLayoutDataDeletionImportInProcessWithSafeCloseable(
					layoutDataDeletionImportInProcess)) {

			_fragmentEntryLocalService.deleteFragmentEntry(fragmentEntry);
		}
	}

	private String _read(String fileName) throws Exception {
		return new String(
			FileUtil.getBytes(getClass(), "dependencies/" + fileName));
	}

	private SafeCloseable
		_setLayoutDataDeletionImportInProcessWithSafeCloseable(
			boolean layoutDataDeletionImportInProcess) {

		CentralizedThreadLocal<Boolean> centralizedThreadLocal =
			ReflectionTestUtil.getFieldValue(
				ExportImportThreadLocal.class,
				"_layoutDataDeletionImportInProcess");

		return centralizedThreadLocal.setWithSafeCloseable(
			layoutDataDeletionImportInProcess);
	}

	private void _testAddFragmentEntry() throws Exception {
		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertTrue(
			Validator.isNotNull(fragmentEntry.getExternalReferenceCode()));
	}

	private void _testAddFragmentEntryWithExistingExternalReferenceCode()
		throws Exception {

		String externalReferenceCode = RandomTestUtil.randomString();

		_fragmentEntryLocalService.addFragmentEntry(
			externalReferenceCode, TestPropsValues.getUserId(),
			_group.getGroupId(), _fragmentCollection.getFragmentCollectionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
			false, false, FragmentConstants.TYPE_COMPONENT, null,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertThrows(
			DuplicateFragmentEntryExternalReferenceCodeException.class,
			() -> _fragmentEntryLocalService.addFragmentEntry(
				externalReferenceCode, TestPropsValues.getUserId(),
				_group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId())));
	}

	private void _testAddFragmentEntryWithFragmentEntryKeyNameCssHtmlJsConfigurationPreviewFileEntryIdTypeAndStatus()
		throws Exception {

		String fragmentEntryKey = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();
		String configuration = _read("configuration-valid-complete.json");

		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		long previewFileEntryId = previewFileEntry.getFileEntryId();

		int type = FragmentConstants.TYPE_COMPONENT;
		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(), fragmentEntryKey,
				name, css, html, js, false, configuration, null,
				previewFileEntryId, false, false, type, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(
			StringUtil.toLowerCase(fragmentEntryKey),
			fragmentEntry.getFragmentEntryKey());
		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(configuration, fragmentEntry.getConfiguration());
		Assert.assertEquals(
			previewFileEntryId, fragmentEntry.getPreviewFileEntryId());
		Assert.assertEquals(type, fragmentEntry.getType());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testAddFragmentEntryWithFragmentEntryKeyNameCssHtmlJsPreviewFileEntryIdAndStatus()
		throws Exception {

		String fragmentEntryKey = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();

		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		long previewFileEntryId = previewFileEntry.getFileEntryId();

		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(), fragmentEntryKey,
				name, css, html, js, false, StringPool.BLANK, null,
				previewFileEntryId, false, false,
				FragmentConstants.TYPE_COMPONENT, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(
			StringUtil.toLowerCase(fragmentEntryKey),
			fragmentEntry.getFragmentEntryKey());
		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(
			previewFileEntryId, fragmentEntry.getPreviewFileEntryId());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testAddFragmentEntryWithFragmentEntryKeyNameCssHtmlJsPreviewFileEntryIdTypeAndStatus()
		throws Exception {

		String fragmentEntryKey = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();

		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		long previewFileEntryId = previewFileEntry.getFileEntryId();

		int type = FragmentConstants.TYPE_COMPONENT;
		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(), fragmentEntryKey,
				name, css, html, js, false, StringPool.BLANK, null,
				previewFileEntryId, false, false, type, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(
			StringUtil.toLowerCase(fragmentEntryKey),
			fragmentEntry.getFragmentEntryKey());
		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(
			previewFileEntryId, fragmentEntry.getPreviewFileEntryId());
		Assert.assertEquals(type, fragmentEntry.getType());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testAddFragmentEntryWithFragmentEntryKeyNameCssHtmlJsTypeAndStatus()
		throws Exception {

		String fragmentEntryKey = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();
		int type = FragmentConstants.TYPE_COMPONENT;
		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(), fragmentEntryKey,
				name, css, html, js, false, StringPool.BLANK, null, 0, false,
				false, type, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(
			StringUtil.toLowerCase(fragmentEntryKey),
			fragmentEntry.getFragmentEntryKey());
		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(type, fragmentEntry.getType());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testAddFragmentEntryWithFragmentEntryKeyNamePreviewFileEntryIdTypeAndStatus()
		throws Exception {

		String fragmentEntryKey = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();

		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		long previewFileEntryId = previewFileEntry.getFileEntryId();

		int type = FragmentConstants.TYPE_COMPONENT;
		int status = WorkflowConstants.STATUS_DRAFT;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(), fragmentEntryKey,
				name, StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
				false, StringPool.BLANK, null, previewFileEntryId, false, false,
				type, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(
			StringUtil.toLowerCase(fragmentEntryKey),
			fragmentEntry.getFragmentEntryKey());
		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(
			previewFileEntryId, fragmentEntry.getPreviewFileEntryId());
		Assert.assertEquals(type, fragmentEntry.getType());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testAddFragmentEntryWithHtmlWithAmpersand() throws Exception {
		String html = "<H1>A&B&amp;C</H1>";

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				StringPool.BLANK, html, StringPool.BLANK, false,
				StringPool.BLANK, null, 0, false, false,
				FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(html, fragmentEntry.getHtml());
	}

	private void _testAddFragmentEntryWithInputType() throws Exception {
		String fragmentEntryKey = RandomTestUtil.randomString();

		String typeOptions = JSONUtil.put(
			"fieldTypes", JSONUtil.put("string")
		).toString();

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(), fragmentEntryKey,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				false, "{fieldSets: []}", null, 0, false, false,
				FragmentConstants.TYPE_INPUT, typeOptions,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(typeOptions, fragmentEntry.getTypeOptions());
	}

	private void _testAddFragmentEntryWithNameCssHtmlJsAndStatus()
		throws Exception {

		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();
		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), name, css, html, js, false,
				StringPool.BLANK, null, 0, false, false,
				FragmentConstants.TYPE_COMPONENT, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testAddFragmentEntryWithNameCssHtmlJsPreviewFileEntryIdAndStatus()
		throws Exception {

		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();

		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		long previewFileEntryId = previewFileEntry.getFileEntryId();

		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), name, css, html, js, false,
				StringPool.BLANK, null, previewFileEntryId, false, false,
				FragmentConstants.TYPE_COMPONENT, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(
			previewFileEntryId, fragmentEntry.getPreviewFileEntryId());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testAddFragmentEntryWithNameCssHtmlJsPreviewFileEntryIdTypeAndStatus()
		throws Exception {

		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();

		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		long previewFileEntryId = previewFileEntry.getFileEntryId();

		int type = FragmentConstants.TYPE_COMPONENT;

		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), name, css, html, js, false,
				StringPool.BLANK, null, previewFileEntryId, false, false,
				FragmentConstants.TYPE_COMPONENT, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(
			previewFileEntryId, fragmentEntry.getPreviewFileEntryId());
		Assert.assertEquals(type, fragmentEntry.getType());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testAddFragmentEntryWithNameCssHtmlJsTypeAndStatus()
		throws Exception {

		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();
		int type = FragmentConstants.TYPE_COMPONENT;
		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), name, css, html, js, false,
				StringPool.BLANK, null, 0, false, false,
				FragmentConstants.TYPE_COMPONENT, null, status,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(type, fragmentEntry.getType());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testCopyFragmentEntry() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		FragmentEntry copyFragmentEntry =
			_fragmentEntryLocalService.copyFragmentEntry(
				TestPropsValues.getUserId(), _group.getGroupId(),
				fragmentEntry.getFragmentEntryId(),
				fragmentEntry.getFragmentCollectionId(), serviceContext);

		_assertCopyFragmentEntry(fragmentEntry, copyFragmentEntry);

		Assert.assertEquals(
			fragmentEntry.getFragmentCollectionId(),
			copyFragmentEntry.getFragmentCollectionId());
		Assert.assertEquals(
			StringBundler.concat(
				fragmentEntry.getName(), " (",
				_language.get(LocaleUtil.getSiteDefault(), "copy"), ")"),
			copyFragmentEntry.getName());
	}

	private void _testCopyFragmentEntryToDifferentCollection()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		FragmentCollection targetFragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		FragmentEntry copyFragmentEntry =
			_fragmentEntryLocalService.copyFragmentEntry(
				TestPropsValues.getUserId(), _group.getGroupId(),
				fragmentEntry.getFragmentEntryId(),
				targetFragmentCollection.getFragmentCollectionId(),
				serviceContext);

		_assertCopyFragmentEntry(fragmentEntry, copyFragmentEntry);

		Assert.assertEquals(
			targetFragmentCollection.getFragmentCollectionId(),
			copyFragmentEntry.getFragmentCollectionId());
	}

	private void _testCopyFragmentEntryWithFragmentCollectionResourcesFromDifferentGroup()
		throws Exception {

		String fileName = RandomTestUtil.randomString() + ".txt";

		PortletFileRepositoryUtil.addPortletFileEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			FragmentCollection.class.getName(),
			_fragmentCollection.getFragmentCollectionId(),
			FragmentPortletKeys.FRAGMENT,
			_fragmentCollection.getResourcesFolderId(),
			RandomTestUtil.randomBytes(), fileName, ContentTypes.TEXT_PLAIN,
			false);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(),
				"<img src=\"[resources:" + fileName + "]\" />",
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		Group group = GroupTestUtil.addGroup();

		FragmentCollection targetFragmentCollection =
			FragmentTestUtil.addFragmentCollection(group.getGroupId());

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		_fragmentEntryLocalService.copyFragmentEntry(
			TestPropsValues.getUserId(), group.getGroupId(),
			fragmentEntry.getFragmentEntryId(),
			targetFragmentCollection.getFragmentCollectionId(), serviceContext);

		ServiceContextThreadLocal.popServiceContext();

		FileEntry fileEntry = targetFragmentCollection.getResource(fileName);

		Assert.assertEquals(group.getGroupId(), fileEntry.getGroupId());
	}

	private void _testCopyFragmentEntryWithInputType() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		String typeOptions = JSONUtil.put(
			"fieldTypes", JSONUtil.put("string")
		).toString();

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_INPUT, typeOptions,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		FragmentEntry copyFragmentEntry =
			_fragmentEntryLocalService.copyFragmentEntry(
				TestPropsValues.getUserId(), _group.getGroupId(),
				fragmentEntry.getFragmentEntryId(),
				fragmentEntry.getFragmentCollectionId(), serviceContext);

		_assertCopyFragmentEntry(fragmentEntry, copyFragmentEntry);

		Assert.assertEquals(
			fragmentEntry.getFragmentCollectionId(),
			copyFragmentEntry.getFragmentCollectionId());

		Assert.assertEquals(typeOptions, copyFragmentEntry.getTypeOptions());
	}

	private void _testDeleteFragmentEntry() throws Exception {
		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		_fragmentEntryLocalService.deleteFragmentEntry(
			fragmentEntry.getFragmentEntryId());

		Assert.assertNull(
			_fragmentEntryLocalService.fetchFragmentEntry(
				fragmentEntry.getFragmentEntryId()));

		fragmentEntry = FragmentEntryTestUtil.addFragmentEntryByStatus(
			_fragmentCollection.getFragmentCollectionId(),
			WorkflowConstants.STATUS_APPROVED);

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry.getFragmentEntryId());

		_fragmentEntryLocalService.deleteFragmentEntry(
			fragmentEntry.getExternalReferenceCode(),
			fragmentEntry.getGroupId());

		Assert.assertNull(
			_fragmentEntryLocalService.fetchFragmentEntry(
				fragmentEntry.getFragmentEntryId()));

		Assert.assertNull(
			_fragmentEntryLocalService.fetchFragmentEntry(
				draftFragmentEntry.getFragmentEntryId()));
	}

	private void _testDeleteFragmentEntryByExternalReferenceCode()
		throws Exception {

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		_fragmentEntryLocalService.deleteFragmentEntry(
			fragmentEntry.getExternalReferenceCode(),
			fragmentEntry.getGroupId());

		Assert.assertNull(
			_fragmentEntryLocalService.fetchFragmentEntry(
				fragmentEntry.getFragmentEntryId()));
	}

	private void _testDeleteFragmentEntryDraftByExternalReferenceCode()
		throws Exception {

		FragmentEntry fragmentEntry =
			FragmentEntryTestUtil.addFragmentEntryByStatus(
				_fragmentCollection.getFragmentCollectionId(),
				WorkflowConstants.STATUS_DRAFT);

		_fragmentEntryLocalService.deleteFragmentEntry(
			fragmentEntry.getExternalReferenceCode(),
			fragmentEntry.getGroupId());

		Assert.assertNull(
			_fragmentEntryLocalService.fetchFragmentEntry(
				fragmentEntry.getFragmentEntryId()));
	}

	private void _testDeleteFragmentEntryInUse() throws Exception {
		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_addFragmentEntryLink(
			fragmentEntry, layout,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));

		AssertUtils.assertFailure(
			RequiredFragmentEntryException.class, null,
			() -> _deleteFragmentEntry(false, fragmentEntry, false));
		AssertUtils.assertFailure(
			RequiredFragmentEntryException.class, null,
			() -> _deleteFragmentEntry(false, fragmentEntry, true));
		AssertUtils.assertFailure(
			RequiredFragmentEntryException.class, null,
			() -> _deleteFragmentEntry(true, fragmentEntry, false));

		Assert.assertNotNull(
			_fragmentEntryLocalService.fetchFragmentEntry(
				fragmentEntry.getFragmentEntryId()));

		_deleteFragmentEntry(true, fragmentEntry, true);

		Assert.assertNull(
			_fragmentEntryLocalService.fetchFragmentEntry(
				fragmentEntry.getFragmentEntryId()));
	}

	private void _testDeleteFragmentEntryNonexistentByExternalReferenceCode()
		throws Exception {

		Assert.assertThrows(
			NoSuchEntryException.class,
			() -> _fragmentEntryLocalService.deleteFragmentEntry(
				RandomTestUtil.randomString(), _group.getGroupId()));
	}

	private void _testFetchFragmentEntryByFragmentEntryId() throws Exception {
		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		Assert.assertNotNull(
			_fragmentEntryLocalService.fetchFragmentEntry(
				fragmentEntry.getFragmentEntryId()));
	}

	private void _testFetchFragmentEntryByGroupIdAndFragmentEntryKey()
		throws Exception {

		String fragmentEntryKey = RandomTestUtil.randomString();

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(), fragmentEntryKey,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				false, "{fieldSets: []}", null, 0, false, false,
				FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(
			fragmentEntry,
			_fragmentEntryLocalService.fetchFragmentEntry(
				_group.getGroupId(), fragmentEntryKey));
	}

	private void _testGetFragmentEntriesByFragmentCollectionId()
		throws Exception {

		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		List<FragmentEntry> originalFragmentEntries =
			_fragmentEntryLocalService.getFragmentEntries(
				fragmentCollection.getFragmentCollectionId());

		FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId());
		FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId());

		List<FragmentEntry> actualFragmentEntries =
			_fragmentEntryLocalService.getFragmentEntries(
				fragmentCollection.getFragmentCollectionId());

		Assert.assertEquals(
			actualFragmentEntries.toString(),
			originalFragmentEntries.size() + 2, actualFragmentEntries.size());
	}

	private void _testGetFragmentEntriesByGroupIdFragmentCollectionIdAndNameOrderByCreateDateComparator()
		throws Exception {

		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		LocalDateTime localDateTime = LocalDateTime.now();

		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId(), "AC Fragment Entry",
			Timestamp.valueOf(localDateTime));

		localDateTime = localDateTime.plus(1, ChronoUnit.SECONDS);

		FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId(), "AA Fragment",
			Timestamp.valueOf(localDateTime));

		localDateTime = localDateTime.plus(1, ChronoUnit.SECONDS);

		FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId(), "AB Fragment Entry",
			Timestamp.valueOf(localDateTime));

		List<FragmentEntry> fragmentEntries =
			_fragmentEntryLocalService.getFragmentEntries(
				_group.getGroupId(),
				fragmentCollection.getFragmentCollectionId(), "Entry",
				QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				FragmentEntryCreateDateComparator.getInstance(true));

		FragmentEntry firstFragmentEntry = fragmentEntries.get(0);

		Assert.assertEquals(
			fragmentEntries.toString(), fragmentEntry.getName(),
			firstFragmentEntry.getName());

		fragmentEntries = _fragmentEntryLocalService.getFragmentEntries(
			_group.getGroupId(), fragmentCollection.getFragmentCollectionId(),
			"Entry", QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			FragmentEntryCreateDateComparator.getInstance(false));

		FragmentEntry lastFragmentEntry = fragmentEntries.getLast();

		Assert.assertEquals(
			fragmentEntries.toString(), fragmentEntry.getName(),
			lastFragmentEntry.getName());
	}

	private void _testGetFragmentEntriesByGroupIdFragmentCollectionIdAndNameOrderByNameComparator()
		throws Exception {

		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId(), "AB Fragment Entry");

		FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId(), "AA Fragment");
		FragmentEntryTestUtil.addFragmentEntry(
			fragmentCollection.getFragmentCollectionId(), "AC Fragment Entry");

		List<FragmentEntry> fragmentEntries =
			_fragmentEntryLocalService.getFragmentEntries(
				_group.getGroupId(),
				fragmentCollection.getFragmentCollectionId(), "Entry",
				QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				FragmentEntryNameComparator.getInstance(true));

		FragmentEntry firstFragmentEntry = fragmentEntries.get(0);

		Assert.assertEquals(
			fragmentEntries.toString(), fragmentEntry.getName(),
			firstFragmentEntry.getName());

		fragmentEntries = _fragmentEntryLocalService.getFragmentEntries(
			_group.getGroupId(), fragmentCollection.getFragmentCollectionId(),
			"Entry", QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			FragmentEntryNameComparator.getInstance(false));

		FragmentEntry lastFragmentEntry = fragmentEntries.getLast();

		Assert.assertEquals(
			fragmentEntries.toString(), fragmentEntry.getName(),
			lastFragmentEntry.getName());
	}

	private void _testGetFragmentEntriesByGroupIdFragmentCollectionIdAndStatus()
		throws Exception {

		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		List<FragmentEntry> originalFragmentEntries =
			_fragmentEntryLocalService.getFragmentEntries(
				_group.getGroupId(),
				fragmentCollection.getFragmentCollectionId(),
				WorkflowConstants.STATUS_DRAFT);

		FragmentEntryTestUtil.addFragmentEntryByStatus(
			fragmentCollection.getFragmentCollectionId(),
			WorkflowConstants.STATUS_APPROVED);
		FragmentEntryTestUtil.addFragmentEntryByStatus(
			fragmentCollection.getFragmentCollectionId(),
			WorkflowConstants.STATUS_DRAFT);
		FragmentEntryTestUtil.addFragmentEntryByStatus(
			fragmentCollection.getFragmentCollectionId(),
			WorkflowConstants.STATUS_DRAFT);

		List<FragmentEntry> actualFragmentEntries =
			_fragmentEntryLocalService.getFragmentEntries(
				_group.getGroupId(),
				fragmentCollection.getFragmentCollectionId(),
				WorkflowConstants.STATUS_DRAFT);

		Assert.assertEquals(
			actualFragmentEntries.toString(),
			originalFragmentEntries.size() + 2, actualFragmentEntries.size());
	}

	private void _testMoveFragmentEntryWithDraft() throws Exception {
		FragmentEntry fragmentEntry =
			FragmentEntryTestUtil.addFragmentEntryByStatus(
				_fragmentCollection.getFragmentCollectionId(),
				WorkflowConstants.STATUS_APPROVED);

		String fileName = RandomTestUtil.randomString() + ".txt";

		PortletFileRepositoryUtil.addPortletFileEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			FragmentCollection.class.getName(),
			_fragmentCollection.getFragmentCollectionId(),
			FragmentPortletKeys.FRAGMENT,
			_fragmentCollection.getResourcesFolderId(),
			RandomTestUtil.randomBytes(), fileName, ContentTypes.TEXT_PLAIN,
			false);

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry);

		draftFragmentEntry.setHtml("<div>[resources:" + fileName + "]</div>");

		draftFragmentEntry = _fragmentEntryLocalService.updateDraft(
			draftFragmentEntry);

		FragmentCollection targetFragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		_fragmentEntryLocalService.moveFragmentEntry(
			fragmentEntry.getFragmentEntryId(),
			targetFragmentCollection.getFragmentCollectionId());

		_fragmentEntryLocalService.updateDraft(draftFragmentEntry);

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		try {
			fragmentEntry = _fragmentEntryLocalService.publishDraft(
				_fragmentEntryLocalService.getDraft(
					fragmentEntry.getFragmentEntryId()));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		Assert.assertEquals(
			targetFragmentCollection.getFragmentCollectionId(),
			fragmentEntry.getFragmentCollectionId());
		Assert.assertNotNull(
			PortletFileRepositoryUtil.fetchPortletFileEntry(
				_group.getGroupId(),
				targetFragmentCollection.getResourcesFolderId(), fileName));
	}

	private void _testPublishDraftWithPreviewFileEntryId() throws Exception {
		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		FileEntry previewFileEntry1 = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		fragmentEntry = _updateFragmentEntry(
			fragmentEntry, previewFileEntry1.getFileEntryId(),
			WorkflowConstants.STATUS_APPROVED);

		fragmentEntry = _fragmentEntryLocalService.publishDraft(
			_fragmentEntryLocalService.getDraft(
				fragmentEntry.getFragmentEntryId()));

		Assert.assertEquals(
			previewFileEntry1.getFileEntryId(),
			fragmentEntry.getPreviewFileEntryId());

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry1.getFileEntryId()));

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry.getFragmentEntryId());

		FileEntry previewFileEntry2 = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		draftFragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			draftFragmentEntry.getFragmentEntryId(),
			previewFileEntry2.getFileEntryId());

		fragmentEntry = _fragmentEntryLocalService.publishDraft(
			draftFragmentEntry);

		Assert.assertEquals(
			previewFileEntry1.getFileEntryId(),
			fragmentEntry.getPreviewFileEntryId());

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry1.getFileEntryId()));
		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry2.getFileEntryId()));
	}

	private void _testUpdateFragmentEntryFragmentCollectionId()
		throws Exception {

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), "<H1>A</H1>",
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			fragmentEntry.getUserId(), fragmentEntry.getFragmentEntryId(),
			_updatedFragmentCollection.getFragmentCollectionId(),
			fragmentEntry.getName(), fragmentEntry.getCss(),
			fragmentEntry.getHtml(), fragmentEntry.getJs(), false, null,
			fragmentEntry.getIcon(), fragmentEntry.getPreviewFileEntryId(),
			false, fragmentEntry.getTypeOptions(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			_updatedFragmentCollection.getFragmentCollectionId(),
			fragmentEntry.getFragmentCollectionId());
	}

	private void _testUpdateFragmentEntryName() throws Exception {
		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId(),
			RandomTestUtil.randomString());

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			fragmentEntry.getFragmentEntryId(), "Fragment Name Updated");

		Assert.assertEquals("Fragment Name Updated", fragmentEntry.getName());
	}

	private void _testUpdateFragmentEntryNameCssHtmlJsConfigurationAndStatus()
		throws Exception {

		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();
		String configuration = _read("configuration-valid-complete.json");
		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			TestPropsValues.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), name, css, html, js,
			fragmentEntry.isCacheable(), configuration, fragmentEntry.getIcon(),
			0, false, fragmentEntry.getTypeOptions(), status);

		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(configuration, fragmentEntry.getConfiguration());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testUpdateFragmentEntryNameCssHtmlJsConfigurationPreviewFileEntryIdAndStatus()
		throws Exception {

		String name = RandomTestUtil.randomString();
		String css = RandomTestUtil.randomString();
		String html = RandomTestUtil.randomString();
		String js = RandomTestUtil.randomString();
		String configuration = _read("configuration-valid-complete.json");

		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		long previewFileEntryId = previewFileEntry.getFileEntryId();

		int status = WorkflowConstants.STATUS_APPROVED;

		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			TestPropsValues.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), name, css, html, js,
			fragmentEntry.isCacheable(), configuration, fragmentEntry.getIcon(),
			previewFileEntryId, false, fragmentEntry.getTypeOptions(), status);

		Assert.assertEquals(name, fragmentEntry.getName());
		Assert.assertEquals(css, fragmentEntry.getCss());
		Assert.assertEquals(html, fragmentEntry.getHtml());
		Assert.assertEquals(js, fragmentEntry.getJs());
		Assert.assertEquals(configuration, fragmentEntry.getConfiguration());
		Assert.assertEquals(
			previewFileEntryId, fragmentEntry.getPreviewFileEntryId());
		Assert.assertEquals(status, fragmentEntry.getStatus());
	}

	private void _testUpdateFragmentEntryPreviewFileEntryId() throws Exception {
		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());
		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			fragmentEntry.getFragmentEntryId(),
			previewFileEntry.getFileEntryId());

		Assert.assertEquals(
			previewFileEntry.getFileEntryId(),
			fragmentEntry.getPreviewFileEntryId());
	}

	private void _testUpdateFragmentEntryPreviewFileEntryIdWithPreviewFileEntryFromPublishedFragmentEntry()
		throws Exception {

		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());
		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			fragmentEntry.getFragmentEntryId(),
			previewFileEntry.getFileEntryId());

		FragmentEntry draftFragmentEntry =
			_fragmentEntryLocalService.updateDraft(
				_fragmentEntryLocalService.getDraft(fragmentEntry));

		draftFragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			draftFragmentEntry.getFragmentEntryId(), 0);

		Assert.assertEquals(0, draftFragmentEntry.getPreviewFileEntryId());

		fragmentEntry = _fragmentEntryLocalService.getFragmentEntry(
			fragmentEntry.getFragmentEntryId());

		Assert.assertEquals(
			previewFileEntry.getFileEntryId(),
			fragmentEntry.getPreviewFileEntryId());

		Assert.assertNotNull(
			PortletFileRepositoryUtil.getPortletFileEntry(
				previewFileEntry.getFileEntryId()));
	}

	private void _testUpdateFragmentEntryVersions() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				fragmentEntryVersionConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						FragmentEntryVersionConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"maximumVersionsPerEntry", 2
						).build())) {

			FragmentEntry fragmentEntry =
				FragmentEntryTestUtil.addFragmentEntry(
					_fragmentCollection.getFragmentCollectionId());

			String name = RandomTestUtil.randomString();

			_updateFragmentEntry(fragmentEntry, name);

			_assertUpdateFragmentEntryVersions(fragmentEntry, null, 2);

			_updateFragmentEntry(fragmentEntry, name);

			_assertUpdateFragmentEntryVersions(fragmentEntry, name, 2);

			try (CompanyConfigurationTemporarySwapper
					ctSettingsConfigurationTemporarySwapper =
						new CompanyConfigurationTemporarySwapper(
							TestPropsValues.getCompanyId(),
							CTSettingsConfiguration.class.getName(),
							HashMapDictionaryBuilder.<String, Object>put(
								"enabled", true
							).build())) {

				CTCollection ctCollection =
					_ctCollectionLocalService.addCTCollection(
						null, TestPropsValues.getCompanyId(),
						TestPropsValues.getUserId(), 0,
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString());

				try (SafeCloseable safeCloseable =
						CTCollectionThreadLocal.
							setCTCollectionIdWithSafeCloseable(
								ctCollection.getCtCollectionId())) {

					String ctCollectionFragmentEntryName =
						RandomTestUtil.randomString();

					_updateFragmentEntry(
						fragmentEntry, ctCollectionFragmentEntryName);
					_updateFragmentEntry(
						fragmentEntry, ctCollectionFragmentEntryName);

					_assertUpdateFragmentEntryVersions(
						fragmentEntry, ctCollectionFragmentEntryName, 2);
				}
			}

			_assertUpdateFragmentEntryVersions(fragmentEntry, name, 2);
		}
	}

	private void _testUpdateFragmentEntryVersionsWithMaximumVersionsPerEntryDisabled()
		throws Exception {

		try (CompanyConfigurationTemporarySwapper
				fragmentEntryVersionConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						FragmentEntryVersionConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"maximumVersionsPerEntry", 0
						).build())) {

			FragmentEntry fragmentEntry =
				FragmentEntryTestUtil.addFragmentEntry(
					_fragmentCollection.getFragmentCollectionId());

			_updateFragmentEntry(fragmentEntry, RandomTestUtil.randomString());

			_assertUpdateFragmentEntryVersions(fragmentEntry, null, 2);

			try (CompanyConfigurationTemporarySwapper
					ctSettingsConfigurationTemporarySwapper =
						new CompanyConfigurationTemporarySwapper(
							TestPropsValues.getCompanyId(),
							CTSettingsConfiguration.class.getName(),
							HashMapDictionaryBuilder.<String, Object>put(
								"enabled", true
							).build())) {

				CTCollection ctCollection =
					_ctCollectionLocalService.addCTCollection(
						null, TestPropsValues.getCompanyId(),
						TestPropsValues.getUserId(), 0,
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString());

				try (SafeCloseable safeCloseable =
						CTCollectionThreadLocal.
							setCTCollectionIdWithSafeCloseable(
								ctCollection.getCtCollectionId())) {

					_updateFragmentEntry(
						fragmentEntry, RandomTestUtil.randomString());

					_assertUpdateFragmentEntryVersions(fragmentEntry, null, 3);
				}
			}

			_assertUpdateFragmentEntryVersions(fragmentEntry, null, 2);
		}
	}

	private void _testUpdateFragmentEntryWithCacheable() throws Exception {
		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			TestPropsValues.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), fragmentEntry.getName(),
			fragmentEntry.getCss(), fragmentEntry.getHtml(),
			fragmentEntry.getJs(), true, fragmentEntry.getConfiguration(),
			fragmentEntry.getIcon(), fragmentEntry.getPreviewFileEntryId(),
			fragmentEntry.isReadOnly(), fragmentEntry.getTypeOptions(),
			fragmentEntry.getStatus());

		Assert.assertTrue(fragmentEntry.isCacheable());
	}

	private void _testUpdateFragmentEntryWithHtmlWithAmpersand()
		throws Exception {

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), "<H1>A</H1>",
				RandomTestUtil.randomString(), false, StringPool.BLANK, null, 0,
				false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));

		String html = "<H1>A&B&amp;C</H1>";

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			TestPropsValues.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), fragmentEntry.getName(),
			fragmentEntry.getCss(), html, fragmentEntry.getJs(),
			fragmentEntry.isCacheable(), null, fragmentEntry.getIcon(),
			fragmentEntry.getPreviewFileEntryId(), false,
			fragmentEntry.getTypeOptions(), WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(html, fragmentEntry.getHtml());
	}

	private void _testUpdateFragmentEntryWithPreviewFileEntryFromDifferentGroup()
		throws Exception {

		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());
		FileEntry previewFileEntry = FragmentTestUtil.addPreviewFileEntry(
			TestPropsValues.getGroupId());

		Assert.assertThrows(
			FragmentEntryPreviewFileEntryIdException.class,
			() -> _fragmentEntryLocalService.updateFragmentEntry(
				TestPropsValues.getUserId(), fragmentEntry.getFragmentEntryId(),
				fragmentEntry.getFragmentCollectionId(),
				fragmentEntry.getName(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				fragmentEntry.isCacheable(), fragmentEntry.getConfiguration(),
				fragmentEntry.getIcon(), previewFileEntry.getFileEntryId(),
				fragmentEntry.isReadOnly(), fragmentEntry.getTypeOptions(),
				fragmentEntry.getStatus()));
	}

	private void _testUpdateFragmentEntryWithPreviewFileEntryId()
		throws Exception {

		FragmentEntry fragmentEntry = FragmentEntryTestUtil.addFragmentEntry(
			_fragmentCollection.getFragmentCollectionId());

		FileEntry previewFileEntry1 = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		fragmentEntry = _updateFragmentEntry(
			fragmentEntry, previewFileEntry1.getFileEntryId(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry1.getFileEntryId()));

		FileEntry previewFileEntry2 = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		fragmentEntry = _updateFragmentEntry(
			fragmentEntry, previewFileEntry2.getFileEntryId(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			previewFileEntry2.getFileEntryId(),
			fragmentEntry.getPreviewFileEntryId());

		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry1.getFileEntryId()));

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry.getFragmentEntryId());

		FileEntry previewFileEntry3 = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		draftFragmentEntry = _fragmentEntryLocalService.updateDraft(
			_updateFragmentEntry(
				draftFragmentEntry, previewFileEntry3.getFileEntryId(),
				WorkflowConstants.STATUS_DRAFT));

		Assert.assertEquals(
			previewFileEntry3.getFileEntryId(),
			draftFragmentEntry.getPreviewFileEntryId());

		fragmentEntry = _fragmentEntryLocalService.getFragmentEntry(
			fragmentEntry.getFragmentEntryId());

		Assert.assertEquals(
			previewFileEntry2.getFileEntryId(),
			fragmentEntry.getPreviewFileEntryId());

		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry2.getFileEntryId()));

		FileEntry previewFileEntry4 = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		draftFragmentEntry = _fragmentEntryLocalService.updateDraft(
			_updateFragmentEntry(
				draftFragmentEntry, previewFileEntry4.getFileEntryId(),
				WorkflowConstants.STATUS_DRAFT));

		Assert.assertEquals(
			previewFileEntry4.getFileEntryId(),
			draftFragmentEntry.getPreviewFileEntryId());

		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry3.getFileEntryId()));
		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry4.getFileEntryId()));

		FileEntry previewFileEntry5 = FragmentTestUtil.addPreviewFileEntry(
			_group.getGroupId());

		fragmentEntry = _updateFragmentEntry(
			draftFragmentEntry, previewFileEntry5.getFileEntryId(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			previewFileEntry5.getFileEntryId(),
			fragmentEntry.getPreviewFileEntryId());

		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry2.getFileEntryId()));
		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry4.getFileEntryId()));
		Assert.assertNotNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry5.getFileEntryId()));

		draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry.getFragmentEntryId());

		fragmentEntry = _updateFragmentEntry(
			draftFragmentEntry, 0, WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(0, fragmentEntry.getPreviewFileEntryId());

		Assert.assertNull(
			_dlAppLocalService.fetchFileEntry(
				previewFileEntry5.getFileEntryId()));
	}

	private void _testUpdateFragmentEntryWithPropagateChanges()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		Group companyGroup = GroupLocalServiceUtil.getCompanyGroup(
			TestPropsValues.getCompanyId());

		FragmentEntry companyGroupFragmentEntry = _addFragmentEntry(
			companyGroup.getGroupId());

		FragmentEntryLink companyGroupFragmentEntryLink = _addFragmentEntryLink(
			companyGroupFragmentEntry, draftLayout, segmentsExperienceId);

		DepotEntry connectedDepotEntry = _addDesignLibraryDepotEntry();

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			connectedDepotEntry.getDepotEntryId(), _group.getGroupId());

		FragmentEntry connectedDepotFragmentEntry = _addFragmentEntry(
			connectedDepotEntry.getGroupId());

		FragmentEntryLink connectedDepotFragmentEntryLink =
			_addFragmentEntryLink(
				connectedDepotFragmentEntry, draftLayout, segmentsExperienceId);

		DepotEntry disconnectedDepotEntry = _addDesignLibraryDepotEntry();

		FragmentEntry disconnectedDepotFragmentEntry = _addFragmentEntry(
			disconnectedDepotEntry.getGroupId());

		FragmentEntryLink disconnectedDepotFragmentEntryLink =
			_addFragmentEntryLink(
				disconnectedDepotFragmentEntry, draftLayout,
				segmentsExperienceId);

		FragmentEntry siteFragmentEntry = _addFragmentEntry(
			_group.getGroupId());

		FragmentEntryLink siteFragmentEntryLink = _addFragmentEntryLink(
			siteFragmentEntry, draftLayout, segmentsExperienceId);

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		String originalHTML = disconnectedDepotFragmentEntry.getHtml();

		String updatedHTML = RandomTestUtil.randomString();

		_updateFragmentEntriesWithPropagateChanges(
			updatedHTML, companyGroupFragmentEntry, connectedDepotFragmentEntry,
			disconnectedDepotFragmentEntry, siteFragmentEntry);

		_assertFragmentEntryLinksHTML(
			updatedHTML, companyGroupFragmentEntryLink.getFragmentEntryLinkId(),
			connectedDepotFragmentEntryLink.getFragmentEntryLinkId(),
			siteFragmentEntryLink.getFragmentEntryLinkId());

		_assertFragmentEntryLinksHTML(
			originalHTML,
			disconnectedDepotFragmentEntryLink.getFragmentEntryLinkId());
	}

	private void _updateFragmentEntriesWithPropagateChanges(
			String html, FragmentEntry... fragmentEntries)
		throws Exception {

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						FragmentServiceConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"propagateChanges", true
						).build())) {

			for (FragmentEntry fragmentEntry : fragmentEntries) {
				FragmentEntry updatedFragmentEntry =
					_fragmentEntryLocalService.updateFragmentEntry(
						TestPropsValues.getUserId(),
						fragmentEntry.getFragmentEntryId(),
						fragmentEntry.getFragmentCollectionId(),
						fragmentEntry.getName(), fragmentEntry.getCss(), html,
						fragmentEntry.getJs(), false,
						fragmentEntry.getConfiguration(),
						fragmentEntry.getIcon(),
						fragmentEntry.getPreviewFileEntryId(), false,
						fragmentEntry.getTypeOptions(),
						WorkflowConstants.STATUS_APPROVED);

				Assert.assertEquals(html, updatedFragmentEntry.getHtml());
			}
		}
	}

	private FragmentEntry _updateFragmentEntry(
			FragmentEntry fragmentEntry, long previewFileEntryId, int status)
		throws Exception {

		return _fragmentEntryLocalService.updateFragmentEntry(
			TestPropsValues.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), fragmentEntry.getName(),
			fragmentEntry.getCss(), fragmentEntry.getHtml(),
			fragmentEntry.getJs(), fragmentEntry.isCacheable(),
			fragmentEntry.getConfiguration(), fragmentEntry.getIcon(),
			previewFileEntryId, fragmentEntry.isReadOnly(),
			fragmentEntry.getTypeOptions(), status);
	}

	private void _updateFragmentEntry(FragmentEntry fragmentEntry, String name)
		throws Exception {

		_fragmentEntryLocalService.updateFragmentEntry(
			TestPropsValues.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), name, StringPool.BLANK,
			RandomTestUtil.randomString(), StringPool.BLANK, false,
			StringPool.BLANK, StringPool.BLANK, 0, false, StringPool.BLANK,
			WorkflowConstants.STATUS_APPROVED);
	}

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	private FragmentCollection _fragmentCollection;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private Language _language;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	private FragmentCollection _updatedFragmentCollection;

}