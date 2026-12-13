/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.frontend.js.audiences.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.frontend.js.audiences.ElementVariations;
import com.liferay.frontend.js.audiences.ElementVariationsProvider;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelElementVariationLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.test.util.SegmentsTestUtil;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@FeatureFlag("LPD-85746")
@RunWith(Arquillian.class)
public class ElementVariationsProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetElementVariations() throws Exception {
		_testGetElementVariations();
		_testGetElementVariationsWithDraftLayout();
	}

	private void _addLayoutPageTemplateStructureRelElementVariation(
			Group group, Layout layout, SegmentsExperience segmentsExperience,
			String targetElement)
		throws Exception {

		_layoutPageTemplateStructureRelElementVariationLocalService.
			addOrUpdateLayoutPageTemplateStructureRelElementVariation(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				group.getGroupId(), true, RandomTestUtil.randomString(),
				Collections.emptyMap(), Collections.emptyMap(),
				RandomTestUtil.randomString(), layout.getPlid(),
				segmentsExperience.getExternalReferenceCode(), targetElement,
				new String[] {RandomTestUtil.randomString()},
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private String _getElementVariationsContent(
		Layout layout, SegmentsExperience segmentsExperience) {

		ElementVariations elementVariations =
			_elementVariationsProvider.getElementVariations(
				layout.getPlid(), segmentsExperience.getSegmentsExperienceId());

		return elementVariations.getContent();
	}

	private void _testGetElementVariations() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		SegmentsExperience segmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				group.getGroupId(), layout.getPlid());

		User guestUser = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				guestUser, PermissionCheckerFactoryUtil.create(guestUser))) {

			Assert.assertNotNull(
				_elementVariationsProvider.getElementVariations(
					layout.getPlid(),
					segmentsExperience.getSegmentsExperienceId()));
		}

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				guestUser, PermissionCheckerFactoryUtil.create(guestUser))) {

			Assert.assertNull(
				_elementVariationsProvider.getElementVariations(
					layout.getPlid(),
					segmentsExperience.getSegmentsExperienceId()));
		}
	}

	private void _testGetElementVariationsWithDraftLayout() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		Layout draftLayout = layout.fetchDraftLayout();

		SegmentsExperience segmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				group.getGroupId(), draftLayout.getPlid());

		String targetElement1 = RandomTestUtil.randomString();

		_addLayoutPageTemplateStructureRelElementVariation(
			group, draftLayout, segmentsExperience, targetElement1);

		String content = _getElementVariationsContent(
			draftLayout, segmentsExperience);

		Assert.assertTrue(content, content.contains(targetElement1));

		String targetElement2 = RandomTestUtil.randomString();

		_addLayoutPageTemplateStructureRelElementVariation(
			group, draftLayout, segmentsExperience, targetElement2);

		content = _getElementVariationsContent(draftLayout, segmentsExperience);

		Assert.assertTrue(content, content.contains(targetElement1));
		Assert.assertTrue(content, content.contains(targetElement2));

		User guestUser = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				guestUser, PermissionCheckerFactoryUtil.create(guestUser))) {

			Assert.assertNull(
				_elementVariationsProvider.getElementVariations(
					draftLayout.getPlid(),
					segmentsExperience.getSegmentsExperienceId()));
		}
	}

	@Inject
	private ElementVariationsProvider _elementVariationsProvider;

	@Inject
	private LayoutPageTemplateStructureRelElementVariationLocalService
		_layoutPageTemplateStructureRelElementVariationLocalService;

	@Inject
	private UserLocalService _userLocalService;

}