/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.change.tracking.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author David Truong
 */
@RunWith(Arquillian.class)
public class ViewRelatedEntriesDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, RandomTestUtil.randomString(), null);
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testIsDiscardable() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_updateName(layout);

		Assert.assertTrue(_isDiscardable());
		Assert.assertTrue(_isDiscardable(layout));
	}

	@Test
	public void testIsDiscardableWithAddedFragmentEntryLink() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		FragmentEntryLink draftFragmentEntryLink = null;
		FragmentEntryLink fragmentEntryLink = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			draftFragmentEntryLink =
				ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
					"{}", draftLayout,
					_segmentsExperienceLocalService.
						fetchDefaultSegmentsExperienceId(
							draftLayout.getPlid()));

			ContentLayoutTestUtil.publishLayout(draftLayout, layout);

			fragmentEntryLink = _getFragmentEntryLink(layout);
		}

		Assert.assertFalse(
			_isDiscardableByRow(
				FragmentEntryLink.class,
				draftFragmentEntryLink.getFragmentEntryLinkId()));
		Assert.assertFalse(
			_isDiscardableByRow(
				FragmentEntryLink.class,
				fragmentEntryLink.getFragmentEntryLinkId()));
		Assert.assertTrue(_isDiscardableByRow(Layout.class, layout.getPlid()));
	}

	@Test
	public void testIsDiscardableWithModifiedFragmentEntryLink()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			"{}", draftLayout,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()));

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		FragmentEntryLink fragmentEntryLink = _getFragmentEntryLink(layout);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_fragmentEntryLinkLocalService.updateFragmentEntryLink(
				TestPropsValues.getUserId(),
				fragmentEntryLink.getFragmentEntryLinkId(),
				JSONUtil.put(
					RandomTestUtil.randomString(), RandomTestUtil.randomString()
				).toString(),
				false);
		}

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			_ctCollection.getCtCollectionId(),
			_portal.getClassNameId(FragmentEntryLink.class),
			fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_MODIFICATION, ctEntry.getChangeType());

		Assert.assertTrue(
			_isDiscardableByRow(
				FragmentEntryLink.class,
				fragmentEntryLink.getFragmentEntryLinkId()));
	}

	@Test
	public void testIsDiscardableWithModifiedParentLayout() throws Exception {
		Layout parentLayout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_group, parentLayout.getPlid());

		Layout unrelatedLayout = LayoutTestUtil.addTypeContentLayout(_group);

		_updateName(layout);
		_updateName(parentLayout);
		_updateName(unrelatedLayout);

		Assert.assertFalse(_isDiscardable(layout));
		Assert.assertTrue(_isDiscardable(layout, parentLayout));
		Assert.assertFalse(_isDiscardable(layout, unrelatedLayout));
		Assert.assertTrue(_isDiscardable(parentLayout));
		Assert.assertFalse(_isDiscardableByRow(Layout.class, layout.getPlid()));
	}

	@Test
	public void testIsDiscardableWithMovedLayout() throws Exception {
		Layout parentLayout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_group, parentLayout.getPlid());

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.updatePriority(
				layout.getPlid(), Integer.MAX_VALUE);

			_layoutLocalService.updateParentLayoutIdAndPriority(
				layout.getPlid(), LayoutConstants.DEFAULT_PLID, 0);
		}

		_updateName(layout);

		Assert.assertFalse(_isDiscardable(layout));
		Assert.assertFalse(_isDiscardableByRow(Layout.class, layout.getPlid()));
	}

	private FragmentEntryLink _getFragmentEntryLink(Layout layout) {
		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				_group.getGroupId(), layout.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());

		return fragmentEntryLinks.get(0);
	}

	private boolean _isDiscardable(Layout... layouts) throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.addParameter(
			"id",
			StringUtil.merge(
				TransformUtil.transformToLongArray(
					layouts,
					layout -> {
						CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
							_ctCollection.getCtCollectionId(),
							_portal.getClassNameId(Layout.class),
							layout.getPlid());

						return ctEntry.getCtEntryId();
					})));

		return _isDiscardableByRequest(mockLiferayPortletRenderRequest);
	}

	private boolean _isDiscardableByRequest(
			MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest)
		throws Exception {

		mockLiferayPortletRenderRequest.addParameter(
			"ctCollectionId",
			String.valueOf(_ctCollection.getCtCollectionId()));

		_mvcRenderCommand.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			mockLiferayPortletRenderRequest.getAttribute(
				"VIEW_RELATED_ENTRIES_DISPLAY_CONTEXT"),
			"isDiscardable", new Class<?>[0]);
	}

	private boolean _isDiscardableByRow(Class<?> clazz, long classPK)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.addParameter(
			"modelClassNameId", String.valueOf(_portal.getClassNameId(clazz)));
		mockLiferayPortletRenderRequest.addParameter(
			"modelClassPK", String.valueOf(classPK));

		return _isDiscardableByRequest(mockLiferayPortletRenderRequest);
	}

	private void _updateName(Layout layout) throws Exception {
		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.updateName(
				layout.getPlid(), RandomTestUtil.randomString(),
				LocaleUtil.toLanguageId(LocaleUtil.getDefault()));
		}
	}

	@DeleteAfterTestRun
	private CTCollection _ctCollection;

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTEntryLocalService _ctEntryLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "mvc.command.name=/change_tracking/view_discard",
		type = MVCRenderCommand.class
	)
	private MVCRenderCommand _mvcRenderCommand;

	@Inject
	private Portal _portal;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}