/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.asset.library.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.depot.service.DepotEntryPinLocalService;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.lar.UserIdStrategy;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.exportimport.kernel.service.ExportImportLocalService;
import com.liferay.headless.asset.library.client.dto.v1_0.AssetLibrary;
import com.liferay.headless.asset.library.client.dto.v1_0.MimeTypeLimit;
import com.liferay.headless.asset.library.client.dto.v1_0.Settings;
import com.liferay.headless.asset.library.client.pagination.Page;
import com.liferay.headless.asset.library.client.pagination.Pagination;
import com.liferay.headless.asset.library.client.permission.Permission;
import com.liferay.headless.asset.library.client.problem.Problem;
import com.liferay.headless.asset.library.client.resource.v1_0.AssetLibraryResource;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.randomizerbumpers.SiteFriendlyURLKeywordRandomizerBumper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PrefsPropsUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.staging.StagingGroupHelper;

import java.io.File;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Roberto Díaz
 */
@RunWith(Arquillian.class)
public class AssetLibraryResourceTest extends BaseAssetLibraryResourceTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Override
	@Test
	public void testDeleteAssetLibrary() throws Exception {
		super.testDeleteAssetLibrary();

		// Nonexistent asset library ID

		String externalReferenceCode = RandomTestUtil.randomString();

		try {
			assetLibraryResource.deleteAssetLibrary(externalReferenceCode);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("NOT_FOUND", problem.getStatus());
			Assert.assertNull(problem.getTitle());
		}
	}

	@Override
	@Test
	public void testGetAssetLibrariesPage() throws Exception {
		super.testGetAssetLibrariesPage();

		Page<AssetLibrary> page = assetLibraryResource.getAssetLibrariesPage(
			null, null, "type eq 'Space'", Pagination.of(1, 10), null);

		long originalTotalCount = page.getTotalCount();

		AssetLibrary randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setType(AssetLibrary.Type.SPACE);

		AssetLibrary assetLibrary = testGetAssetLibrariesPage_addAssetLibrary(
			randomAssetLibrary);

		page = assetLibraryResource.getAssetLibrariesPage(
			null, null, "type eq 'Space'", Pagination.of(1, 10), null);

		Assert.assertEquals(originalTotalCount + 1, page.getTotalCount());

		assetLibraryResource.deleteAssetLibrary(
			assetLibrary.getExternalReferenceCode());
	}

	@Test
	public void testGetAssetLibrariesPageFilterBySiteId() throws Exception {
		AssetLibrary randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setType(AssetLibrary.Type.SPACE);

		AssetLibrary assetLibrary = testGetAssetLibrariesPage_addAssetLibrary(
			randomAssetLibrary);

		Page<AssetLibrary> page = assetLibraryResource.getAssetLibrariesPage(
			null, null, "siteId eq " + assetLibrary.getSiteId(),
			Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		List<AssetLibrary> assetLibraries = (List<AssetLibrary>)page.getItems();

		AssetLibrary filteredAssetLibrary = assetLibraries.get(0);

		Assert.assertEquals(
			assetLibrary.getSiteId(), filteredAssetLibrary.getSiteId());

		assetLibraryResource.deleteAssetLibrary(
			assetLibrary.getExternalReferenceCode());
	}

	@Override
	@Test
	public void testGetAssetLibrariesPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		AssetLibrary assetLibrary = testGetAssetLibrariesPage_addAssetLibrary(
			randomAssetLibrary());

		for (EntityField entityField : entityFields) {
			Page<AssetLibrary> page =
				assetLibraryResource.getAssetLibrariesPage(
					null, null,
					getFilterString(entityField, "between", assetLibrary),
					Pagination.of(1, 10), null);

			Collection<AssetLibrary> items = page.getItems();

			Assert.assertTrue(items.contains(assetLibrary));
		}
	}

	@Override
	@Test
	public void testGetAssetLibrary() throws Exception {
		super.testGetAssetLibrary();

		_testGetAssetLibraryWithoutUpdatePermission();
	}

	@Override
	@Test
	@TestInfo({"LPD-99972", "LPD-102154", "LPD-112197"})
	public void testPatchAssetLibrary() throws Exception {
		super.testPatchAssetLibrary();

		_testPatchAssetLibraryExternalReferenceCodeAndFriendlyURL();
		_testPatchAssetLibraryFriendlyURLChanged();
		_testPatchAssetLibraryFriendlyURLUnchanged();
		_testPatchAssetLibraryFriendlyURLValidation();
		_testPatchAssetLibraryName();
		_testPatchAssetLibraryNameAndFriendlyURLChanged();
		_testPatchAssetLibraryNameAndFriendlyURLUnchanged();
		_testPatchAssetLibraryPermissions();
		_testPatchAssetLibrarySettings();
		_testPatchAssetLibraryWithoutUpdatePermission();
	}

	@FeatureFlags(featureFlags = @FeatureFlag("LPD-57655"))
	@Override
	@Test
	@TestInfo({"LPD-92654", "LPD-108842", "LPD-108950"})
	public void testPostAssetLibrary() throws Exception {
		super.testPostAssetLibrary();

		_testPostAssetLibrary(new MimeTypeLimit[0]);
		_testPostAssetLibrary(
			new MimeTypeLimit[] {
				new MimeTypeLimit() {
					{
						maximumSize = 1234;
						mimeType = "application/pdf";
					}
				}
			});
		_testPostAssetLibraryFriendlyURL();
		_testPostAssetLibraryWithDuplicateExternalReferenceCode();
		_testPostAssetLibraryWithExternalReferenceCode();
		_testPostAssetLibraryWithMissingTrashEntriesMaxAge();
		_testPostAssetLibraryWithNoSettings();
		_testPostAssetLibraryWithSelectedAssetLibrariesOnExport();
		_testPostAssetLibraryWithSelectedAssetLibrariesOnExportWithDateRange();
		_testPostAssetLibraryWithSelectedAssetLibrariesOnExportWithUnmatchedDateRange();
		_testPostAssetLibraryWithSelectedAssetLibrariesOnImport();

		AssetLibrary randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setSettings(new Settings());
		randomAssetLibrary.setType(AssetLibrary.Type.SPACE);

		AssetLibrary postedAssetLibrary = assetLibraryResource.postAssetLibrary(
			randomAssetLibrary);

		Settings settings = postedAssetLibrary.getSettings();

		Assert.assertEquals("outline-0", settings.getLogoColor());
		Assert.assertTrue(settings.getSharingEnabled());
		Assert.assertTrue(settings.getTrashEnabled());

		Assert.assertEquals(
			AssetLibrary.Type.SPACE, postedAssetLibrary.getType());

		randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setName(postedAssetLibrary.getName());

		try {
			testPostAssetLibrary_addAssetLibrary(randomAssetLibrary);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				_language.get(
					LocaleUtil.getDefault(), "please-enter-a-unique-name"),
				problem.getTitle());
		}
	}

	@Override
	@Test
	@TestInfo("LPD-112197")
	public void testPutAssetLibrary() throws Exception {
		super.testPutAssetLibrary();

		_testPutAssetLibrary(
			new MimeTypeLimit[] {
				new MimeTypeLimit() {
					{
						maximumSize = 1234;
						mimeType = "application/pdf";
					}
				}
			});
		_testPutAssetLibrary(null);
	}

	@Override
	protected void assertValid(AssetLibrary assetLibrary) throws Exception {
		DepotEntry originalTestDepotEntry = testDepotEntry;
		Group originalTestGroup = testGroup;

		DepotEntry depotEntry = _depotEntryLocalService.getDepotEntry(
			assetLibrary.getId());

		testDepotEntry = depotEntry;
		testGroup = depotEntry.getGroup();

		super.assertValid(assetLibrary);

		testDepotEntry = originalTestDepotEntry;
		testGroup = originalTestGroup;
	}

	@Override
	protected Collection<EntityField> getEntityFields() throws Exception {
		return new ArrayList<>();
	}

	protected AssetLibrary randomAssetLibrary() throws Exception {
		return _randomAssetLibrary(true);
	}

	protected AssetLibrary randomAssetLibraryWithTrashEnabled()
		throws Exception {

		AssetLibrary assetLibrary = super.randomAssetLibrary();

		assetLibrary.setFriendlyURL((String)null);

		assetLibrary.setSettings(
			new Settings() {
				{
					autoTaggingEnabled = false;
					logoColor = "color-1";
					sharingEnabled = false;
					trashEnabled = true;
					trashEntriesMaxAge = RandomTestUtil.randomInt();
					useCustomLanguages = false;
				}
			});

		return assetLibrary;
	}

	@Override
	protected AssetLibrary randomPatchAssetLibrary() throws Exception {
		AssetLibrary assetLibrary = randomAssetLibrary();

		assetLibrary.setName(RandomTestUtil.randomString());

		return assetLibrary;
	}

	@Override
	protected AssetLibrary testDeleteAssetLibrary_addAssetLibrary()
		throws Exception {

		return _addAssetLibrary();
	}

	@Override
	protected AssetLibrary testDeleteAssetLibraryPin_addAssetLibrary()
		throws Exception {

		AssetLibrary assetLibrary = _addAssetLibrary();

		return assetLibraryResource.putAssetLibraryPin(
			assetLibrary.getExternalReferenceCode());
	}

	@Override
	protected AssetLibrary testGetAssetLibrariesPage_addAssetLibrary(
			AssetLibrary assetLibrary)
		throws Exception {

		return assetLibraryResource.postAssetLibrary(assetLibrary);
	}

	@Override
	protected AssetLibrary testGetAssetLibrariesPinnedByMePage_addAssetLibrary(
			AssetLibrary assetLibrary)
		throws Exception {

		assetLibrary = assetLibraryResource.postAssetLibrary(assetLibrary);

		return assetLibraryResource.putAssetLibraryPin(
			assetLibrary.getExternalReferenceCode());
	}

	@Override
	protected AssetLibrary testGetAssetLibrary_addAssetLibrary()
		throws Exception {

		return _addAssetLibrary();
	}

	@Override
	protected AssetLibrary testGetAssetLibraryPermissionsPage_addAssetLibrary()
		throws Exception {

		return _addAssetLibrary();
	}

	@Override
	protected AssetLibrary testPatchAssetLibrary_addAssetLibrary()
		throws Exception {

		return _addAssetLibrary();
	}

	@Override
	protected AssetLibrary testPostAssetLibrary_addAssetLibrary(
			AssetLibrary assetLibrary)
		throws Exception {

		return assetLibraryResource.postAssetLibrary(assetLibrary);
	}

	@Override
	protected AssetLibrary testPostAssetLibrary_addPermissionsAssetLibrary(
			AssetLibrary assetLibrary)
		throws Exception {

		return permissionsAssetLibraryResource.postAssetLibrary(assetLibrary);
	}

	@Override
	protected AssetLibrary testPutAssetLibrary_addAssetLibrary()
		throws Exception {

		return _addAssetLibrary();
	}

	@Override
	protected AssetLibrary testPutAssetLibraryPermissionsPage_addAssetLibrary()
		throws Exception {

		return _addAssetLibrary();
	}

	@Override
	protected AssetLibrary testPutAssetLibraryPin_addAssetLibrary()
		throws Exception {

		return _addAssetLibrary();
	}

	@Override
	protected AssetLibrary testPutAssetLibraryPin_getAssetLibrary(
		String assetLibraryExternalReferenceCode) {

		try {
			User user = UserTestUtil.getAdminUser(testCompany.getCompanyId());

			Group group = _groupLocalService.getGroupByExternalReferenceCode(
				assetLibraryExternalReferenceCode, testCompany.getCompanyId());

			Assert.assertNotNull(
				_depotEntryPinLocalService.fetchGroupDepotEntryPin(
					group.getGroupId(), user.getUserId()));

			return assetLibraryResource.getAssetLibrary(
				assetLibraryExternalReferenceCode);
		}
		catch (Exception exception) {
			throw new RuntimeException(exception);
		}
	}

	private AssetLibrary _addAssetLibrary() throws Exception {
		return assetLibraryResource.postAssetLibrary(randomAssetLibrary());
	}

	private void _assertFriendlyURLAndName(
			AssetLibrary assetLibrary, String expectedFriendlyURL,
			String expectedName, AssetLibrary patchAssetLibrary)
		throws Exception {

		AssetLibrary patchedAssetLibrary =
			assetLibraryResource.patchAssetLibrary(
				assetLibrary.getExternalReferenceCode(), patchAssetLibrary);

		Assert.assertEquals(
			expectedFriendlyURL, patchedAssetLibrary.getFriendlyURL());
		Assert.assertEquals(expectedName, patchedAssetLibrary.getName());

		AssetLibrary persistedAssetLibrary =
			assetLibraryResource.getAssetLibrary(
				assetLibrary.getExternalReferenceCode());

		Assert.assertEquals(
			expectedFriendlyURL, persistedAssetLibrary.getFriendlyURL());
		Assert.assertEquals(expectedName, persistedAssetLibrary.getName());
	}

	private void _assertFriendlyURLValidationFailure(
			String friendlyURL, String expectedType)
		throws Exception {

		AssetLibrary assetLibrary = _addAssetLibrary();

		assetLibrary.setFriendlyURL(friendlyURL);

		try {
			assetLibraryResource.patchAssetLibrary(
				assetLibrary.getExternalReferenceCode(), assetLibrary);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(expectedType, problem.getType());
		}
	}

	private void _assertGroupDepotEntryType(AssetLibrary assetLibrary)
		throws Exception {

		Group group = _groupLocalService.getGroupByExternalReferenceCode(
			assetLibrary.getExternalReferenceCode(),
			testCompany.getCompanyId());

		UnicodeProperties unicodeProperties = group.getTypeSettingsProperties();

		int depotEntryType = DepotConstants.TYPE_ASSET_LIBRARY;

		if (assetLibrary.getType() == AssetLibrary.Type.DESIGN_LIBRARY) {
			depotEntryType = DepotConstants.TYPE_DESIGN_LIBRARY;
		}
		else if (assetLibrary.getType() == AssetLibrary.Type.PROJECT) {
			depotEntryType = DepotConstants.TYPE_PROJECT;
		}
		else if (assetLibrary.getType() == AssetLibrary.Type.SPACE) {
			depotEntryType = DepotConstants.TYPE_SPACE;
		}

		Assert.assertEquals(
			String.valueOf(depotEntryType),
			unicodeProperties.get("depotEntryType"));
	}

	private void _assertSettings(
		AssetLibrary assetLibrary, boolean expectedAutoTaggingEnabled,
		String[] expectedAvailableLanguageIds, String expectedDefaultLanguageId,
		String expectedGoogleMapsAPIKey, String expectedLogoColor,
		String expectedMapProviderKey, MimeTypeLimit[] expectedMimeTypeLimits,
		boolean expectedSharingEnabled, boolean expectedTrashEnabled,
		int expectedTrashEntriesMaxAge, boolean expectedUseCustomLanguages) {

		Settings settings = assetLibrary.getSettings();

		Assert.assertEquals(
			expectedAutoTaggingEnabled, settings.getAutoTaggingEnabled());
		Assert.assertEquals(
			expectedAvailableLanguageIds, settings.getAvailableLanguageIds());
		Assert.assertEquals(
			expectedDefaultLanguageId, settings.getDefaultLanguageId());
		Assert.assertEquals(
			expectedGoogleMapsAPIKey, settings.getGoogleMapsAPIKey());
		Assert.assertEquals(expectedLogoColor, settings.getLogoColor());
		Assert.assertEquals(
			expectedMapProviderKey, settings.getMapProviderKey());

		MimeTypeLimit[] mimeTypeLimits = settings.getMimeTypeLimits();

		if (ArrayUtil.isEmpty(expectedMimeTypeLimits)) {
			Assert.assertEquals(
				Arrays.toString(mimeTypeLimits), 0, mimeTypeLimits.length);
		}
		else {
			Assert.assertEquals(expectedMimeTypeLimits[0], mimeTypeLimits[0]);

			Assert.assertEquals(
				Arrays.toString(mimeTypeLimits), expectedMimeTypeLimits.length,
				mimeTypeLimits.length);
		}

		Assert.assertEquals(
			expectedSharingEnabled, settings.getSharingEnabled());
		Assert.assertEquals(expectedTrashEnabled, settings.getTrashEnabled());
		Assert.assertEquals(
			expectedTrashEntriesMaxAge, (int)settings.getTrashEntriesMaxAge());
		Assert.assertEquals(
			expectedUseCustomLanguages, settings.getUseCustomLanguages());
	}

	private File _exportLayoutsAsFile(
			Date endDate, Date startDate, String... groupExternalReferenceCodes)
		throws Exception {

		Group companyGroup = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		return _exportImportLocalService.exportLayoutsAsFile(
			_exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(),
					ExportImportConfigurationConstants.TYPE_EXPORT_LAYOUT,
					HashMapBuilder.putAll(
						ExportImportConfigurationSettingsMapFactoryUtil.
							buildExportLayoutSettingsMap(
								TestPropsValues.getUser(),
								companyGroup.getGroupId(), false, new long[0],
								HashMapBuilder.put(
									PortletDataHandlerKeys.
										GROUP_EXTERNAL_REFERENCE_CODES,
									groupExternalReferenceCodes
								).put(
									PortletDataHandlerKeys.PORTLET_DATA,
									new String[] {Boolean.TRUE.toString()}
								).build())
					).put(
						"endDate", () -> endDate
					).put(
						"startDate", () -> startDate
					).build()));
	}

	private String[] _getAvailableLanguageIds(Locale... locales) {
		return TransformUtil.transformToArray(
			ListUtil.fromArray(locales),
			(Locale locale) -> _language.getLanguageId(locale), String.class);
	}

	private AssetLibraryResource _getUserAssetLibraryResource(
			AssetLibrary assetLibrary)
		throws Exception {

		DepotEntry depotEntry = _depotEntryLocalService.getDepotEntry(
			assetLibrary.getId());
		String password = RandomTestUtil.randomString();

		_user = UserTestUtil.addUser(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			password, RandomTestUtil.randomString() + "@liferay.com",
			RandomTestUtil.randomString(), LocaleUtil.getDefault(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			new long[] {depotEntry.getGroupId()},
			ServiceContextTestUtil.getServiceContext());

		_user.setEmailAddressVerified(true);

		_user = _userLocalService.updateUser(_user);

		Role userRole = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			depotEntry.getCompanyId(), DepotEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(depotEntry.getPrimaryKeyObj()), userRole.getRoleId(),
			new String[] {ActionKeys.VIEW});

		return AssetLibraryResource.builder(
		).authentication(
			_user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private void _importAssetLibraries(
			File larFile, String... groupExternalReferenceCodes)
		throws Exception {

		Group companyGroup = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		_exportImportLocalService.importLayouts(
			_exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(),
					ExportImportConfigurationConstants.TYPE_IMPORT_LAYOUT,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildImportLayoutSettingsMap(
							TestPropsValues.getUser(),
							companyGroup.getGroupId(), false, new long[0],
							HashMapBuilder.put(
								PortletDataHandlerKeys.
									GROUP_EXTERNAL_REFERENCE_CODES,
								groupExternalReferenceCodes
							).put(
								PortletDataHandlerKeys.PORTLET_DATA,
								new String[] {Boolean.TRUE.toString()}
							).put(
								PortletDataHandlerKeys.PORTLET_DATA_ALL,
								new String[] {Boolean.TRUE.toString()}
							).put(
								PortletDataHandlerKeys.USER_ID_STRATEGY,
								new String[] {UserIdStrategy.CURRENT_USER_ID}
							).build())),
			larFile);
	}

	private AssetLibrary _postAssetLibraryWithSettings(
			boolean autoTaggingEnabled, String[] availableLanguageIds,
			String defaultLanguageId, String googleMapsAPIKey, String logoColor,
			String mapProviderKey, MimeTypeLimit[] mimeTypeLimits,
			boolean sharingEnabled, boolean trashEnabled,
			int trashEntriesMaxAge, boolean useCustomLanguages)
		throws Exception {

		AssetLibrary assetLibrary = randomAssetLibrary();

		Settings settings = new Settings();

		settings.setAutoTaggingEnabled(autoTaggingEnabled);
		settings.setAvailableLanguageIds(availableLanguageIds);
		settings.setDefaultLanguageId(defaultLanguageId);
		settings.setGoogleMapsAPIKey(googleMapsAPIKey);
		settings.setLogoColor(logoColor);
		settings.setMapProviderKey(mapProviderKey);
		settings.setMimeTypeLimits(mimeTypeLimits);
		settings.setSharingEnabled(sharingEnabled);
		settings.setTrashEnabled(trashEnabled);
		settings.setTrashEntriesMaxAge(trashEntriesMaxAge);
		settings.setUseCustomLanguages(useCustomLanguages);

		assetLibrary.setSettings(settings);

		return assetLibraryResource.postAssetLibrary(assetLibrary);
	}

	private AssetLibrary _randomAssetLibrary(boolean provideSettings)
		throws Exception {

		AssetLibrary assetLibrary = super.randomAssetLibrary();

		assetLibrary.setFriendlyURL((String)null);

		if (provideSettings) {
			assetLibrary.setSettings(
				new Settings() {
					{
						autoTaggingEnabled = false;
						logoColor = "color-1";
						sharingEnabled = false;
						useCustomLanguages = false;
					}
				});
		}

		assetLibrary.setType(
			RandomTestUtil.randomEnum(AssetLibrary.Type.class));

		return assetLibrary;
	}

	private String _randomFriendlyURL() {
		return StringUtil.toLowerCase("/" + RandomTestUtil.randomString());
	}

	private void _testGetAssetLibraryWithoutUpdatePermission()
		throws Exception {

		String googleMapsAPIKey = RandomTestUtil.randomString();

		AssetLibrary assetLibrary = _postAssetLibraryWithSettings(
			true, _getAvailableLanguageIds(LocaleUtil.US),
			_language.getLanguageId(LocaleUtil.US), googleMapsAPIKey,
			RandomTestUtil.randomString(), "GoogleMaps", new MimeTypeLimit[0],
			true, true, RandomTestUtil.randomInt(), true);

		AssetLibraryResource userAssetLibraryResource =
			_getUserAssetLibraryResource(assetLibrary);

		assetLibrary = userAssetLibraryResource.getAssetLibrary(
			assetLibrary.getExternalReferenceCode());

		Settings settings = assetLibrary.getSettings();

		Assert.assertNull(settings.getGoogleMapsAPIKey());
	}

	private void _testPatchAssetLibraryExternalReferenceCodeAndFriendlyURL()
		throws Exception {

		AssetLibrary assetLibrary = _addAssetLibrary();

		String externalReferenceCode = RandomTestUtil.randomString();
		String friendlyURL = _randomFriendlyURL();

		AssetLibrary patchAssetLibrary = new AssetLibrary();

		patchAssetLibrary.setExternalReferenceCode(externalReferenceCode);
		patchAssetLibrary.setFriendlyURL(friendlyURL);

		AssetLibrary patchedAssetLibrary =
			assetLibraryResource.patchAssetLibrary(
				assetLibrary.getExternalReferenceCode(), patchAssetLibrary);

		Assert.assertEquals(
			externalReferenceCode,
			patchedAssetLibrary.getExternalReferenceCode());
		Assert.assertEquals(friendlyURL, patchedAssetLibrary.getFriendlyURL());

		AssetLibrary persistedAssetLibrary =
			assetLibraryResource.getAssetLibrary(externalReferenceCode);

		Assert.assertEquals(
			friendlyURL, persistedAssetLibrary.getFriendlyURL());
		Assert.assertEquals(
			assetLibrary.getName(), persistedAssetLibrary.getName());
	}

	private void _testPatchAssetLibraryFriendlyURLChanged() throws Exception {
		AssetLibrary assetLibrary = _addAssetLibrary();

		String friendlyURL = _randomFriendlyURL();

		AssetLibrary patchAssetLibrary = new AssetLibrary();

		patchAssetLibrary.setFriendlyURL(friendlyURL);

		_assertFriendlyURLAndName(
			assetLibrary, friendlyURL, assetLibrary.getName(),
			patchAssetLibrary);
	}

	private void _testPatchAssetLibraryFriendlyURLUnchanged() throws Exception {
		AssetLibrary assetLibrary = _addAssetLibrary();

		String friendlyURL = assetLibrary.getFriendlyURL();

		AssetLibrary patchAssetLibrary = new AssetLibrary();

		patchAssetLibrary.setFriendlyURL(friendlyURL);

		_assertFriendlyURLAndName(
			assetLibrary, friendlyURL, assetLibrary.getName(),
			patchAssetLibrary);
	}

	private void _testPatchAssetLibraryFriendlyURLValidation()
		throws Exception {

		_assertFriendlyURLValidationFailure(
			"/api", "FRIENDLY_URL_KEYWORD_CONFLICT");

		_assertFriendlyURLValidationFailure(
			"/.", "FRIENDLY_URL_INVALID_CHARACTERS");

		_assertFriendlyURLValidationFailure(
			"/" + "a".repeat(256), "FRIENDLY_URL_TOO_LONG");

		AssetLibrary firstAssetLibrary = _addAssetLibrary();

		String existingFriendlyURL =
			"/cms-dup-" + RandomTestUtil.randomString();

		firstAssetLibrary.setFriendlyURL(existingFriendlyURL);

		assetLibraryResource.patchAssetLibrary(
			firstAssetLibrary.getExternalReferenceCode(), firstAssetLibrary);

		_assertFriendlyURLValidationFailure(
			existingFriendlyURL, "FRIENDLY_URL_DUPLICATE");
	}

	private void _testPatchAssetLibraryName() throws Exception {
		AssetLibrary assetLibrary = _addAssetLibrary();

		String name = RandomTestUtil.randomString();

		AssetLibrary patchAssetLibrary = new AssetLibrary();

		patchAssetLibrary.setName(name);

		_assertFriendlyURLAndName(
			assetLibrary, assetLibrary.getFriendlyURL(), name,
			patchAssetLibrary);
	}

	private void _testPatchAssetLibraryNameAndFriendlyURLChanged()
		throws Exception {

		AssetLibrary assetLibrary = _addAssetLibrary();

		String friendlyURL = _randomFriendlyURL();
		String name = RandomTestUtil.randomString();

		AssetLibrary patchAssetLibrary = new AssetLibrary();

		patchAssetLibrary.setFriendlyURL(friendlyURL);
		patchAssetLibrary.setName(name);

		_assertFriendlyURLAndName(
			assetLibrary, friendlyURL, name, patchAssetLibrary);
	}

	private void _testPatchAssetLibraryNameAndFriendlyURLUnchanged()
		throws Exception {

		AssetLibrary assetLibrary = _addAssetLibrary();

		String friendlyURL = assetLibrary.getFriendlyURL();

		String name = RandomTestUtil.randomString();

		AssetLibrary patchAssetLibrary = new AssetLibrary();

		patchAssetLibrary.setFriendlyURL(friendlyURL);
		patchAssetLibrary.setName(name);

		_assertFriendlyURLAndName(
			assetLibrary, friendlyURL, name, patchAssetLibrary);
	}

	private void _testPatchAssetLibraryPermissions() throws Exception {
		AssetLibrary assetLibrary = _postAssetLibraryWithSettings(
			true,
			_getAvailableLanguageIds(
				LocaleUtil.US, LocaleUtil.SPAIN, LocaleUtil.GERMANY),
			_language.getLanguageId(LocaleUtil.US),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			"GoogleMaps",
			new MimeTypeLimit[] {
				new MimeTypeLimit() {
					{
						maximumSize = 1234;
						mimeType = "application/pdf";
					}
				}
			},
			true, true, RandomTestUtil.randomInt(), true);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);

		assetLibrary.setPermissions(
			new Permission[] {
				new Permission() {
					{
						setActionIds(
							new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});
						setRoleExternalReferenceCode(
							role.getExternalReferenceCode());
						setRoleName(role.getName());
						setRoleType(role.getTypeLabel());
					}
				}
			});

		assetLibrary = assetLibraryResource.patchAssetLibrary(
			assetLibrary.getExternalReferenceCode(), assetLibrary);

		ResourcePermission resourcePermission =
			_resourcePermissionLocalService.getResourcePermission(
				TestPropsValues.getCompanyId(), DepotEntry.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(assetLibrary.getId()), role.getRoleId());

		Assert.assertFalse(resourcePermission.hasActionId(ActionKeys.DELETE));
		Assert.assertTrue(resourcePermission.hasActionId(ActionKeys.UPDATE));
		Assert.assertTrue(resourcePermission.hasActionId(ActionKeys.VIEW));

		_assertGroupDepotEntryType(assetLibrary);
	}

	private void _testPatchAssetLibrarySettings() throws Exception {
		String[] availableLanguageIds = _getAvailableLanguageIds(
			LocaleUtil.US, LocaleUtil.SPAIN, LocaleUtil.GERMANY);
		String defaultLanguageId = _language.getLanguageId(LocaleUtil.US);
		String googleMapsAPIKey = RandomTestUtil.randomString();
		String logoColor = RandomTestUtil.randomString();
		MimeTypeLimit[] mimeTypeLimits = {
			new MimeTypeLimit() {
				{
					maximumSize = 1234;
					mimeType = "application/pdf";
				}
			}
		};
		boolean sharingEnabled = true;
		boolean trashEnabled = true;
		int trashEntriesMaxAge = RandomTestUtil.randomInt();
		boolean useCustomLanguages = true;

		AssetLibrary assetLibrary = _postAssetLibraryWithSettings(
			true, availableLanguageIds, defaultLanguageId, googleMapsAPIKey,
			logoColor, "GoogleMaps", mimeTypeLimits, sharingEnabled,
			trashEnabled, trashEntriesMaxAge, useCustomLanguages);

		boolean autoTaggingEnabled = false;

		Settings settings = new Settings();

		settings.setAutoTaggingEnabled(autoTaggingEnabled);
		settings.setTrashEnabled(trashEnabled);
		settings.setTrashEntriesMaxAge(trashEntriesMaxAge);

		assetLibrary.setSettings(settings);

		assetLibrary = assetLibraryResource.patchAssetLibrary(
			assetLibrary.getExternalReferenceCode(), assetLibrary);

		_assertSettings(
			assetLibrary, autoTaggingEnabled, availableLanguageIds,
			defaultLanguageId, googleMapsAPIKey, logoColor, "GoogleMaps",
			mimeTypeLimits, sharingEnabled, trashEnabled, trashEntriesMaxAge,
			useCustomLanguages);

		settings = new Settings();

		settings.setGoogleMapsAPIKey(StringPool.BLANK);
		settings.setMapProviderKey("OpenStreetMap");
		settings.setMimeTypeLimits(new MimeTypeLimit[0]);

		assetLibrary.setSettings(settings);

		assetLibrary = assetLibraryResource.patchAssetLibrary(
			assetLibrary.getExternalReferenceCode(), assetLibrary);

		_assertSettings(
			assetLibrary, autoTaggingEnabled, availableLanguageIds,
			defaultLanguageId, StringPool.BLANK, logoColor, "OpenStreetMap",
			new MimeTypeLimit[0], sharingEnabled, trashEnabled,
			trashEntriesMaxAge, useCustomLanguages);

		settings = new Settings();

		settings.setMapProviderKey(StringPool.BLANK);

		assetLibrary.setSettings(settings);

		assetLibrary = assetLibraryResource.patchAssetLibrary(
			assetLibrary.getExternalReferenceCode(), assetLibrary);

		_assertSettings(
			assetLibrary, autoTaggingEnabled, availableLanguageIds,
			defaultLanguageId, StringPool.BLANK, logoColor, null,
			new MimeTypeLimit[0], sharingEnabled, trashEnabled,
			trashEntriesMaxAge, useCustomLanguages);

		Group group = _groupLocalService.getGroupByExternalReferenceCode(
			assetLibrary.getExternalReferenceCode(),
			testCompany.getCompanyId());

		Assert.assertNull(group.getTypeSettingsProperty("MAP_PROVIDER_KEY"));

		settings = new Settings();

		settings.setMapProviderKey(RandomTestUtil.randomString());

		assetLibrary.setSettings(settings);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.ERROR)) {

			assetLibraryResource.patchAssetLibrary(
				assetLibrary.getExternalReferenceCode(), assetLibrary);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
		}
	}

	private void _testPatchAssetLibraryWithoutUpdatePermission()
		throws Exception {

		AssetLibrary assetLibrary = _postAssetLibraryWithSettings(
			true, _getAvailableLanguageIds(LocaleUtil.US),
			_language.getLanguageId(LocaleUtil.US),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			"GoogleMaps", new MimeTypeLimit[0], true, true,
			RandomTestUtil.randomInt(), true);

		Settings settings = new Settings();

		settings.setMimeTypeLimits(
			new MimeTypeLimit[] {
				new MimeTypeLimit() {
					{
						maximumSize = 1;
						mimeType = "image/png";
					}
				}
			});

		AssetLibrary patchAssetLibrary = new AssetLibrary();

		patchAssetLibrary.setSettings(settings);

		AssetLibraryResource userAssetLibraryResource =
			_getUserAssetLibraryResource(assetLibrary);

		try {
			userAssetLibraryResource.patchAssetLibrary(
				assetLibrary.getExternalReferenceCode(), patchAssetLibrary);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("FORBIDDEN", problem.getStatus());
		}

		assetLibrary = assetLibraryResource.getAssetLibrary(
			assetLibrary.getExternalReferenceCode());

		settings = assetLibrary.getSettings();

		MimeTypeLimit[] mimeTypeLimits = settings.getMimeTypeLimits();

		Assert.assertEquals(
			Arrays.toString(mimeTypeLimits), 0, mimeTypeLimits.length);
	}

	private void _testPostAssetLibrary(MimeTypeLimit[] mimeTypeLimits)
		throws Exception {

		boolean autoTaggingEnabled = true;
		String[] availableLanguageIds = _getAvailableLanguageIds(
			LocaleUtil.US, LocaleUtil.SPAIN, LocaleUtil.GERMANY);
		String defaultLanguageId = _language.getLanguageId(LocaleUtil.US);
		String googleMapsAPIKey = RandomTestUtil.randomString();
		String logoColor = RandomTestUtil.randomString();
		boolean sharingEnabled = true;
		boolean useCustomLanguages = true;
		boolean trashEnabled = true;
		int trashEntriesMaxAge = RandomTestUtil.randomInt();

		AssetLibrary assetLibrary = _postAssetLibraryWithSettings(
			autoTaggingEnabled, availableLanguageIds, defaultLanguageId,
			googleMapsAPIKey, logoColor, "GoogleMaps", mimeTypeLimits,
			sharingEnabled, trashEnabled, trashEntriesMaxAge,
			useCustomLanguages);

		_assertSettings(
			assetLibrary, autoTaggingEnabled, availableLanguageIds,
			defaultLanguageId, googleMapsAPIKey, logoColor, "GoogleMaps",
			mimeTypeLimits, sharingEnabled, trashEnabled, trashEntriesMaxAge,
			useCustomLanguages);

		_assertGroupDepotEntryType(assetLibrary);
	}

	private void _testPostAssetLibraryFriendlyURL() throws Exception {
		AssetLibrary randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setType(AssetLibrary.Type.ASSET_LIBRARY);

		AssetLibrary assetLibrary = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary);

		Assert.assertEquals(
			"/asset-library-" + assetLibrary.getId(),
			assetLibrary.getFriendlyURL());

		randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setName(
			StringUtil.toLowerCase(
				RandomTestUtil.randomString(
					SiteFriendlyURLKeywordRandomizerBumper.INSTANCE)));
		randomAssetLibrary.setType(AssetLibrary.Type.SPACE);

		assetLibrary = testPostAssetLibrary_addAssetLibrary(randomAssetLibrary);

		Assert.assertEquals(
			"/" + randomAssetLibrary.getName(), assetLibrary.getFriendlyURL());

		randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setFriendlyURL(_randomFriendlyURL());
		randomAssetLibrary.setType(AssetLibrary.Type.ASSET_LIBRARY);

		assetLibrary = testPostAssetLibrary_addAssetLibrary(randomAssetLibrary);

		Assert.assertEquals(
			randomAssetLibrary.getFriendlyURL(), assetLibrary.getFriendlyURL());

		randomAssetLibrary = _randomAssetLibrary(false);

		randomAssetLibrary.setFriendlyURL(_randomFriendlyURL());
		randomAssetLibrary.setType(AssetLibrary.Type.ASSET_LIBRARY);

		assetLibrary = testPostAssetLibrary_addAssetLibrary(randomAssetLibrary);

		Assert.assertEquals(
			randomAssetLibrary.getFriendlyURL(), assetLibrary.getFriendlyURL());
	}

	private void _testPostAssetLibraryWithDuplicateExternalReferenceCode()
		throws Exception {

		AssetLibrary assetLibrary1 = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());

		AssetLibrary assetLibrary2 = randomAssetLibrary();

		assetLibrary2.setExternalReferenceCode(
			assetLibrary1.getExternalReferenceCode());

		try {
			testPostAssetLibrary_addAssetLibrary(assetLibrary2);

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				_language.get(
					LocaleUtil.getDefault(),
					"this-external-reference-code-is-already-in-use"),
				problem.getTitle());
		}
	}

	private void _testPostAssetLibraryWithExternalReferenceCode()
		throws Exception {

		String externalReferenceCode = RandomTestUtil.randomString();

		AssetLibrary randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setExternalReferenceCode(externalReferenceCode);
		randomAssetLibrary.setType(AssetLibrary.Type.SPACE);

		AssetLibrary postedAssetLibrary =
			testGetAssetLibrariesPage_addAssetLibrary(randomAssetLibrary);

		Assert.assertEquals(
			externalReferenceCode,
			postedAssetLibrary.getExternalReferenceCode());

		Assert.assertNotNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode, testCompany.getCompanyId()));
	}

	private void _testPostAssetLibraryWithMissingTrashEntriesMaxAge()
		throws Exception {

		AssetLibrary randomAssetLibrary = randomAssetLibrary();

		randomAssetLibrary.setSettings(new Settings());
		randomAssetLibrary.setType(AssetLibrary.Type.SPACE);

		AssetLibrary postedAssetLibrary = assetLibraryResource.postAssetLibrary(
			randomAssetLibrary);

		Settings settings = postedAssetLibrary.getSettings();

		Assert.assertEquals(
			PrefsPropsUtil.getInteger(
				TestPropsValues.getCompanyId(), PropsKeys.TRASH_ENTRIES_MAX_AGE,
				PropsValues.TRASH_ENTRIES_MAX_AGE),
			(int)settings.getTrashEntriesMaxAge());

		Group group = _groupLocalService.getGroupByExternalReferenceCode(
			postedAssetLibrary.getExternalReferenceCode(),
			testCompany.getCompanyId());

		Assert.assertNull(group.getTypeSettingsProperty("trashEntriesMaxAge"));

		AssetLibrary patchAssetLibrary = new AssetLibrary();

		patchAssetLibrary.setName(RandomTestUtil.randomString());

		assetLibraryResource.patchAssetLibrary(
			postedAssetLibrary.getExternalReferenceCode(), patchAssetLibrary);

		group = _groupLocalService.getGroupByExternalReferenceCode(
			postedAssetLibrary.getExternalReferenceCode(),
			testCompany.getCompanyId());

		Assert.assertNull(group.getTypeSettingsProperty("trashEntriesMaxAge"));
	}

	private void _testPostAssetLibraryWithNoSettings() throws Exception {
		AssetLibrary randomAssetLibraryNoSettings = _randomAssetLibrary(false);

		AssetLibrary postedAssetLibraryNoSettings =
			assetLibraryResource.postAssetLibrary(randomAssetLibraryNoSettings);

		assertValid(postedAssetLibraryNoSettings);
	}

	private void _testPostAssetLibraryWithSelectedAssetLibrariesOnExport()
		throws Exception {

		AssetLibrary assetLibrary1 = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());

		String externalReferenceCode1 =
			assetLibrary1.getExternalReferenceCode();

		File larFile = _exportLayoutsAsFile(null, null, externalReferenceCode1);

		assetLibraryResource.deleteAssetLibrary(externalReferenceCode1);

		AssetLibrary assetLibrary2 = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());

		String externalReferenceCode2 =
			assetLibrary2.getExternalReferenceCode();

		assetLibraryResource.deleteAssetLibrary(externalReferenceCode2);

		_importAssetLibraries(
			larFile, externalReferenceCode1, externalReferenceCode2);

		AssetLibrary assetLibrary3 = assetLibraryResource.getAssetLibrary(
			externalReferenceCode1);

		Assert.assertEquals(assetLibrary1.getName(), assetLibrary3.getName());
		Assert.assertEquals(assetLibrary1.getType(), assetLibrary3.getType());

		Assert.assertNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode2, TestPropsValues.getCompanyId()));
	}

	private void _testPostAssetLibraryWithSelectedAssetLibrariesOnExportWithDateRange()
		throws Exception {

		Date date = new Date();

		AssetLibrary assetLibrary1 = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());

		String externalReferenceCode1 =
			assetLibrary1.getExternalReferenceCode();

		_updateModifiedDate(
			externalReferenceCode1, new Date(date.getTime() - (4 * Time.DAY)));

		AssetLibrary assetLibrary2 = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());

		String externalReferenceCode2 =
			assetLibrary2.getExternalReferenceCode();

		_updateModifiedDate(
			externalReferenceCode2, new Date(date.getTime() - (2 * Time.DAY)));

		AssetLibrary assetLibrary3 = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());

		String externalReferenceCode3 =
			assetLibrary3.getExternalReferenceCode();

		File larFile = _exportLayoutsAsFile(
			new Date(date.getTime() - Time.DAY),
			new Date(date.getTime() - (3 * Time.DAY)), externalReferenceCode1,
			externalReferenceCode2, externalReferenceCode3);

		assetLibraryResource.deleteAssetLibrary(externalReferenceCode1);
		assetLibraryResource.deleteAssetLibrary(externalReferenceCode2);
		assetLibraryResource.deleteAssetLibrary(externalReferenceCode3);

		_importAssetLibraries(
			larFile, externalReferenceCode1, externalReferenceCode2,
			externalReferenceCode3);

		Assert.assertNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode1, TestPropsValues.getCompanyId()));
		Assert.assertNotNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode2, TestPropsValues.getCompanyId()));
		Assert.assertNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode3, TestPropsValues.getCompanyId()));
	}

	private void _testPostAssetLibraryWithSelectedAssetLibrariesOnExportWithUnmatchedDateRange()
		throws Exception {

		Date date = new Date();

		AssetLibrary assetLibrary = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());

		String externalReferenceCode = assetLibrary.getExternalReferenceCode();

		File larFile = _exportLayoutsAsFile(
			new Date(date.getTime() - Time.DAY),
			new Date(date.getTime() - (2 * Time.DAY)), externalReferenceCode);

		assetLibraryResource.deleteAssetLibrary(externalReferenceCode);

		_importAssetLibraries(larFile, externalReferenceCode);

		Assert.assertNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode, TestPropsValues.getCompanyId()));
	}

	private void _testPostAssetLibraryWithSelectedAssetLibrariesOnImport()
		throws Exception {

		AssetLibrary assetLibrary1 = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());
		AssetLibrary assetLibrary2 = testPostAssetLibrary_addAssetLibrary(
			randomAssetLibrary());

		String externalReferenceCode1 =
			assetLibrary1.getExternalReferenceCode();
		String externalReferenceCode2 =
			assetLibrary2.getExternalReferenceCode();

		File larFile = _exportLayoutsAsFile(
			null, null, externalReferenceCode1, externalReferenceCode2);

		assetLibraryResource.deleteAssetLibrary(externalReferenceCode1);
		assetLibraryResource.deleteAssetLibrary(externalReferenceCode2);

		_importAssetLibraries(larFile, externalReferenceCode1);

		Assert.assertNotNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode1, TestPropsValues.getCompanyId()));
		Assert.assertNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode2, TestPropsValues.getCompanyId()));

		_importAssetLibraries(
			larFile, externalReferenceCode1, externalReferenceCode2);

		Assert.assertNotNull(
			_groupLocalService.fetchGroupByExternalReferenceCode(
				externalReferenceCode2, TestPropsValues.getCompanyId()));
	}

	private void _testPutAssetLibrary(MimeTypeLimit[] mimeTypeLimits)
		throws Exception {

		AssetLibrary assetLibrary = _postAssetLibraryWithSettings(
			true,
			_getAvailableLanguageIds(
				LocaleUtil.US, LocaleUtil.SPAIN, LocaleUtil.GERMANY),
			null, _language.getLanguageId(LocaleUtil.US),
			RandomTestUtil.randomString(), "OpenStreetMap", mimeTypeLimits,
			true, true, RandomTestUtil.randomInt(), true);

		String defaultLanguageId = _language.getLanguageId(LocaleUtil.SPAIN);

		assetLibrary.setName_i18n(
			Collections.singletonMap(
				defaultLanguageId, RandomTestUtil.randomString()));

		Settings settings = new Settings();

		boolean autoTaggingEnabled = true;

		settings.setAutoTaggingEnabled(autoTaggingEnabled);

		String[] availableLanguageIds = _getAvailableLanguageIds(
			LocaleUtil.SPAIN);

		settings.setAvailableLanguageIds(availableLanguageIds);

		settings.setDefaultLanguageId(defaultLanguageId);

		String googleMapsAPIKey = RandomTestUtil.randomString();

		settings.setGoogleMapsAPIKey(googleMapsAPIKey);

		settings.setMapProviderKey("GoogleMaps");

		boolean trashEnabled = true;

		settings.setTrashEnabled(trashEnabled);

		int trashEntriesMaxAge = RandomTestUtil.randomInt();

		settings.setTrashEntriesMaxAge(trashEntriesMaxAge);

		boolean useCustomLanguages = true;

		settings.setUseCustomLanguages(useCustomLanguages);

		assetLibrary.setSettings(settings);

		assetLibrary = assetLibraryResource.putAssetLibrary(
			assetLibrary.getExternalReferenceCode(), assetLibrary);

		_assertSettings(
			assetLibrary, autoTaggingEnabled, availableLanguageIds,
			defaultLanguageId, googleMapsAPIKey, "outline-0", "GoogleMaps",
			new MimeTypeLimit[0], true, trashEnabled, trashEntriesMaxAge,
			useCustomLanguages);

		_assertGroupDepotEntryType(assetLibrary);

		assetLibrary.setName_i18n(
			Collections.singletonMap(
				defaultLanguageId, RandomTestUtil.randomString()));

		settings.setMapProviderKey(StringPool.BLANK);

		assetLibrary.setSettings(settings);

		assetLibrary = assetLibraryResource.putAssetLibrary(
			assetLibrary.getExternalReferenceCode(), assetLibrary);

		_assertSettings(
			assetLibrary, autoTaggingEnabled, availableLanguageIds,
			defaultLanguageId, googleMapsAPIKey, "outline-0", null,
			new MimeTypeLimit[0], true, trashEnabled, trashEntriesMaxAge,
			useCustomLanguages);
	}

	private void _updateModifiedDate(
			String externalReferenceCode, Date modifiedDate)
		throws Exception {

		Group group = _groupLocalService.getGroupByExternalReferenceCode(
			externalReferenceCode, TestPropsValues.getCompanyId());

		DepotEntry depotEntry = _depotEntryLocalService.getGroupDepotEntry(
			group.getGroupId());

		depotEntry.setModifiedDate(modifiedDate);

		_depotEntryLocalService.updateDepotEntry(depotEntry);
	}

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DepotEntryPinLocalService _depotEntryPinLocalService;

	@Inject
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@Inject
	private ExportImportLocalService _exportImportLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private Language _language;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private StagingGroupHelper _stagingGroupHelper;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}