/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.fragment.internal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.test.util.ExportImportTestUtil;
import com.liferay.exportimport.test.util.exportimport.data.handler.BaseSiteBatchEnginePortletDataHandlerTestCase;
import com.liferay.fragment.configuration.FragmentServiceConfiguration;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.contributor.FragmentCollectionContributorRegistry;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.headless.admin.fragment.dto.v1_0.Fragment;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.layout.util.structure.FragmentStyledLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.Date;
import java.util.List;
import java.util.Locale;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.skyscreamer.jsonassert.JSONAssert;

/**
 * @author Rubén Pulido
 */
@RunWith(Arquillian.class)
public class FragmentSiteBatchEnginePortletDataHandlerTest
	extends BaseSiteBatchEnginePortletDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Override
	@Test
	@TestInfo("LPD-117534")
	public void testExportImportData() throws Exception {
		String configuration = JSONUtil.put(
			"fieldSets",
			JSONUtil.put(
				JSONUtil.put(
					"fields",
					JSONUtil.put(
						JSONUtil.put(
							"dataType", "string"
						).put(
							"defaultValue", "Default"
						).put(
							"label", "Text"
						).put(
							"name", "text"
						).put(
							"type", "text"
						))))
		).toString();
		Group group = getGroup();

		FragmentEntry fragmentEntry = _addFragmentEntry(
			configuration, _getRandomExternalReferenceCode(),
			_addFragmentCollection(group.getGroupId()),
			RandomTestUtil.randomString());

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry.getFragmentEntryId());

		draftFragmentEntry.setHtml("<div>Draft</div>");

		_fragmentEntryLocalService.updateDraft(draftFragmentEntry);

		super.testExportImportData();

		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.getFragmentCollection(
				fragmentEntry.getFragmentCollectionId());

		Group targetGroup = getTargetGroup();

		FragmentCollection targetFragmentCollection =
			_fragmentCollectionLocalService.
				getFragmentCollectionByExternalReferenceCode(
					fragmentCollection.getExternalReferenceCode(),
					targetGroup.getGroupId());

		FragmentEntry targetFragmentEntry = _getFragmentEntry(
			fragmentEntry.getExternalReferenceCode(), targetGroup.getGroupId());

		JSONAssert.assertEquals(
			configuration, targetFragmentEntry.getConfiguration(), false);
		Assert.assertEquals(
			fragmentEntry.getCss(), targetFragmentEntry.getCss());
		Assert.assertEquals(
			targetFragmentCollection.getFragmentCollectionId(),
			targetFragmentEntry.getFragmentCollectionId());
		Assert.assertEquals(
			fragmentEntry.getFragmentEntryKey(),
			targetFragmentEntry.getFragmentEntryKey());
		Assert.assertEquals(
			fragmentEntry.getHtml(), targetFragmentEntry.getHtml());
		Assert.assertEquals(fragmentEntry.getJs(), targetFragmentEntry.getJs());
		Assert.assertEquals(
			fragmentEntry.getName(), targetFragmentEntry.getName());

		FragmentEntry targetDraftFragmentEntry =
			_fragmentEntryLocalService.fetchDraft(
				targetFragmentEntry.getFragmentEntryId());

		Assert.assertEquals(
			"<div>Draft</div>", targetDraftFragmentEntry.getHtml());
	}

	@Test
	@TestInfo({"LPD-117534", "LPS-129852", "LPS-167932"})
	public void testPublishLayouts() throws Exception {
		GroupTestUtil.enableLocalStaging(getGroup());

		_testPublishLayoutsWithFragmentEntryLink();
		_testPublishLayoutsWithFragmentEntryLinkAddingDropZone();
	}

	@Override
	protected void addEntry(String externalReferenceCode, long groupId)
		throws Exception {

		_addFragmentEntry(
			StringPool.BLANK, externalReferenceCode,
			_addFragmentCollection(groupId), RandomTestUtil.randomString());
	}

	@Override
	protected void deleteEntry(String externalReferenceCode, long groupId)
		throws Exception {

		_fragmentEntryLocalService.deleteFragmentEntry(
			_getFragmentEntry(externalReferenceCode, groupId));
	}

	@Override
	protected long getCreatorUserId(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentEntry fragmentEntry = _getFragmentEntry(
			externalReferenceCode, groupId);

		return fragmentEntry.getUserId();
	}

	@Override
	protected String getEntityClassName() {
		return Fragment.class.getName();
	}

	@Override
	protected long getPrimaryKey(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentEntry fragmentEntry = _getFragmentEntry(
			externalReferenceCode, groupId);

		return fragmentEntry.getFragmentEntryId();
	}

	@Override
	protected boolean hasEntry(String externalReferenceCode, long groupId) {
		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.
				fetchFragmentEntryByExternalReferenceCode(
					externalReferenceCode, groupId);

		if (fragmentEntry == null) {
			return false;
		}

		return true;
	}

	@Override
	protected boolean supportsComments() {
		return false;
	}

	@Override
	protected boolean supportsEmptyEntries() {
		return false;
	}

	@Override
	protected boolean supportsPermissions() {
		return false;
	}

	@Override
	protected void updateCreatorUserId(
			String externalReferenceCode, long groupId, long userId)
		throws Exception {

		FragmentEntry draftFragmentEntry = _getDraftFragmentEntry(
			externalReferenceCode, groupId);

		draftFragmentEntry.setUserId(userId);

		_fragmentEntryLocalService.publishDraft(
			_fragmentEntryLocalService.updateDraft(draftFragmentEntry));
	}

	@Override
	protected void updateEntry(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentEntry draftFragmentEntry = _getDraftFragmentEntry(
			externalReferenceCode, groupId);

		draftFragmentEntry.setName(RandomTestUtil.randomString());

		_fragmentEntryLocalService.publishDraft(
			_fragmentEntryLocalService.updateDraft(draftFragmentEntry));
	}

	@Override
	protected void updateModifiedDate(
			String externalReferenceCode, long groupId, Date modifiedDate)
		throws Exception {

		FragmentEntry draftFragmentEntry = _getDraftFragmentEntry(
			externalReferenceCode, groupId);

		draftFragmentEntry.setModifiedDate(modifiedDate);

		_fragmentEntryLocalService.publishDraft(
			_fragmentEntryLocalService.updateDraft(draftFragmentEntry));
	}

	private FragmentCollection _addFragmentCollection(long groupId)
		throws Exception {

		return _fragmentCollectionLocalService.addFragmentCollection(
			null, TestPropsValues.getUserId(), groupId,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), false,
			ServiceContextTestUtil.getServiceContext(
				groupId, TestPropsValues.getUserId()));
	}

	private FragmentEntry _addFragmentEntry(
			String configuration, String externalReferenceCode,
			FragmentCollection fragmentCollection, String html)
		throws Exception {

		return _fragmentEntryLocalService.addFragmentEntry(
			externalReferenceCode, TestPropsValues.getUserId(),
			fragmentCollection.getGroupId(),
			fragmentCollection.getFragmentCollectionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), html, RandomTestUtil.randomString(),
			false, configuration, null, 0, false, false,
			FragmentConstants.TYPE_COMPONENT, null,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(
				fragmentCollection.getGroupId(), TestPropsValues.getUserId()));
	}

	private void _addHeadingFragmentEntryLinks(
			String itemId, Layout layout, Locale locale,
			long segmentsExperienceId, ServiceContext serviceContext,
			String... contents)
		throws Exception {

		LayoutStructure layoutStructure =
			_layoutStructureProvider.getLayoutStructure(
				layout.getPlid(), segmentsExperienceId);

		FragmentStyledLayoutStructureItem fragmentStyledLayoutStructureItem =
			(FragmentStyledLayoutStructureItem)
				layoutStructure.getLayoutStructureItem(itemId);

		List<String> childrenItemIds =
			fragmentStyledLayoutStructureItem.getChildrenItemIds();

		Assert.assertEquals(
			childrenItemIds.toString(), contents.length,
			childrenItemIds.size());

		FragmentEntry fragmentEntry =
			_fragmentCollectionContributorRegistry.getFragmentEntry(
				"BASIC_COMPONENT-heading");

		for (int i = 0; i < childrenItemIds.size(); i++) {
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				_fragmentEntryLinkLocalService.addFragmentEntryLink(
					null, TestPropsValues.getUserId(), layout.getGroupId(),
					null, fragmentEntry.getExternalReferenceCode(), null,
					segmentsExperienceId, layout.getPlid(),
					fragmentEntry.getCss(), fragmentEntry.getHtml(),
					fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
					JSONUtil.put(
						FragmentEntryProcessorConstants.
							KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
						JSONUtil.put(
							"element-text",
							JSONUtil.put(
								LocaleUtil.toLanguageId(locale), contents[i]))
					).toString(),
					StringPool.BLANK, 0, StringPool.BLANK,
					fragmentEntry.getType(), serviceContext),
				layout, childrenItemIds.get(i), 0, segmentsExperienceId);
		}
	}

	private void _assertHTML(String html, String... strings) {
		String content = html;

		for (String string : strings) {
			Assert.assertTrue(content.contains(string));

			content = content.substring(content.indexOf(string));
		}
	}

	private FragmentEntry _getDraftFragmentEntry(
			String externalReferenceCode, long groupId)
		throws Exception {

		FragmentEntry fragmentEntry = _getFragmentEntry(
			externalReferenceCode, groupId);

		return _fragmentEntryLocalService.getDraft(
			fragmentEntry.getFragmentEntryId());
	}

	private FragmentEntry _getFragmentEntry(
			String externalReferenceCode, long groupId)
		throws Exception {

		return _fragmentEntryLocalService.
			getFragmentEntryByExternalReferenceCode(
				externalReferenceCode, groupId);
	}

	private String _getRandomExternalReferenceCode() {
		return StringUtil.toLowerCase(RandomTestUtil.randomString());
	}

	private void _testPublishLayoutsWithFragmentEntryLink() throws Exception {
		Group group = getGroup();

		Group stagingGroup = group.getStagingGroup();

		FragmentEntry stagingFragmentEntry = _addFragmentEntry(
			StringPool.BLANK, _getRandomExternalReferenceCode(),
			_addFragmentCollection(stagingGroup.getGroupId()),
			RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(stagingGroup);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), stagingGroup.getGroupId(),
				null, stagingFragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid()),
				layout.getPlid(), stagingFragmentEntry.getCss(),
				stagingFragmentEntry.getHtml(), stagingFragmentEntry.getJs(),
				stagingFragmentEntry.getConfiguration(), StringPool.BLANK,
				StringPool.BLANK, 0, StringPool.BLANK,
				stagingFragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext(
					stagingGroup.getGroupId(), TestPropsValues.getUserId()));

		stagingFragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			TestPropsValues.getUserId(),
			stagingFragmentEntry.getFragmentEntryId(),
			stagingFragmentEntry.getFragmentCollectionId(),
			stagingFragmentEntry.getName(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), false,
			"{fieldSets: []}", StringPool.BLANK,
			stagingFragmentEntry.getPreviewFileEntryId(), false,
			stagingFragmentEntry.getTypeOptions(),
			WorkflowConstants.STATUS_APPROVED);

		ExportImportTestUtil.publishLayoutsRangeFromLastPublishedDate(
			stagingGroup, group);

		FragmentEntry liveFragmentEntry = _getFragmentEntry(
			stagingFragmentEntry.getExternalReferenceCode(),
			group.getGroupId());

		JSONAssert.assertEquals(
			stagingFragmentEntry.getConfiguration(),
			liveFragmentEntry.getConfiguration(), false);
		Assert.assertEquals(
			stagingFragmentEntry.getCss(), liveFragmentEntry.getCss());
		Assert.assertNotEquals(
			fragmentEntryLink.getCss(), liveFragmentEntry.getCss());
		Assert.assertEquals(
			stagingFragmentEntry.getHtml(), liveFragmentEntry.getHtml());
		Assert.assertNotEquals(
			fragmentEntryLink.getHtml(), liveFragmentEntry.getHtml());
		Assert.assertEquals(
			stagingFragmentEntry.getJs(), liveFragmentEntry.getJs());
		Assert.assertNotEquals(
			fragmentEntryLink.getJs(), liveFragmentEntry.getJs());
	}

	private void _testPublishLayoutsWithFragmentEntryLinkAddingDropZone()
		throws Exception {

		Group group = getGroup();

		Group stagingGroup = group.getStagingGroup();

		FragmentEntry stagingFragmentEntry = _addFragmentEntry(
			StringPool.BLANK, _getRandomExternalReferenceCode(),
			_addFragmentCollection(stagingGroup.getGroupId()),
			"<div class=\"fragment_1\"></div>");

		Layout layout = LayoutTestUtil.addTypeContentLayout(stagingGroup);

		Layout draftLayout = layout.fetchDraftLayout();

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId(), TestPropsValues.getUserId());

		String itemId = ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), stagingGroup.getGroupId(),
				null, stagingFragmentEntry.getExternalReferenceCode(), null,
				segmentsExperienceId, draftLayout.getPlid(),
				stagingFragmentEntry.getCss(), stagingFragmentEntry.getHtml(),
				stagingFragmentEntry.getJs(),
				stagingFragmentEntry.getConfiguration(), StringPool.BLANK,
				StringPool.BLANK, 0, StringPool.BLANK,
				stagingFragmentEntry.getType(), serviceContext),
			draftLayout, null, 0, segmentsExperienceId);

		String dropZoneId1 = RandomTestUtil.randomString();
		String dropZoneId2 = RandomTestUtil.randomString();

		stagingFragmentEntry = _updateFragmentEntryWithPropagation(
			stagingFragmentEntry,
			StringBundler.concat(
				"<div class=\"fragment_1\"><h1> Drop Zone 1 </h1>",
				"<lfr-drop-zone data-lfr-drop-zone-id=\"", dropZoneId1,
				"\"></lfr-drop-zone><h1> Drop Zone 2 </h1>",
				"<lfr-drop-zone data-lfr-drop-zone-id=\"", dropZoneId2,
				"\"></lfr-drop-zone></div>"));

		_addHeadingFragmentEntryLinks(
			itemId, draftLayout, PortalUtil.getSiteDefaultLocale(stagingGroup),
			segmentsExperienceId, serviceContext,
			dropZoneId1 + "HeadingContent", dropZoneId2 + "HeadingContent");

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		_assertHTML(
			ContentLayoutTestUtil.getRenderLayoutHTML(
				layout, _layoutServiceContextHelper, _layoutStructureProvider,
				segmentsExperienceId),
			"<h1> Drop Zone 1 </h1>", dropZoneId1 + "HeadingContent",
			"<h1> Drop Zone 2 </h1>", dropZoneId2 + "HeadingContent");

		ExportImportTestUtil.publishLayoutsRangeFromLastPublishedDate(
			stagingGroup, group);

		FragmentEntry liveFragmentEntry = _getFragmentEntry(
			stagingFragmentEntry.getExternalReferenceCode(),
			group.getGroupId());

		Assert.assertEquals(
			stagingFragmentEntry.getHtml(), liveFragmentEntry.getHtml());

		String addedDropZoneId = RandomTestUtil.randomString();

		stagingFragmentEntry = _updateFragmentEntryWithPropagation(
			stagingFragmentEntry,
			StringBundler.concat(
				"<div class=\"fragment_1\"><h1> Drop Zone 1 </h1>",
				"<lfr-drop-zone data-lfr-drop-zone-id=\"", dropZoneId1,
				"\"></lfr-drop-zone><h1> Added Drop Zone </h1>",
				"<lfr-drop-zone data-lfr-drop-zone-id=\"", addedDropZoneId,
				"\"></lfr-drop-zone><h1> Drop Zone 2 </h1>",
				"<lfr-drop-zone data-lfr-drop-zone-id=\"", dropZoneId2,
				"\"></lfr-drop-zone></div>"));

		_assertHTML(
			ContentLayoutTestUtil.getRenderLayoutHTML(
				layout, _layoutServiceContextHelper, _layoutStructureProvider,
				segmentsExperienceId),
			"<h1> Drop Zone 1 </h1>", dropZoneId1 + "HeadingContent",
			"<h1> Added Drop Zone </h1>", "<h1> Drop Zone 2 </h1>",
			dropZoneId2 + "HeadingContent");

		ExportImportTestUtil.publishLayoutsRangeFromLastPublishedDate(
			stagingGroup, group);

		liveFragmentEntry = _getFragmentEntry(
			stagingFragmentEntry.getExternalReferenceCode(),
			group.getGroupId());

		Assert.assertEquals(
			stagingFragmentEntry.getHtml(), liveFragmentEntry.getHtml());
	}

	private FragmentEntry _updateFragmentEntryWithPropagation(
			FragmentEntry fragmentEntry, String html)
		throws Exception {

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						FragmentServiceConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"propagateChanges", true
						).build())) {

			return _fragmentEntryLocalService.updateFragmentEntry(
				TestPropsValues.getUserId(), fragmentEntry.getFragmentEntryId(),
				fragmentEntry.getFragmentCollectionId(),
				fragmentEntry.getName(), fragmentEntry.getCss(), html,
				fragmentEntry.getJs(), false, fragmentEntry.getConfiguration(),
				StringPool.BLANK, fragmentEntry.getPreviewFileEntryId(), false,
				fragmentEntry.getTypeOptions(),
				WorkflowConstants.STATUS_APPROVED);
		}
	}

	@Inject
	private FragmentCollectionContributorRegistry
		_fragmentCollectionContributorRegistry;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Inject
	private LayoutServiceContextHelper _layoutServiceContextHelper;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}