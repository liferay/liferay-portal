/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.data.set.test.util.FrontendDataSetTestUtil;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.license.util.App;
import com.liferay.portal.kernel.license.util.EntitlementManagerUtil;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.Sync;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Mikel Lorza
 */
@RunWith(Arquillian.class)
@Sync
public class ViewContentsSectionDisplayContextTest
	extends BaseSectionDisplayContextTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Override
	public Map<String, Object> getBaseAdditionalProps() throws Exception {
		return new HashMapBuilder<>().putAll(
			super.getBaseAdditionalProps()
		).put(
			"breadcrumbProps",
			HashMapBuilder.<String, Object>put(
				"breadcrumbItems",
				JSONUtil.putAll(
					JSONUtil.put(
						"active", false
					).put(
						"href", (String)null
					).put(
						"label", "test"
					))
			).put(
				"hideSpace", true
			).build()
		).build();
	}

	@Test
	@TestInfo("LPD-87118")
	public void testGetBulkActionDropdownItems() throws Exception {
		List<FDSActionDropdownItem> bulkActionDropdownItems =
			getBulkActionDropdownItems();

		if (EntitlementManagerUtil.isAppEnabled(App.CMP)) {
			FrontendDataSetTestUtil.assertFDSActionDropdownItem(
				"archive", "add-assets-to-project", "Add Assets to Project",
				"post", bulkActionDropdownItems.remove(8));
		}

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"trash", "delete", "Delete", null, bulkActionDropdownItems.get(0));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"move-folder", "move-to", "Move To", null,
			bulkActionDropdownItems.get(1));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"copy", "copy-to", "Copy To", null, bulkActionDropdownItems.get(2));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"copy", "duplicate", "Duplicate", null,
			bulkActionDropdownItems.get(3));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"time", "expire", "Expire", null, bulkActionDropdownItems.get(4));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"upload", "export-for-translation", "Export for Translation", null,
			bulkActionDropdownItems.get(5));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"pencil", "edit-categories", "Edit Categories", "post",
			bulkActionDropdownItems.get(6));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"pencil", "edit-tags", "Edit Tags", "post",
			bulkActionDropdownItems.get(7));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"date-time", "update-expiration-date", "Update Expiration Date",
			null, bulkActionDropdownItems.get(8));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"date-time", "update-review-date", "Update Review Date", null,
			bulkActionDropdownItems.get(9));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "permissions", "Permissions", null,
			bulkActionDropdownItems.get(10));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "default-permissions", "Default Permissions",
			null, bulkActionDropdownItems.get(11));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "edit-default-permissions-by-role",
			"Edit Default Permissions by Role", null,
			bulkActionDropdownItems.get(12));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "edit-permissions-by-role",
			"Edit Permissions by Role", null, bulkActionDropdownItems.get(13));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "reset-to-default-permissions",
			"Reset to Default Permissions", null,
			bulkActionDropdownItems.get(14));

		Assert.assertEquals(
			bulkActionDropdownItems.toString(), 15,
			bulkActionDropdownItems.size());
	}

	@FeatureFlag(enable = false, value = "LPD-114063")
	@Test
	public void testGetFDSActionDropdownItems() throws Exception {
		List<FDSActionDropdownItem> fdsActionDropdownItems =
			getFDSActionDropdownItems();

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"pencil", "editFolder", "Edit", "get",
			HashMapBuilder.<String, Object>put(
				"entryClassName", ObjectEntryFolder.class.getName()
			).build(),
			fdsActionDropdownItems.get(0));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"pencil", "actionLink", "Edit", "get",
			fdsActionDropdownItems.get(1));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"view", "view-content", "View", null,
			fdsActionDropdownItems.get(2));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"view", "view-file", "View", null, fdsActionDropdownItems.get(3));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"view", "actionLinkFolder", "View Folder", "get",
			HashMapBuilder.<String, Object>put(
				"entryClassName", ObjectEntryFolder.class.getName()
			).build(),
			fdsActionDropdownItems.get(4));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"info-circle-open", "show-details", "Show Details", null,
			fdsActionDropdownItems.get(5));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"automatic-translate", "translate", "Translate", "get",
			fdsActionDropdownItems.get(6));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"time", "expire", "Expire", "post", fdsActionDropdownItems.get(7));
		assertUpdateDatesFDSActionDropdownItem(fdsActionDropdownItems.get(8));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"date-time", "version-history", "View History", "get",
			fdsActionDropdownItems.get(9));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"move-folder", "move", "Move", null,
			fdsActionDropdownItems.get(10));

		FDSActionDropdownItem copyFDSActionDropdownItem =
			fdsActionDropdownItems.get(11);

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"copy", "copy-menu", "Copy", null, "contextual", null,
			copyFDSActionDropdownItem);

		List<FDSActionDropdownItem> copyFDSActionDropdownItems =
			(List<FDSActionDropdownItem>)copyFDSActionDropdownItem.get("items");

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"copy", "copy", "Copy To", null, copyFDSActionDropdownItems.get(0));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"copy", "duplicate", "Duplicate", null,
			copyFDSActionDropdownItems.get(1));

		Assert.assertEquals(
			copyFDSActionDropdownItems.toString(), 2,
			copyFDSActionDropdownItems.size());

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"upload", "export-for-translation", "Export for Translation", null,
			fdsActionDropdownItems.get(12));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"download", "import-translation", "Import Translation", null,
			fdsActionDropdownItems.get(13));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"share", "share", "Share", "get", fdsActionDropdownItems.get(14));

		FDSActionDropdownItem permissionsFDSActionDropdownItem =
			fdsActionDropdownItems.get(15);

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "permissions-menu", "Permissions", null,
			"contextual", null, permissionsFDSActionDropdownItem);

		List<FDSActionDropdownItem> permissionsFDSActionDropdownItems =
			(List<FDSActionDropdownItem>)permissionsFDSActionDropdownItem.get(
				"items");

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "permissions", "Permissions", "get",
			permissionsFDSActionDropdownItems.get(0));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "default-permissions", "Default Permissions",
			null,
			HashMapBuilder.<String, Object>put(
				"entryClassName", ObjectEntryFolder.class.getName()
			).build(),
			permissionsFDSActionDropdownItems.get(1));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "edit-and-propagate-default-permissions",
			"Edit and Propagate Default Permissions", null,
			HashMapBuilder.<String, Object>put(
				"entryClassName", ObjectEntryFolder.class.getName()
			).build(),
			permissionsFDSActionDropdownItems.get(2));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "reset-to-default-permissions",
			"Reset to Default Permissions", null,
			permissionsFDSActionDropdownItems.get(3));

		Assert.assertEquals(
			permissionsFDSActionDropdownItems.toString(), 4,
			permissionsFDSActionDropdownItems.size());

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"trash", "delete", "Delete", null, fdsActionDropdownItems.get(16));

		Assert.assertEquals(
			fdsActionDropdownItems.toString(), 17,
			fdsActionDropdownItems.size());

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-103654")) {

			fdsActionDropdownItems = getFDSActionDropdownItems();

			assertFDSActionDropdownItemIds(
				new String[] {
					"editFolder", "actionLink", "view-content", "view-file",
					"actionLinkFolder", "show-details", "translate", "expire",
					"update-dates-menu", "subscribe", "unsubscribe",
					"version-history", "move", "copy-menu",
					"export-for-translation", "import-translation", "share",
					"permissions-menu", "delete"
				},
				fdsActionDropdownItems);
			FrontendDataSetTestUtil.assertFDSActionDropdownItem(
				"bell-on", "subscribe", "Subscribe", "post",
				fdsActionDropdownItems.get(9));
			FrontendDataSetTestUtil.assertFDSActionDropdownItem(
				"bell-off", "unsubscribe", "Unsubscribe", "post",
				fdsActionDropdownItems.get(10));
		}
	}

	@FeatureFlags(
		featureFlags = {
			@FeatureFlag(enable = false, value = "LPD-114063"),
			@FeatureFlag("LPD-72278")
		}
	)
	@Test
	@TestInfo("LPD-100130")
	public void testGetFDSActionDropdownItemsWithAddToLaunchEnabled()
		throws Exception {

		List<FDSActionDropdownItem> fdsActionDropdownItems =
			getFDSActionDropdownItems();

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"rocket", "addToLaunch", "Add to Launch", "get",
			fdsActionDropdownItems.get(7));
		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"time", "expire", "Expire", "post", fdsActionDropdownItems.get(8));

		Assert.assertEquals(
			fdsActionDropdownItems.toString(), 18,
			fdsActionDropdownItems.size());
	}

	@FeatureFlag("LPD-114063")
	@Test
	@TestInfo("LPD-116791")
	public void testGetFDSActionDropdownItemsWithManagePermissionsEnabled()
		throws Exception {

		List<FDSActionDropdownItem> fdsActionDropdownItems =
			getFDSActionDropdownItems();

		FDSActionDropdownItem managePermissionsFDSActionDropdownItem =
			fdsActionDropdownItems.get(15);

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "manage-permissions", "Manage Permissions",
			"get", managePermissionsFDSActionDropdownItem);

		String href = (String)managePermissionsFDSActionDropdownItem.get(
			"href");

		Assert.assertTrue(
			href.contains(
				GroupConstants.CMS_FRIENDLY_URL +
					"/permissions?className={entryClassName}&classPK=" +
						"{embedded.id}&redirect="));

		FrontendDataSetTestUtil.assertFDSActionDropdownItem(
			"password-policies", "permissions-menu", "Permissions", null,
			"contextual", null, fdsActionDropdownItems.get(16));

		Assert.assertEquals(
			fdsActionDropdownItems.toString(), 18,
			fdsActionDropdownItems.size());
	}

	@Override
	protected Map<String, String> getExpectedCreationMenuItems()
		throws PortalException {

		return LinkedHashMapBuilder.put(
			"folder", StringPool.BLANK
		).put(
			"basic-web-content", getRedirect("L_CMS_BASIC_WEB_CONTENT")
		).put(
			"blog", getRedirect("L_CMS_BLOG")
		).build();
	}

	@Override
	protected String getFilterString() {
		return "cmsRoot eq true and cmsSection eq 'contents' and " +
			"rootDescendantNode eq false";
	}

	@Override
	protected String getObjectFolderExternalReferenceCode() {
		return ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES;
	}

	@Override
	protected String getRootObjectEntryFolderExternalReferenceCode() {
		return ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS;
	}

	@Override
	protected Object getSectionDisplayContext(
			HttpServletRequest httpServletRequest)
		throws Exception {

		_fragmentRenderer.render(
			fragmentRendererContext, httpServletRequest,
			new MockHttpServletResponse());

		Object contentsSectionDisplayContext = httpServletRequest.getAttribute(
			"com.liferay.site.cms.site.initializer.internal.display.context." +
				"ViewContentsSectionDisplayContext");

		Assert.assertNotNull(contentsSectionDisplayContext);

		return contentsSectionDisplayContext;
	}

	@Override
	protected boolean isFolderSearchEnabled() {
		return true;
	}

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.fragment.renderer.ViewContentsJSPSectionFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

}