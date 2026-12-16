/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.search.BaseModelSearchResult;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GroupThreadLocal;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.constants.SegmentsExperimentConstants;
import com.liferay.segments.criteria.Criteria;
import com.liferay.segments.criteria.CriteriaSerializer;
import com.liferay.segments.criteria.contributor.SegmentsCriteriaContributor;
import com.liferay.segments.exception.LockedSegmentsEntryException;
import com.liferay.segments.exception.RequiredSegmentsEntryException;
import com.liferay.segments.exception.SegmentsEntryCriteriaException;
import com.liferay.segments.exception.SegmentsEntryKeyException;
import com.liferay.segments.exception.SegmentsEntryNameException;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsEntryRel;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.model.SegmentsExperiment;
import com.liferay.segments.service.SegmentsEntryLocalService;
import com.liferay.segments.service.SegmentsEntryRelLocalService;
import com.liferay.segments.service.SegmentsEntryRoleLocalService;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.service.SegmentsExperimentLocalService;
import com.liferay.segments.service.persistence.SegmentsEntryUtil;
import com.liferay.segments.test.util.SegmentsEntryTestUtil;
import com.liferay.segments.test.util.SegmentsTestUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author David Arques
 */
@RunWith(Arquillian.class)
public class SegmentsEntryLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		UserTestUtil.setUser(TestPropsValues.getUser());

		_group = GroupTestUtil.addGroup();

		_groups.add(_group);

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
	}

	@Test
	public void testAddSegmentsEntry() throws Exception {
		_testAddSegmentsEntry();
		_testAddSegmentsEntryWithExistingKey();
		_testAddSegmentsEntryWithExistingKeyInAncestorGroup();
		_testAddSegmentsEntryWithInvalidModelCriteria();
		_testAddSegmentsEntryWithReferredSource();
		_testAddSegmentsEntryWithType();
		_testAddSegmentsEntryWithoutName();
		_testAddSegmentsEntryWithoutSource();
	}

	@FeatureFlag(enable = false, value = "LPD-78863")
	@Test
	public void testAddSegmentsEntryActiveWithFeatureFlagDisabled()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			CriteriaSerializer.serialize(new Criteria()),
			SegmentsEntryConstants.SOURCE_DEFAULT,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertFalse(segmentsEntry.isActive());

		segmentsEntry = _segmentsEntryLocalService.updateSegmentsEntry(
			segmentsEntry.getExternalReferenceCode(),
			segmentsEntry.getSegmentsEntryId(),
			segmentsEntry.getSegmentsEntryKey(), segmentsEntry.getNameMap(),
			segmentsEntry.getDescriptionMap(), true,
			segmentsEntry.getCriteria(), segmentsEntry.getType(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertFalse(segmentsEntry.isActive());
	}

	@FeatureFlag(enable = false, value = "LPD-78863")
	@Test
	public void testAddSegmentsEntryActiveWithFeatureFlagDisabledAsahFaroBackendSource()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			CriteriaSerializer.serialize(new Criteria()),
			SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertTrue(segmentsEntry.isActive());
	}

	@FeatureFlag(enable = false, value = "LPD-78863")
	@Test
	public void testAddSegmentsEntryActiveWithFeatureFlagDisabledAudiencesEntrySource()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			CriteriaSerializer.serialize(new Criteria()),
			SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertTrue(segmentsEntry.isActive());
	}

	@FeatureFlag(enable = false, value = "LPD-78863")
	@Test
	public void testAddSegmentsEntryActiveWithFeatureFlagDisabledWithinImport()
		throws Exception {

		ExportImportThreadLocal.setPortletImportInProcess(true);

		try {
			SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(),
				CriteriaSerializer.serialize(new Criteria()),
				SegmentsEntryConstants.SOURCE_DEFAULT,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

			Assert.assertTrue(segmentsEntry.isActive());
		}
		finally {
			ExportImportThreadLocal.setPortletImportInProcess(false);
		}
	}

	@Test
	public void testAddSegmentsEntryClassPKs() throws PortalException {
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		long[] classPKs = {
			RandomTestUtil.nextLong(), RandomTestUtil.nextLong()
		};

		_segmentsEntryLocalService.addSegmentsEntryClassPKs(
			segmentsEntry.getSegmentsEntryId(), classPKs,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		long[] actualClassPKs = TransformUtil.transformToLongArray(
			_segmentsEntryRelLocalService.getSegmentsEntryRels(
				segmentsEntry.getSegmentsEntryId()),
			SegmentsEntryRel::getClassPK);

		Assert.assertTrue(ArrayUtil.containsAll(actualClassPKs, classPKs));
	}

	@Test
	public void testDeleteSegmentsEntries() throws Exception {
		int count = 5;

		for (int i = 0; i < count; i++) {
			SegmentsTestUtil.addSegmentsEntry(_group.getGroupId());
		}

		Assert.assertEquals(
			count,
			SegmentsEntryTestUtil.getSegmentsEntriesCount(_group.getGroupId()));

		_segmentsEntryLocalService.deleteSegmentsEntries(_group.getGroupId());

		Assert.assertEquals(
			0,
			SegmentsEntryTestUtil.getSegmentsEntriesCount(_group.getGroupId()));
	}

	@Test
	public void testDeleteSegmentsEntry() throws Exception {
		_testDeleteSegmentsEntry();
		_testDeleteSegmentsEntryReferencedBySegmentsExperiences();
		_testDeleteSegmentsEntryWithSegmentsEntryRels();
		_testDeleteSegmentsEntryWithSegmentsExperienceInDifferentCompany();
		_testDeleteSegmentsEntryWithSegmentsExperienceInDifferentCompanyWhenDeleteInProcess();
	}

	@Test
	public void testDeleteSegmentsEntryClassPKs() throws PortalException {
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		long[] classPKs = {
			RandomTestUtil.nextLong(), RandomTestUtil.nextLong()
		};

		_segmentsEntryLocalService.addSegmentsEntryClassPKs(
			segmentsEntry.getSegmentsEntryId(), classPKs,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_segmentsEntryLocalService.deleteSegmentsEntryClassPKs(
			segmentsEntry.getSegmentsEntryId(), classPKs);

		Assert.assertEquals(
			0,
			_segmentsEntryRelLocalService.getSegmentsEntryRelsCount(
				segmentsEntry.getSegmentsEntryId()));
	}

	@Test
	public void testGetSegmentsEntries() throws Exception {
		_testGetSegmentsEntriesBySourceWithType();
		_testGetSegmentsEntriesCountWithIncludeAncestorSegmentsEntries();
	}

	@Test
	public void testSearchSegmentsEntries() throws Exception {
		_testSearchSegmentsEntries();
		_testSearchSegmentsEntriesExcludesAudiencesEntrySource();
		_testSearchSegmentsEntriesExcludesRealTimeType();
	}

	@Test
	public void testSearchSegmentsEntriesWithCompanyId()
		throws PortalException {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				segmentsEntry.getCompanyId(), _group.getGroupId(),
				segmentsEntry.getNameCurrentValue(), new LinkedHashMap<>(), 0,
				1, null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertEquals(segmentsEntry, segmentsEntries.get(0));

		Assert.assertEquals(
			segmentsEntries.toString(), 1, segmentsEntries.size());
	}

	@Test
	public void testSearchSegmentsEntriesWithCompanyIdAndExcludedSegmentsEntryIds()
		throws PortalException {

		List<SegmentsEntry> initialSegmentsEntries =
			_segmentsEntryLocalService.getSegmentsEntries(0, 100);

		long[] excludedSegmentsEntryIds =
			new long[initialSegmentsEntries.size() + 1];

		for (int i = 0; i < initialSegmentsEntries.size(); i++) {
			SegmentsEntry segmentsEntry = initialSegmentsEntries.get(i);

			excludedSegmentsEntryIds[i] = segmentsEntry.getSegmentsEntryId();
		}

		SegmentsEntry segmentsEntry1 = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		excludedSegmentsEntryIds[initialSegmentsEntries.size()] =
			segmentsEntry1.getSegmentsEntryId();

		SegmentsEntry segmentsEntry2 = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				_group.getCompanyId(), _group.getGroupId(), null,
				LinkedHashMapBuilder.<String, Object>put(
					"excludedSegmentsEntryIds", excludedSegmentsEntryIds
				).build(),
				0, 10, null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertEquals(segmentsEntry2, segmentsEntries.get(0));

		Assert.assertEquals(
			segmentsEntries.toString(), 1, segmentsEntries.size());
	}

	@Test
	public void testSearchSegmentsEntriesWithCompanyIdAndExcludedSources()
		throws PortalException {

		List<SegmentsEntry> initialSegmentsEntries =
			_segmentsEntryLocalService.getSegmentsEntries(0, 100);

		long[] excludedSegmentsEntryIds =
			new long[initialSegmentsEntries.size()];

		for (int i = 0; i < initialSegmentsEntries.size(); i++) {
			SegmentsEntry segmentsEntry = initialSegmentsEntries.get(i);

			excludedSegmentsEntryIds[i] = segmentsEntry.getSegmentsEntryId();
		}

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		SegmentsTestUtil.addSegmentsEntry(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			CriteriaSerializer.serialize(new Criteria()),
			SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				segmentsEntry.getCompanyId(), _group.getGroupId(), null,
				LinkedHashMapBuilder.<String, Object>put(
					"excludedSegmentsEntryIds", excludedSegmentsEntryIds
				).put(
					"excludedSources",
					new String[] {
						SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND
					}
				).build(),
				0, 1, null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertEquals(segmentsEntry, segmentsEntries.get(0));

		Assert.assertEquals(
			segmentsEntries.toString(), 1, segmentsEntries.size());
	}

	@Test
	public void testSearchSegmentsEntriesWithCompanyIdAndRoleIds()
		throws PortalException {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		_segmentsEntryRoleLocalService.addSegmentsEntryRole(
			segmentsEntry.getSegmentsEntryId(), _role.getRoleId(),
			ServiceContextTestUtil.getServiceContext());

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				segmentsEntry.getCompanyId(), _group.getGroupId(), null,
				LinkedHashMapBuilder.<String, Object>put(
					"roleIds", new long[] {_role.getRoleId()}
				).build(),
				0, 1, null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertEquals(segmentsEntry, segmentsEntries.get(0));

		Assert.assertEquals(
			segmentsEntries.toString(), 1, segmentsEntries.size());
	}

	@Test
	public void testSearchSegmentsEntriesWithExcludedSegmentsEntryIds()
		throws PortalException {

		SegmentsEntry segmentsEntry1 = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());
		SegmentsEntry segmentsEntry2 = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				segmentsEntry1.getCompanyId(), segmentsEntry1.getGroupId(),
				null,
				LinkedHashMapBuilder.<String, Object>put(
					"excludedSegmentsEntryIds",
					new long[] {segmentsEntry1.getSegmentsEntryId()}
				).build(),
				0, 1, null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertEquals(segmentsEntry2, segmentsEntries.get(0));

		Assert.assertEquals(
			segmentsEntries.toString(), 1, segmentsEntries.size());
	}

	@Test
	public void testSearchSegmentsEntriesWithExcludedSources()
		throws PortalException {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		SegmentsTestUtil.addSegmentsEntry(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			CriteriaSerializer.serialize(new Criteria()),
			SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				segmentsEntry.getCompanyId(), segmentsEntry.getGroupId(), null,
				LinkedHashMapBuilder.<String, Object>put(
					"excludedSources",
					new String[] {
						SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND
					}
				).build(),
				0, 1, null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertEquals(segmentsEntry, segmentsEntries.get(0));

		Assert.assertEquals(
			segmentsEntries.toString(), 1, segmentsEntries.size());
	}

	@Test
	public void testSearchSegmentsEntriesWithRoleIds() throws PortalException {
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		_segmentsEntryRoleLocalService.addSegmentsEntryRole(
			segmentsEntry.getSegmentsEntryId(), _role.getRoleId(),
			ServiceContextTestUtil.getServiceContext());

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				segmentsEntry.getCompanyId(), segmentsEntry.getGroupId(), null,
				LinkedHashMapBuilder.<String, Object>put(
					"roleIds", new long[] {_role.getRoleId()}
				).build(),
				0, 1, null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertEquals(segmentsEntry, segmentsEntries.get(0));

		Assert.assertEquals(
			segmentsEntries.toString(), 1, segmentsEntries.size());
	}

	@Test
	public void testUpdateSegmentsEntry() throws Exception {
		_testUpdateSegmentsEntry();
		_testUpdateSegmentsEntryUsedByDraftSegmentsExperiment();
		_testUpdateSegmentsEntryUsedByRunningSegmentsExperiment();
		_testUpdateSegmentsEntryWithAsahFaroBackendSource();
		_testUpdateSegmentsEntryWithExistingKey();
		_testUpdateSegmentsEntryWithOutdatedReferredSource();
		_testUpdateSegmentsEntryWithReferredSource();
	}

	private SegmentsEntry _addCompanyGroupSegmentsEntry(
			long companyId, String externalReferenceCode)
		throws Exception {

		User adminUser = UserTestUtil.getAdminUser(companyId);
		Group companyGroup = _groupLocalService.getCompanyGroup(companyId);

		return _segmentsEntryLocalService.addSegmentsEntry(
			externalReferenceCode, RandomTestUtil.randomString(),
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(), true, null,
			SegmentsEntryConstants.SOURCE_DEFAULT,
			SegmentsEntryConstants.TYPE_DEFAULT,
			ServiceContextTestUtil.getServiceContext(
				companyId, companyGroup.getGroupId(), adminUser.getUserId()));
	}

	private SegmentsExperience _addCompanyGroupSegmentsExperience(
			String externalReferenceCode)
		throws Exception {

		Group companyGroup = _groupLocalService.getCompanyGroup(
			TestPropsValues.getCompanyId());

		return _segmentsExperienceLocalService.addSegmentsExperience(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			externalReferenceCode, companyGroup.getExternalReferenceCode(), 0,
			RandomTestUtil.randomLocaleStringMap(), RandomTestUtil.randomInt(),
			false, new UnicodeProperties(true),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private SegmentsEntry _addSegmentsEntry(int type) throws Exception {
		return _addSegmentsEntry(RandomTestUtil.randomString(), type);
	}

	private SegmentsEntry _addSegmentsEntry(String name, int type)
		throws Exception {

		return SegmentsTestUtil.addSegmentsEntry(
			RandomTestUtil.randomString(), name, RandomTestUtil.randomString(),
			CriteriaSerializer.serialize(new Criteria()),
			SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND, type,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private SegmentsExperiment _addSegmentsExperiment(
			SegmentsEntry segmentsEntry)
		throws Exception {

		SegmentsExperience segmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), segmentsEntry.getExternalReferenceCode(),
				null, 0);

		return SegmentsTestUtil.addSegmentsExperiment(
			_group.getGroupId(), segmentsExperience.getSegmentsExperienceId(),
			0);
	}

	private int _getSegmentsEntriesCount(
			long groupId, String[] sources, int[] types)
		throws Exception {

		return TransactionTestUtil.invoke(
			SegmentsEntryUtil.getPersistence(),
			segmentsEntryPersistence -> segmentsEntryPersistence.countByG_SRC_T(
				PortalUtil.getCurrentAndAncestorSiteGroupIds(groupId), sources,
				types));
	}

	private SegmentsEntry _setType(SegmentsEntry segmentsEntry, int type)
		throws Exception {

		segmentsEntry.setType(type);

		return _segmentsEntryLocalService.updateSegmentsEntry(segmentsEntry);
	}

	private void _testAddSegmentsEntry() throws Exception {
		String segmentsEntryKey = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String description = RandomTestUtil.randomString();
		String criteria = CriteriaSerializer.serialize(new Criteria());

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId(), segmentsEntryKey, name, description, criteria);

		Assert.assertEquals(
			StringUtil.toUpperCase(segmentsEntryKey.trim()),
			segmentsEntry.getSegmentsEntryKey());
		Assert.assertEquals(
			name, segmentsEntry.getName(LocaleUtil.getDefault()));
		Assert.assertEquals(
			description, segmentsEntry.getDescription(LocaleUtil.getDefault()));
		Assert.assertTrue(segmentsEntry.isActive());
		Assert.assertEquals(criteria, segmentsEntry.getCriteria());
		Assert.assertEquals(
			SegmentsEntryConstants.SOURCE_DEFAULT, segmentsEntry.getSource());

		Assert.assertEquals(
			1,
			SegmentsEntryTestUtil.getSegmentsEntriesCount(_group.getGroupId()));
	}

	private void _testAddSegmentsEntryWithExistingKey() throws Exception {
		String segmentsEntryKey = RandomTestUtil.randomString();

		SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId(), segmentsEntryKey,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		AssertUtils.assertFailure(
			SegmentsEntryKeyException.class, null,
			() -> SegmentsTestUtil.addSegmentsEntry(
				_group.getGroupId(), segmentsEntryKey,
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));
	}

	private void _testAddSegmentsEntryWithExistingKeyInAncestorGroup()
		throws Exception {

		String segmentsEntryKey = RandomTestUtil.randomString();

		SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId(), segmentsEntryKey,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Group childGroup = GroupTestUtil.addGroup(_group.getGroupId());

		_groups.add(0, childGroup);

		AssertUtils.assertFailure(
			SegmentsEntryKeyException.class, null,
			() -> SegmentsTestUtil.addSegmentsEntry(
				childGroup.getGroupId(), segmentsEntryKey,
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));
	}

	private void _testAddSegmentsEntryWithInvalidModelCriteria()
		throws Exception {

		Criteria criteria = new Criteria();

		criteria.addCriterion(
			"user", Criteria.Type.MODEL, "''.getClass()",
			Criteria.Conjunction.AND);

		Assert.assertThrows(
			SegmentsEntryCriteriaException.class,
			() -> SegmentsTestUtil.addSegmentsEntry(
				_group.getGroupId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				CriteriaSerializer.serialize(criteria)));
	}

	private void _testAddSegmentsEntryWithReferredSource() throws Exception {
		Criteria criteria = new Criteria();

		_segmentsEntrySegmentsCriteriaContributor.contribute(
			criteria,
			String.format(
				"(segmentsEntryIds eq '%s') and (segmentsEntryIds eq '%s')",
				RandomTestUtil.nextLong(), RandomTestUtil.nextLong()),
			Criteria.Conjunction.AND);

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId(), CriteriaSerializer.serialize(criteria));

		Assert.assertEquals(
			SegmentsEntryConstants.SOURCE_REFERRED, segmentsEntry.getSource());
	}

	private void _testAddSegmentsEntryWithType() throws Exception {
		SegmentsEntry segmentsEntry = _addSegmentsEntry(
			SegmentsEntryConstants.TYPE_DEFAULT);

		Assert.assertEquals(
			SegmentsEntryConstants.TYPE_BATCH, segmentsEntry.getType());

		segmentsEntry = SegmentsTestUtil.addSegmentsEntry(_group.getGroupId());

		Assert.assertEquals(
			SegmentsEntryConstants.TYPE_DEFAULT, segmentsEntry.getType());

		segmentsEntry = _addSegmentsEntry(
			SegmentsEntryConstants.TYPE_REAL_TIME);

		Assert.assertEquals(
			SegmentsEntryConstants.TYPE_REAL_TIME, segmentsEntry.getType());
	}

	private void _testAddSegmentsEntryWithoutName() throws Exception {
		Locale defaultLocale = LocaleUtil.getDefault();

		AssertUtils.assertFailure(
			SegmentsEntryNameException.class,
			"Name is null for locale " + defaultLocale.getDisplayName(),
			() -> SegmentsTestUtil.addSegmentsEntry(
				_group.getGroupId(), RandomTestUtil.randomString(),
				StringPool.BLANK, StringPool.BLANK,
				CriteriaSerializer.serialize(new Criteria())));
	}

	private void _testAddSegmentsEntryWithoutSource() throws Exception {
		SegmentsEntry segmentsEntry =
			_segmentsEntryLocalService.addSegmentsEntry(
				null, RandomTestUtil.randomString(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomBoolean(),
				CriteriaSerializer.serialize(new Criteria()), null,
				SegmentsEntryConstants.TYPE_DEFAULT,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			SegmentsEntryConstants.SOURCE_DEFAULT, segmentsEntry.getSource());
	}

	private void _testDeleteSegmentsEntry() throws Exception {
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		_segmentsEntryLocalService.deleteSegmentsEntry(
			segmentsEntry.getSegmentsEntryId());

		Assert.assertEquals(
			0,
			SegmentsEntryTestUtil.getSegmentsEntriesCount(_group.getGroupId()));
	}

	private void _testDeleteSegmentsEntryReferencedBySegmentsExperiences()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		_segmentsExperienceLocalService.addSegmentsExperience(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			segmentsEntry.getExternalReferenceCode(), null, 0,
			RandomTestUtil.randomLocaleStringMap(), RandomTestUtil.randomInt(),
			false, new UnicodeProperties(true),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		AssertUtils.assertFailure(
			RequiredSegmentsEntryException.
				MustNotDeleteSegmentsEntryReferencedBySegmentsExperiences.class,
			String.format(
				"Segments entry %s cannot be deleted because it is " +
					"referenced by one or more segments experiences",
				segmentsEntry.getSegmentsEntryId()),
			() -> _segmentsEntryLocalService.deleteSegmentsEntry(
				segmentsEntry.getSegmentsEntryId()));
	}

	private void _testDeleteSegmentsEntryWithSegmentsEntryRels()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		int count = 5;

		for (int i = 0; i < count; i++) {
			_segmentsEntryRelLocalService.addSegmentsEntryRel(
				segmentsEntry.getSegmentsEntryId(), 0, i, serviceContext);
		}

		List<SegmentsEntryRel> segmentsEntryRels =
			_segmentsEntryRelLocalService.getSegmentsEntryRels(
				segmentsEntry.getSegmentsEntryId());

		Assert.assertEquals(
			segmentsEntryRels.toString(), count, segmentsEntryRels.size());

		_segmentsEntryLocalService.deleteSegmentsEntry(segmentsEntry);

		segmentsEntryRels = _segmentsEntryRelLocalService.getSegmentsEntryRels(
			segmentsEntry.getSegmentsEntryId());

		Assert.assertEquals(
			segmentsEntryRels.toString(), 0, segmentsEntryRels.size());
	}

	private void _testDeleteSegmentsEntryWithSegmentsExperienceInDifferentCompany()
		throws Exception {

		Company company = CompanyTestUtil.addCompany();
		String externalReferenceCode = RandomTestUtil.randomString();

		SegmentsEntry segmentsEntry = _addCompanyGroupSegmentsEntry(
			company.getCompanyId(), externalReferenceCode);

		SegmentsExperience segmentsExperience =
			_addCompanyGroupSegmentsExperience(externalReferenceCode);

		_segmentsEntryLocalService.deleteSegmentsEntry(segmentsEntry);

		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));
	}

	private void _testDeleteSegmentsEntryWithSegmentsExperienceInDifferentCompanyWhenDeleteInProcess()
		throws Exception {

		Company company = CompanyTestUtil.addCompany();
		String externalReferenceCode = RandomTestUtil.randomString();

		SegmentsEntry segmentsEntry = _addCompanyGroupSegmentsEntry(
			company.getCompanyId(), externalReferenceCode);

		SegmentsExperience segmentsExperience =
			_addCompanyGroupSegmentsExperience(externalReferenceCode);

		GroupThreadLocal.setDeleteInProcess(true);

		_segmentsEntryLocalService.deleteSegmentsEntry(segmentsEntry);

		GroupThreadLocal.setDeleteInProcess(false);

		Assert.assertNotNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));
	}

	private void _testGetSegmentsEntriesBySourceWithType() throws Exception {
		String[] sources = {SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND};

		int batchCount = _getSegmentsEntriesCount(
			_group.getGroupId(), sources,
			new int[] {
				SegmentsEntryConstants.TYPE_BATCH,
				SegmentsEntryConstants.TYPE_DEFAULT
			});
		int realTimeCount = _getSegmentsEntriesCount(
			_group.getGroupId(), sources,
			new int[] {SegmentsEntryConstants.TYPE_REAL_TIME});

		SegmentsEntry batchSegmentsEntry = _addSegmentsEntry(
			SegmentsEntryConstants.TYPE_BATCH);
		SegmentsEntry defaultSegmentsEntry = _setType(
			_addSegmentsEntry(SegmentsEntryConstants.TYPE_DEFAULT),
			SegmentsEntryConstants.TYPE_DEFAULT);
		SegmentsEntry realTimeSegmentsEntry = _addSegmentsEntry(
			SegmentsEntryConstants.TYPE_REAL_TIME);

		List<SegmentsEntry> segmentsEntries =
			_segmentsEntryLocalService.getSegmentsEntries(
				_group.getGroupId(), sources,
				new int[] {
					SegmentsEntryConstants.TYPE_BATCH,
					SegmentsEntryConstants.TYPE_DEFAULT
				},
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertTrue(
			segmentsEntries.toString(),
			segmentsEntries.contains(batchSegmentsEntry));
		Assert.assertTrue(
			segmentsEntries.toString(),
			segmentsEntries.contains(defaultSegmentsEntry));
		Assert.assertFalse(
			segmentsEntries.toString(),
			segmentsEntries.contains(realTimeSegmentsEntry));

		Assert.assertEquals(
			batchCount + 2,
			_getSegmentsEntriesCount(
				_group.getGroupId(), sources,
				new int[] {
					SegmentsEntryConstants.TYPE_BATCH,
					SegmentsEntryConstants.TYPE_DEFAULT
				}));

		segmentsEntries = _segmentsEntryLocalService.getSegmentsEntries(
			_group.getGroupId(), sources,
			new int[] {SegmentsEntryConstants.TYPE_REAL_TIME},
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertFalse(
			segmentsEntries.toString(),
			segmentsEntries.contains(batchSegmentsEntry));
		Assert.assertTrue(
			segmentsEntries.toString(),
			segmentsEntries.contains(realTimeSegmentsEntry));

		Assert.assertEquals(
			realTimeCount + 1,
			_getSegmentsEntriesCount(
				_group.getGroupId(), sources,
				new int[] {SegmentsEntryConstants.TYPE_REAL_TIME}));
	}

	private void _testGetSegmentsEntriesCountWithIncludeAncestorSegmentsEntries()
		throws Exception {

		SegmentsTestUtil.addSegmentsEntry(_group.getGroupId());

		Group childGroup = GroupTestUtil.addGroup(_group.getGroupId());

		_groups.add(0, childGroup);

		int segmentsEntriesCount =
			SegmentsEntryTestUtil.getSegmentsEntriesCount(
				childGroup.getGroupId());

		Assert.assertTrue(segmentsEntriesCount > 0);
	}

	private void _testSearchSegmentsEntries() throws Exception {
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				segmentsEntry.getCompanyId(), segmentsEntry.getGroupId(),
				segmentsEntry.getNameCurrentValue(), new LinkedHashMap<>(), 0,
				1, null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertEquals(segmentsEntry, segmentsEntries.get(0));

		Assert.assertEquals(
			segmentsEntries.toString(), 1, segmentsEntries.size());
	}

	private void _testSearchSegmentsEntriesExcludesAudiencesEntrySource()
		throws Exception {

		String name = RandomTestUtil.randomString();

		SegmentsEntry audiencesEntrySegmentsEntry =
			SegmentsTestUtil.addSegmentsEntry(
				RandomTestUtil.randomString(), name,
				RandomTestUtil.randomString(), null,
				SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		SegmentsEntry defaultSegmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			RandomTestUtil.randomString(), name, RandomTestUtil.randomString(),
			CriteriaSerializer.serialize(new Criteria()),
			SegmentsEntryConstants.SOURCE_DEFAULT,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				defaultSegmentsEntry.getCompanyId(), _group.getGroupId(), name,
				new LinkedHashMap<>(), QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertFalse(
			segmentsEntries.contains(audiencesEntrySegmentsEntry));
		Assert.assertTrue(segmentsEntries.contains(defaultSegmentsEntry));
	}

	private void _testSearchSegmentsEntriesExcludesRealTimeType()
		throws Exception {

		String name = RandomTestUtil.randomString();

		SegmentsEntry batchSegmentsEntry = _addSegmentsEntry(
			name, SegmentsEntryConstants.TYPE_BATCH);
		SegmentsEntry realTimeSegmentsEntry = _addSegmentsEntry(
			name, SegmentsEntryConstants.TYPE_REAL_TIME);

		BaseModelSearchResult<SegmentsEntry> baseModelSearchResult =
			_segmentsEntryLocalService.searchSegmentsEntries(
				batchSegmentsEntry.getCompanyId(), _group.getGroupId(), name,
				new LinkedHashMap<>(), QueryUtil.ALL_POS, QueryUtil.ALL_POS,
				null);

		List<SegmentsEntry> segmentsEntries =
			baseModelSearchResult.getBaseModels();

		Assert.assertTrue(
			segmentsEntries.toString(),
			segmentsEntries.contains(batchSegmentsEntry));
		Assert.assertFalse(
			segmentsEntries.toString(),
			segmentsEntries.contains(realTimeSegmentsEntry));
	}

	private void _testUpdateSegmentsEntry() throws Exception {
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		String segmentsEntryKey = RandomTestUtil.randomString();

		Map<Locale, String> nameMap = HashMapBuilder.put(
			LocaleUtil.getDefault(), RandomTestUtil.randomString()
		).build();

		Map<Locale, String> descriptionMap = HashMapBuilder.put(
			LocaleUtil.getDefault(), RandomTestUtil.randomString()
		).build();

		String criteria = CriteriaSerializer.serialize(new Criteria());

		SegmentsEntry updatedSegmentsEntry =
			_segmentsEntryLocalService.updateSegmentsEntry(
				null, segmentsEntry.getSegmentsEntryId(), segmentsEntryKey,
				nameMap, descriptionMap, false, criteria,
				segmentsEntry.getType(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			StringUtil.toUpperCase(segmentsEntryKey.trim()),
			updatedSegmentsEntry.getSegmentsEntryKey());
		Assert.assertEquals(
			nameMap.get(LocaleUtil.getDefault()),
			updatedSegmentsEntry.getName(LocaleUtil.getDefault()));
		Assert.assertEquals(
			descriptionMap.get(LocaleUtil.getDefault()),
			updatedSegmentsEntry.getDescription(LocaleUtil.getDefault()));
		Assert.assertFalse(updatedSegmentsEntry.isActive());
		Assert.assertEquals(criteria, updatedSegmentsEntry.getCriteria());

		Assert.assertEquals(
			1,
			SegmentsEntryTestUtil.getSegmentsEntriesCount(_group.getGroupId()));
	}

	private void _testUpdateSegmentsEntryUsedByDraftSegmentsExperiment()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		_addSegmentsExperiment(segmentsEntry);

		_segmentsEntryLocalService.updateSegmentsEntry(
			null, segmentsEntry.getSegmentsEntryId(),
			segmentsEntry.getSegmentsEntryKey(), segmentsEntry.getNameMap(),
			segmentsEntry.getDescriptionMap(), segmentsEntry.isActive(),
			segmentsEntry.getCriteria(), segmentsEntry.getType(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private void _testUpdateSegmentsEntryUsedByRunningSegmentsExperiment()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		SegmentsExperiment segmentsExperiment = _addSegmentsExperiment(
			segmentsEntry);

		_segmentsExperimentLocalService.updateSegmentsExperimentStatus(
			segmentsExperiment.getSegmentsExperimentId(),
			SegmentsExperimentConstants.STATUS_RUNNING);

		AssertUtils.assertFailure(
			LockedSegmentsEntryException.class, null,
			() -> _segmentsEntryLocalService.updateSegmentsEntry(
				null, segmentsEntry.getSegmentsEntryId(),
				segmentsEntry.getSegmentsEntryKey(), segmentsEntry.getNameMap(),
				segmentsEntry.getDescriptionMap(), segmentsEntry.isActive(),
				segmentsEntry.getCriteria(), segmentsEntry.getType(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId())));
	}

	private void _testUpdateSegmentsEntryWithAsahFaroBackendSource()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			CriteriaSerializer.serialize(new Criteria()),
			SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		SegmentsEntry updatedSegmentsEntry =
			_segmentsEntryLocalService.updateSegmentsEntry(
				null, segmentsEntry.getSegmentsEntryId(),
				segmentsEntry.getSegmentsEntryKey(), segmentsEntry.getNameMap(),
				segmentsEntry.getDescriptionMap(), segmentsEntry.isActive(),
				segmentsEntry.getCriteria(), segmentsEntry.getType(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			SegmentsEntryConstants.SOURCE_ASAH_FARO_BACKEND,
			updatedSegmentsEntry.getSource());
	}

	private void _testUpdateSegmentsEntryWithExistingKey() throws Exception {
		String segmentsEntryKey = RandomTestUtil.randomString();

		SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId(), segmentsEntryKey,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		AssertUtils.assertFailure(
			SegmentsEntryKeyException.class, null,
			() -> _segmentsEntryLocalService.updateSegmentsEntry(
				null, segmentsEntry.getSegmentsEntryId(), segmentsEntryKey,
				segmentsEntry.getNameMap(), segmentsEntry.getDescriptionMap(),
				segmentsEntry.isActive(), segmentsEntry.getCriteria(),
				segmentsEntry.getType(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId())));
	}

	private void _testUpdateSegmentsEntryWithOutdatedReferredSource()
		throws Exception {

		Criteria criteria = new Criteria();

		_segmentsEntrySegmentsCriteriaContributor.contribute(
			criteria,
			String.format(
				"(segmentsEntryIds eq '%s')", RandomTestUtil.nextLong()),
			Criteria.Conjunction.AND);

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId(), CriteriaSerializer.serialize(criteria));

		SegmentsEntry updatedSegmentsEntry =
			_segmentsEntryLocalService.updateSegmentsEntry(
				null, segmentsEntry.getSegmentsEntryId(),
				segmentsEntry.getSegmentsEntryKey(), segmentsEntry.getNameMap(),
				segmentsEntry.getDescriptionMap(), false,
				CriteriaSerializer.serialize(new Criteria()),
				segmentsEntry.getType(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			SegmentsEntryConstants.SOURCE_DEFAULT,
			updatedSegmentsEntry.getSource());
	}

	private void _testUpdateSegmentsEntryWithReferredSource() throws Exception {
		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		Criteria criteria = new Criteria();

		_segmentsEntrySegmentsCriteriaContributor.contribute(
			criteria,
			String.format(
				"(segmentsEntryIds eq '%s') and (segmentsEntryIds eq '%s')",
				RandomTestUtil.nextLong(), RandomTestUtil.nextLong()),
			Criteria.Conjunction.AND);

		SegmentsEntry updatedSegmentsEntry =
			_segmentsEntryLocalService.updateSegmentsEntry(
				null, segmentsEntry.getSegmentsEntryId(),
				segmentsEntry.getSegmentsEntryKey(), segmentsEntry.getNameMap(),
				segmentsEntry.getDescriptionMap(), false,
				CriteriaSerializer.serialize(criteria), segmentsEntry.getType(),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			SegmentsEntryConstants.SOURCE_REFERRED,
			updatedSegmentsEntry.getSource());
	}

	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@DeleteAfterTestRun
	private final List<Group> _groups = new ArrayList<>();

	@DeleteAfterTestRun
	private Role _role;

	@Inject
	private SegmentsEntryLocalService _segmentsEntryLocalService;

	@Inject
	private SegmentsEntryRelLocalService _segmentsEntryRelLocalService;

	@Inject
	private SegmentsEntryRoleLocalService _segmentsEntryRoleLocalService;

	@Inject(
		filter = "segments.criteria.contributor.key=segments",
		type = SegmentsCriteriaContributor.class
	)
	private SegmentsCriteriaContributor
		_segmentsEntrySegmentsCriteriaContributor;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject
	private SegmentsExperimentLocalService _segmentsExperimentLocalService;

}