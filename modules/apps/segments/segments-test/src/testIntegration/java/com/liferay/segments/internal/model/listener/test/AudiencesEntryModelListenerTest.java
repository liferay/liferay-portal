/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.audiences.service.AudiencesEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.exception.DuplicateSegmentsEntryExternalReferenceCodeException;
import com.liferay.segments.exception.RequiredSegmentsEntryException;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.model.SegmentsExperienceAudienceEntryRel;
import com.liferay.segments.service.SegmentsEntryLocalService;
import com.liferay.segments.service.SegmentsExperienceAudienceEntryRelLocalService;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class AudiencesEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_companyGroup = _groupLocalService.getCompanyGroup(
			TestPropsValues.getCompanyId());
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testOnAfterCreate() throws Exception {
		_testOnAfterCreate();
		_testOnAfterCreateWithAudiencesEntrySegmentsEntry();
		_testOnAfterCreateWithSegmentsEntry();
	}

	@Test
	public void testOnAfterUpdate() throws Exception {
		_testOnAfterUpdate();
		_testOnAfterUpdateWithSameExternalReferenceCode();
	}

	@Test
	public void testOnBeforeRemove() throws Exception {
		_testOnBeforeRemove();
		_testOnBeforeRemoveWithSegmentsExperience();
	}

	private AudiencesEntry _addAudiencesEntry(String externalReferenceCode)
		throws Exception {

		return _audiencesEntryLocalService.addAudiencesEntry(
			externalReferenceCode, TestPropsValues.getUserId(),
			"{\"conjunction\": \"AND\", \"rules\": []}",
			RandomTestUtil.randomString(), null);
	}

	private SegmentsEntry _addSegmentsEntry(
			String externalReferenceCode, String source)
		throws Exception {

		return _segmentsEntryLocalService.addSegmentsEntry(
			externalReferenceCode, RandomTestUtil.randomString(),
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(), true, null, source,
			SegmentsEntryConstants.TYPE_DEFAULT,
			ServiceContextTestUtil.getServiceContext(
				_companyGroup.getGroupId()));
	}

	private SegmentsEntry _fetchSegmentsEntry(String externalReferenceCode) {
		return _segmentsEntryLocalService.
			fetchSegmentsEntryByExternalReferenceCode(
				externalReferenceCode, _companyGroup.getGroupId());
	}

	private void _testOnAfterCreate() throws Exception {
		AudiencesEntry audiencesEntry = _addAudiencesEntry(
			RandomTestUtil.randomString());

		SegmentsEntry segmentsEntry = _fetchSegmentsEntry(
			audiencesEntry.getExternalReferenceCode());

		Assert.assertEquals(
			audiencesEntry.getName(),
			segmentsEntry.getName(LocaleUtil.getSiteDefault()));
		Assert.assertEquals(
			SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY,
			segmentsEntry.getSource());
		Assert.assertTrue(
			_segmentsEntryModelResourcePermission.contains(
				_permissionCheckerFactory.create(
					UserTestUtil.addUser(_group.getGroupId())),
				segmentsEntry, ActionKeys.VIEW));
	}

	private void _testOnAfterCreateWithAudiencesEntrySegmentsEntry()
		throws Exception {

		String externalReferenceCode = RandomTestUtil.randomString();

		SegmentsEntry segmentsEntry = _addSegmentsEntry(
			externalReferenceCode,
			SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY);

		AudiencesEntry audiencesEntry = _addAudiencesEntry(
			externalReferenceCode);

		segmentsEntry = _segmentsEntryLocalService.getSegmentsEntry(
			segmentsEntry.getSegmentsEntryId());

		Assert.assertEquals(
			audiencesEntry.getName(),
			segmentsEntry.getName(LocaleUtil.getSiteDefault()));
	}

	private void _testOnAfterCreateWithSegmentsEntry() throws Exception {
		String externalReferenceCode = RandomTestUtil.randomString();

		_addSegmentsEntry(
			externalReferenceCode, SegmentsEntryConstants.SOURCE_DEFAULT);

		AssertUtils.assertFailure(
			DuplicateSegmentsEntryExternalReferenceCodeException.class,
			StringBundler.concat(
				"Duplicate segments entry with external reference code ",
				externalReferenceCode, " and group ",
				_companyGroup.getGroupId()),
			() -> _addAudiencesEntry(externalReferenceCode));
	}

	private void _testOnAfterUpdate() throws Exception {
		AudiencesEntry audiencesEntry = _addAudiencesEntry(
			RandomTestUtil.randomString());

		String originalExternalReferenceCode =
			audiencesEntry.getExternalReferenceCode();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		SegmentsExperience segmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), originalExternalReferenceCode,
				_companyGroup.getExternalReferenceCode(), layout.getPlid());

		_segmentsExperienceAudienceEntryRelLocalService.
			updateSegmentsExperienceAudienceEntryRels(
				TestPropsValues.getUserId(), _group.getGroupId(),
				new String[] {originalExternalReferenceCode},
				segmentsExperience.getExternalReferenceCode());

		SegmentsEntry segmentsEntry = _fetchSegmentsEntry(
			originalExternalReferenceCode);

		audiencesEntry = _audiencesEntryLocalService.updateAudiencesEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			audiencesEntry.getAudiencesEntryId(), audiencesEntry.getJSON(),
			RandomTestUtil.randomString(), null);

		Assert.assertNull(_fetchSegmentsEntry(originalExternalReferenceCode));

		segmentsEntry = _segmentsEntryLocalService.getSegmentsEntry(
			segmentsEntry.getSegmentsEntryId());

		Assert.assertEquals(
			audiencesEntry.getExternalReferenceCode(),
			segmentsEntry.getExternalReferenceCode());
		Assert.assertEquals(
			audiencesEntry.getName(),
			segmentsEntry.getName(LocaleUtil.getSiteDefault()));

		segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(
			audiencesEntry.getExternalReferenceCode(),
			segmentsExperience.getSegmentsEntryERC());

		List<SegmentsExperienceAudienceEntryRel>
			segmentsExperienceAudienceEntryRels =
				_segmentsExperienceAudienceEntryRelLocalService.
					getSegmentsExperienceAudienceEntryRels(
						_group.getGroupId(),
						segmentsExperience.getExternalReferenceCode());

		SegmentsExperienceAudienceEntryRel segmentsExperienceAudienceEntryRel =
			segmentsExperienceAudienceEntryRels.get(0);

		Assert.assertEquals(
			audiencesEntry.getExternalReferenceCode(),
			segmentsExperienceAudienceEntryRel.getAudienceEntryERC());

		Assert.assertEquals(
			segmentsExperienceAudienceEntryRels.toString(), 1,
			segmentsExperienceAudienceEntryRels.size());
	}

	private void _testOnAfterUpdateWithSameExternalReferenceCode()
		throws Exception {

		AudiencesEntry audiencesEntry = _addAudiencesEntry(
			RandomTestUtil.randomString());

		SegmentsEntry segmentsEntry = _fetchSegmentsEntry(
			audiencesEntry.getExternalReferenceCode());

		audiencesEntry = _audiencesEntryLocalService.updateAudiencesEntry(
			audiencesEntry.getExternalReferenceCode(),
			TestPropsValues.getUserId(), audiencesEntry.getAudiencesEntryId(),
			audiencesEntry.getJSON(), RandomTestUtil.randomString(), null);

		segmentsEntry = _segmentsEntryLocalService.getSegmentsEntry(
			segmentsEntry.getSegmentsEntryId());

		Assert.assertEquals(
			audiencesEntry.getExternalReferenceCode(),
			segmentsEntry.getExternalReferenceCode());
		Assert.assertEquals(
			audiencesEntry.getName(),
			segmentsEntry.getName(LocaleUtil.getSiteDefault()));
	}

	private void _testOnBeforeRemove() throws Exception {
		AudiencesEntry audiencesEntry = _addAudiencesEntry(
			RandomTestUtil.randomString());

		_audiencesEntryLocalService.deleteAudiencesEntry(audiencesEntry);

		Assert.assertNull(
			_fetchSegmentsEntry(audiencesEntry.getExternalReferenceCode()));
	}

	private void _testOnBeforeRemoveWithSegmentsExperience() throws Exception {
		AudiencesEntry audiencesEntry = _addAudiencesEntry(
			RandomTestUtil.randomString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		SegmentsTestUtil.addSegmentsExperience(
			_group.getGroupId(), audiencesEntry.getExternalReferenceCode(),
			_companyGroup.getExternalReferenceCode(), layout.getPlid());

		try {
			_audiencesEntryLocalService.deleteAudiencesEntry(audiencesEntry);

			Assert.fail();
		}
		catch (ModelListenerException modelListenerException) {
			Assert.assertTrue(
				modelListenerException.getCause() instanceof
					RequiredSegmentsEntryException);
		}

		Assert.assertNotNull(
			_fetchSegmentsEntry(audiencesEntry.getExternalReferenceCode()));
	}

	@Inject
	private AudiencesEntryLocalService _audiencesEntryLocalService;

	private Group _companyGroup;
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private PermissionCheckerFactory _permissionCheckerFactory;

	@Inject
	private SegmentsEntryLocalService _segmentsEntryLocalService;

	@Inject(
		filter = "model.class.name=com.liferay.segments.model.SegmentsEntry"
	)
	private ModelResourcePermission<SegmentsEntry>
		_segmentsEntryModelResourcePermission;

	@Inject
	private SegmentsExperienceAudienceEntryRelLocalService
		_segmentsExperienceAudienceEntryRelLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}