/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.admin.rest.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.admin.rest.client.dto.v1_0.ObjectDefinition;
import com.liferay.object.admin.rest.client.dto.v1_0.ObjectFolder;
import com.liferay.object.admin.rest.client.dto.v1_0.ObjectFolderItem;
import com.liferay.object.admin.rest.client.pagination.Page;
import com.liferay.object.admin.rest.client.pagination.Pagination;
import com.liferay.object.admin.rest.resource.v1_0.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.portal.kernel.search.Document;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.Hits;
import com.liferay.portal.kernel.search.IndexWriterHelper;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerRegistryUtil;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Murilo Stodolni
 */
@RunWith(Arquillian.class)
public class ObjectFolderResourceTest extends BaseObjectFolderResourceTestCase {

	@Override
	@Test
	public void testGetObjectFoldersPage() throws Exception {
		super.testGetObjectFoldersPage();

		_testGetObjectFoldersPageWithUnmodifiableSystemObjectDefinition();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetObjectFolder() {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetObjectFolderByExternalReferenceCode() {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetObjectFolderByExternalReferenceCodeNotFound() {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetObjectFolderNotFound() {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetObjectFoldersPage() {
	}

	@Override
	@Test
	public void testPatchObjectFolder() throws Exception {
		super.testPatchObjectFolder();

		com.liferay.object.model.ObjectDefinition
			serviceBuilderObjectDefinition =
				ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectFolder postObjectFolder = testPostObjectFolder_addObjectFolder(
			new ObjectFolder() {
				{
					setExternalReferenceCode(RandomTestUtil.randomString());
					setLabel(
						Collections.singletonMap(
							"en_US", RandomTestUtil.randomString()));
					setName(
						StringUtil.toLowerCase(RandomTestUtil.randomString()));
					setObjectFolderItems(
						new ObjectFolderItem[] {
							new ObjectFolderItem() {
								{
									setLinkedObjectDefinition(false);
									setObjectDefinitionExternalReferenceCode(
										serviceBuilderObjectDefinition.
											getExternalReferenceCode());
									setPositionX(0);
									setPositionY(0);
								}
							}
						});
				}
			});

		postObjectFolder.setExternalReferenceCode(
			RandomTestUtil.randomString());

		ObjectFolder patchObjectFolder = objectFolderResource.patchObjectFolder(
			postObjectFolder.getId(), postObjectFolder);

		Assert.assertEquals(
			postObjectFolder.getExternalReferenceCode(),
			patchObjectFolder.getExternalReferenceCode());

		ObjectFolderItem[] objectFolderItems =
			patchObjectFolder.getObjectFolderItems();

		ObjectFolderItem objectFolderItem = objectFolderItems[0];

		Assert.assertEquals(
			serviceBuilderObjectDefinition.getExternalReferenceCode(),
			objectFolderItem.getObjectDefinitionExternalReferenceCode());

		Assert.assertEquals(
			Arrays.toString(objectFolderItems), 1, objectFolderItems.length);
	}

	@Override
	@Test
	public void testPutObjectFolder() throws Exception {
		super.testPutObjectFolder();

		com.liferay.object.model.ObjectDefinition
			serviceBuilderObjectDefinition =
				ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectFolder postObjectFolder = testPostObjectFolder_addObjectFolder(
			new ObjectFolder() {
				{
					setExternalReferenceCode(RandomTestUtil.randomString());
					setLabel(
						Collections.singletonMap(
							"en_US", RandomTestUtil.randomString()));
					setName(
						StringUtil.toLowerCase(RandomTestUtil.randomString()));
					setObjectFolderItems(
						new ObjectFolderItem[] {
							new ObjectFolderItem() {
								{
									setLinkedObjectDefinition(false);
									setObjectDefinitionExternalReferenceCode(
										serviceBuilderObjectDefinition.
											getExternalReferenceCode());
									setPositionX(0);
									setPositionY(0);
								}
							}
						});
				}
			});

		postObjectFolder.setObjectFolderItems(new ObjectFolderItem[0]);

		ObjectFolder putObjectFolder = objectFolderResource.putObjectFolder(
			postObjectFolder.getId(), postObjectFolder);

		ObjectFolderItem[] objectFolderItems =
			putObjectFolder.getObjectFolderItems();

		Assert.assertEquals(
			serviceBuilderObjectDefinition.getExternalReferenceCode(),
			objectFolderItems[0].getObjectDefinitionExternalReferenceCode());

		Assert.assertEquals(
			Arrays.toString(objectFolderItems), 1, objectFolderItems.length);
	}

	@Override
	@Test
	public void testPutObjectFolderByExternalReferenceCode() throws Exception {
		super.testPutObjectFolderByExternalReferenceCode();

		_testPutObjectFolderByExternalReferenceCodeMovedObjectDefinition();
		_testPutObjectFolderByExternalReferenceCodeUnmovedObjectDefinition();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"label"};
	}

	@Override
	protected ObjectFolder randomObjectFolder() throws Exception {
		ObjectFolder objectFolder = super.randomObjectFolder();

		objectFolder.setLabel(
			Collections.singletonMap("en_US", RandomTestUtil.randomString()));

		return objectFolder;
	}

	@Override
	protected ObjectFolder testDeleteObjectFolder_addObjectFolder()
		throws Exception {

		return testPostObjectFolder_addObjectFolder(randomObjectFolder());
	}

	@Override
	protected ObjectFolder testGetObjectFolder_addObjectFolder()
		throws Exception {

		return testPostObjectFolder_addObjectFolder(randomObjectFolder());
	}

	@Override
	protected ObjectFolder
			testGetObjectFolderByExternalReferenceCode_addObjectFolder()
		throws Exception {

		return testPostObjectFolder_addObjectFolder(randomObjectFolder());
	}

	@Override
	protected ObjectFolder testGetObjectFoldersPage_addObjectFolder(
			ObjectFolder objectFolder)
		throws Exception {

		return testPostObjectFolder_addObjectFolder(objectFolder);
	}

	@Override
	protected ObjectFolder testGraphQLObjectFolder_addObjectFolder()
		throws Exception {

		return testPostObjectFolder_addObjectFolder(randomObjectFolder());
	}

	@Override
	protected ObjectFolder testPatchObjectFolder_addObjectFolder()
		throws Exception {

		return testPostObjectFolder_addObjectFolder(randomObjectFolder());
	}

	@Override
	protected ObjectFolder testPostObjectFolder_addObjectFolder(
			ObjectFolder objectFolder)
		throws Exception {

		return objectFolderResource.postObjectFolder(objectFolder);
	}

	@Override
	protected ObjectFolder testPutObjectFolder_addObjectFolder()
		throws Exception {

		return testPostObjectFolder_addObjectFolder(randomObjectFolder());
	}

	@Override
	protected ObjectFolder
			testPutObjectFolderByExternalReferenceCode_addObjectFolder()
		throws Exception {

		return testPostObjectFolder_addObjectFolder(randomObjectFolder());
	}

	@Override
	protected ObjectFolder
			testPutObjectFolderByExternalReferenceCode_createObjectFolder()
		throws Exception {

		return testPostObjectFolder_addObjectFolder(randomObjectFolder());
	}

	private void _assertIndexed(
			boolean expected,
			com.liferay.object.model.ObjectDefinition
				serviceBuilderObjectDefinition)
		throws Exception {

		List<Long> objectDefinitionIds = _getIndexedObjectDefinitionIds(
			serviceBuilderObjectDefinition);

		Assert.assertEquals(
			expected,
			objectDefinitionIds.contains(
				serviceBuilderObjectDefinition.getObjectDefinitionId()));
	}

	private void _deleteObjectDefinitionDocument(
			com.liferay.object.model.ObjectDefinition
				serviceBuilderObjectDefinition)
		throws Exception {

		_assertIndexed(true, serviceBuilderObjectDefinition);

		Indexer<com.liferay.object.model.ObjectDefinition> indexer =
			IndexerRegistryUtil.nullSafeGetIndexer(
				com.liferay.object.model.ObjectDefinition.class);

		indexer.delete(serviceBuilderObjectDefinition);

		_indexWriterHelper.commit(
			serviceBuilderObjectDefinition.getCompanyId());

		_assertIndexed(false, serviceBuilderObjectDefinition);
	}

	private List<Long> _getIndexedObjectDefinitionIds(
			com.liferay.object.model.ObjectDefinition
				serviceBuilderObjectDefinition)
		throws Exception {

		SearchContext searchContext = new SearchContext();

		searchContext.setAttribute(
			Field.NAME, serviceBuilderObjectDefinition.getShortName());
		searchContext.setCompanyId(
			serviceBuilderObjectDefinition.getCompanyId());
		searchContext.setEntryClassNames(
			new String[] {
				com.liferay.object.model.ObjectDefinition.class.getName()
			});
		searchContext.setKeywords(
			serviceBuilderObjectDefinition.getShortName());

		Indexer<com.liferay.object.model.ObjectDefinition> indexer =
			IndexerRegistryUtil.nullSafeGetIndexer(
				com.liferay.object.model.ObjectDefinition.class);

		Hits hits = indexer.search(searchContext);

		List<Long> objectDefinitionIds = new ArrayList<>();

		for (Document document : hits.getDocs()) {
			objectDefinitionIds.add(
				GetterUtil.getLong(document.get(Field.ENTRY_CLASS_PK)));
		}

		return objectDefinitionIds;
	}

	private void _testGetObjectFoldersPageWithUnmodifiableSystemObjectDefinition()
		throws Exception {

		String name =
			com.liferay.object.test.util.ObjectDefinitionTestUtil.
				getRandomName();

		com.liferay.object.model.ObjectDefinition
			serviceBuilderObjectDefinition =
				com.liferay.object.test.util.ObjectDefinitionTestUtil.
					addUnmodifiableSystemObjectDefinition(
						null, TestPropsValues.getUserId(), name, null,
						RandomTestUtil.randomLocaleStringMap(), name, null,
						null, RandomTestUtil.randomLocaleStringMap(),
						ObjectDefinitionConstants.SCOPE_COMPANY, null, 1,
						Collections.emptyList());

		try {
			ObjectFolderItem objectFolderItem = null;

			Page<ObjectFolder> objectFoldersPage =
				objectFolderResource.getObjectFoldersPage(
					null, Pagination.of(1, 100));

			for (ObjectFolder objectFolder : objectFoldersPage.getItems()) {
				for (ObjectFolderItem existingObjectFolderItem :
						objectFolder.getObjectFolderItems()) {

					if (!Objects.equals(
							existingObjectFolderItem.
								getObjectDefinitionExternalReferenceCode(),
							serviceBuilderObjectDefinition.
								getExternalReferenceCode())) {

						continue;
					}

					objectFolderItem = existingObjectFolderItem;

					break;
				}

				if (objectFolderItem != null) {
					break;
				}
			}

			Assert.assertNotNull(objectFolderItem);

			ObjectDefinition objectDefinition =
				objectFolderItem.getObjectDefinition();

			Assert.assertEquals(
				serviceBuilderObjectDefinition.getExternalReferenceCode(),
				objectDefinition.getExternalReferenceCode());
		}
		finally {
			_objectDefinitionLocalService.deleteObjectDefinition(
				serviceBuilderObjectDefinition);
		}
	}

	private void _testPutObjectFolderByExternalReferenceCodeMovedObjectDefinition()
		throws Exception {

		com.liferay.object.model.ObjectDefinition
			serviceBuilderObjectDefinition =
				ObjectDefinitionTestUtil.addCustomObjectDefinition();

		_indexWriterHelper.commit(
			serviceBuilderObjectDefinition.getCompanyId());

		_deleteObjectDefinitionDocument(serviceBuilderObjectDefinition);

		ObjectFolder objectFolder = testPostObjectFolder_addObjectFolder(
			randomObjectFolder());

		objectFolder.setObjectFolderItems(
			new ObjectFolderItem[] {
				_toObjectFolderItem(
					false,
					serviceBuilderObjectDefinition.getExternalReferenceCode(),
					0, 0)
			});

		objectFolderResource.putObjectFolderByExternalReferenceCode(
			objectFolder.getExternalReferenceCode(), objectFolder);

		_indexWriterHelper.commit(
			serviceBuilderObjectDefinition.getCompanyId());

		_assertIndexed(true, serviceBuilderObjectDefinition);

		_objectDefinitionLocalService.deleteObjectDefinition(
			serviceBuilderObjectDefinition.getObjectDefinitionId());

		_objectFolderLocalService.deleteObjectFolder(objectFolder.getId());
	}

	private void _testPutObjectFolderByExternalReferenceCodeUnmovedObjectDefinition()
		throws Exception {

		com.liferay.object.model.ObjectDefinition
			serviceBuilderObjectDefinition =
				ObjectDefinitionTestUtil.addCustomObjectDefinition();

		_indexWriterHelper.commit(
			serviceBuilderObjectDefinition.getCompanyId());

		_deleteObjectDefinitionDocument(serviceBuilderObjectDefinition);

		ObjectFolder objectFolder =
			objectFolderResource.getObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_DEFAULT);

		ObjectFolderItem[] objectFolderItems =
			objectFolder.getObjectFolderItems();

		ObjectFolderItem[] newObjectFolderItems =
			new ObjectFolderItem[objectFolderItems.length];

		for (int i = 0; i < objectFolderItems.length; i++) {
			ObjectFolderItem objectFolderItem = objectFolderItems[i];

			newObjectFolderItems[i] = _toObjectFolderItem(
				objectFolderItem.getLinkedObjectDefinition(),
				objectFolderItem.getObjectDefinitionExternalReferenceCode(),
				objectFolderItem.getPositionX(),
				objectFolderItem.getPositionY());
		}

		objectFolder.setObjectFolderItems(newObjectFolderItems);

		objectFolderResource.putObjectFolderByExternalReferenceCode(
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_DEFAULT,
			objectFolder);

		_indexWriterHelper.commit(
			serviceBuilderObjectDefinition.getCompanyId());

		_assertIndexed(false, serviceBuilderObjectDefinition);

		_objectDefinitionLocalService.deleteObjectDefinition(
			serviceBuilderObjectDefinition.getObjectDefinitionId());
	}

	private ObjectFolderItem _toObjectFolderItem(
		Boolean linkedObjectDefinition,
		String objectDefinitionExternalReferenceCode, Integer positionX,
		Integer positionY) {

		ObjectFolderItem objectFolderItem = new ObjectFolderItem();

		objectFolderItem.setLinkedObjectDefinition(linkedObjectDefinition);
		objectFolderItem.setObjectDefinitionExternalReferenceCode(
			objectDefinitionExternalReferenceCode);
		objectFolderItem.setPositionX(positionX);
		objectFolderItem.setPositionY(positionY);

		return objectFolderItem;
	}

	@Inject
	private IndexWriterHelper _indexWriterHelper;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

}