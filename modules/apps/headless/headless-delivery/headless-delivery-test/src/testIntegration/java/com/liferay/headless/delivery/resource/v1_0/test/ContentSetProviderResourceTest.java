/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.headless.delivery.client.dto.v1_0.ContentSetProvider;
import com.liferay.headless.delivery.client.dto.v1_0.DefaultContentSetProvider;
import com.liferay.headless.delivery.client.dto.v1_0.RelatedContentSetProvider;
import com.liferay.headless.delivery.client.dto.v1_0.RepeatableFieldContentSetProvider;
import com.liferay.headless.delivery.client.pagination.Page;
import com.liferay.headless.delivery.client.pagination.Pagination;
import com.liferay.headless.delivery.client.resource.v1_0.ContentSetProviderResource;
import com.liferay.info.collection.provider.CollectionQuery;
import com.liferay.info.collection.provider.InfoCollectionProvider;
import com.liferay.info.collection.provider.RelatedInfoItemCollectionProvider;
import com.liferay.info.collection.provider.RepeatableFieldInfoItemCollectionProvider;
import com.liferay.info.collection.provider.SingleFormVariationInfoCollectionProvider;
import com.liferay.info.exception.NoSuchFormVariationException;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldSet;
import com.liferay.info.field.InfoFieldSetEntry;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.form.InfoForm;
import com.liferay.info.item.InfoItemFormVariation;
import com.liferay.info.item.provider.InfoItemFormVariationsProvider;
import com.liferay.info.item.provider.RepeatableFieldsInfoItemFormProvider;
import com.liferay.info.localized.InfoLocalizedValue;
import com.liferay.info.pagination.InfoPage;
import com.liferay.journal.model.JournalArticle;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Thiago Buarque
 */
@RunWith(Arquillian.class)
public class ContentSetProviderResourceTest
	extends BaseContentSetProviderResourceTestCase {

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		for (ServiceRegistration<?> serviceRegistration :
				_serviceRegistrations) {

			serviceRegistration.unregister();
		}
	}

	@Override
	@Test
	public void testGetSiteContentSetProvidersPage() throws Exception {
		_testGetSiteContentSetProvidersPageWhenContentSetProviderIsNotAvailable();
		_testGetSiteContentSetProvidersPageWhenInfoCollectionProviderIsNotSingleFormVariation();
		_testGetSiteContentSetProvidersPageWithInvalidType();
		_testGetSiteContentSetProvidersPageWithRelatedType();
		_testGetSiteContentSetProvidersPageWithRelatedTypeAndAssetSourceItemType();
		_testGetSiteContentSetProvidersPageWithRelatedTypeWithoutSourceItemType();
		_testGetSiteContentSetProvidersPageWithRepeatableFieldType();
		_testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenSourceItemSubtypeIsFromAnotherSite();
		_testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenSourceItemSubtypeIsInvalid();
		_testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenSourceItemTypeFormVariationsIsEmpty();
		_testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenSourceItemTypeIsNotSupported();
		_testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenTitleIsNull();
		_testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWithoutRequiredSourceItemSubtype();
		_testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWithoutSourceItemSubtype();
		_testGetSiteContentSetProvidersPageWithSearch();
		_testGetSiteContentSetProvidersPageWithServiceContextScopeGroup();
		_testGetSiteContentSetProvidersPageWithServiceContextUser();
		_testGetSiteContentSetProvidersPageWithSourceItemType();
		_testGetSiteContentSetProvidersPageWithoutViewPermission();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"fieldName", "itemSubtype", "itemType", "key", "sourceItemSubtype",
			"sourceItemType", "title", "type"
		};
	}

	@Override
	protected ContentSetProvider
			testGetSiteContentSetProvidersPage_addContentSetProvider(
				Long siteId, ContentSetProvider contentSetProvider)
		throws Exception {

		DefaultContentSetProvider defaultContentSetProvider =
			_createRandomDefaultContentSetProvider();

		_registerInfoCollectionProvider(() -> true, defaultContentSetProvider);

		return defaultContentSetProvider;
	}

	@Override
	protected Long testGetSiteContentSetProvidersPage_getIrrelevantSiteId() {
		return null;
	}

	private void _assertNotContains(
		ContentSetProvider contentSetProvider,
		List<ContentSetProvider> contentSetProviders) {

		Assert.assertFalse(
			ListUtil.exists(
				contentSetProviders,
				curContentSetProvider -> equals(
					contentSetProvider, curContentSetProvider)));
	}

	private InfoField<?> _createInfoField(String label, boolean repeatable) {
		return InfoField.builder(
		).infoFieldType(
			TextInfoFieldType.INSTANCE
		).namespace(
			RandomTestUtil.randomString()
		).name(
			RandomTestUtil.randomString()
		).labelInfoLocalizedValue(
			InfoLocalizedValue.singleValue(label)
		).repeatable(
			repeatable
		).build();
	}

	private InfoFieldSet _createInfoFieldSet(String label) {
		return InfoFieldSet.builder(
		).labelInfoLocalizedValue(
			InfoLocalizedValue.singleValue(label)
		).name(
			RandomTestUtil.randomString()
		).build();
	}

	private DefaultContentSetProvider _createRandomDefaultContentSetProvider() {
		DefaultContentSetProvider defaultContentSetProvider =
			new DefaultContentSetProvider();

		defaultContentSetProvider.setItemSubtype(RandomTestUtil.randomString());
		defaultContentSetProvider.setItemType(RandomTestUtil.randomString());
		defaultContentSetProvider.setKey(RandomTestUtil.randomString());
		defaultContentSetProvider.setTitle(RandomTestUtil.randomString());
		defaultContentSetProvider.setType(
			ContentSetProvider.Type.DEFAULT_CONTENT_SET_PROVIDER);

		return defaultContentSetProvider;
	}

	private RelatedContentSetProvider _createRandomRelatedContentSetProvider(
		String sourceItemType) {

		RelatedContentSetProvider relatedContentSetProvider =
			new RelatedContentSetProvider();

		relatedContentSetProvider.setItemSubtype(RandomTestUtil.randomString());
		relatedContentSetProvider.setItemType(RandomTestUtil.randomString());
		relatedContentSetProvider.setKey(RandomTestUtil.randomString());
		relatedContentSetProvider.setSourceItemType(sourceItemType);
		relatedContentSetProvider.setTitle(RandomTestUtil.randomString());
		relatedContentSetProvider.setType(
			ContentSetProvider.Type.RELATED_CONTENT_SET_PROVIDER);

		return relatedContentSetProvider;
	}

	private ContentSetProviderResource _getContentSetProviderResource(
		String password, User user) {

		return ContentSetProviderResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private List<ContentSetProvider> _getContentSetProviders(
			String search, long siteId, String sourceItemSubtype,
			String sourceItemType, ContentSetProvider.Type type)
		throws Exception {

		Page<ContentSetProvider> page =
			contentSetProviderResource.getSiteContentSetProvidersPage(
				siteId, search, sourceItemSubtype, sourceItemType,
				(type == null) ? null : type.getValue(), Pagination.of(1, 500));

		return (List<ContentSetProvider>)page.getItems();
	}

	private List<ContentSetProvider> _getRepeatableFieldContentSetProviders(
			String search, long siteId, String sourceItemSubtype,
			String sourceItemType)
		throws Exception {

		return _getContentSetProviders(
			search, siteId, sourceItemSubtype, sourceItemType,
			ContentSetProvider.Type.REPEATABLE_FIELD_CONTENT_SET_PROVIDER);
	}

	private void _registerInfoCollectionProvider(
		BooleanSupplier availableBooleanSupplier,
		DefaultContentSetProvider defaultContentSetProvider) {

		_registerService(
			InfoCollectionProvider.class, null,
			new TestInfoCollectionProvider(
				availableBooleanSupplier, defaultContentSetProvider));
	}

	private void _registerRelatedInfoItemCollectionProvider(
		boolean available,
		RelatedContentSetProvider relatedContentSetProvider) {

		_registerService(
			RelatedInfoItemCollectionProvider.class,
			relatedContentSetProvider.getSourceItemType(),
			new TestRelatedInfoItemCollectionProvider(
				available, relatedContentSetProvider));
	}

	private void _registerRepeatableFieldsInfoItemFormProvider(
		List<InfoFieldSetEntry> infoFieldSetEntries, String sourceItemSubtype,
		String sourceItemType) {

		_registerService(
			InfoItemFormVariationsProvider.class, sourceItemType,
			new TestInfoItemFormVariationsProvider(
				sourceItemSubtype, testGroup.getGroupId()));
		_registerService(
			RepeatableFieldsInfoItemFormProvider.class, sourceItemType,
			new TestRepeatableFieldsInfoItemFormProvider(
				sourceItemSubtype, infoFieldSetEntries));
	}

	private <T> void _registerService(
		Class<T> clazz, String itemClassName, T service) {

		Bundle bundle = FrameworkUtil.getBundle(
			ContentSetProviderResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		if (itemClassName == null) {
			_serviceRegistrations.add(
				bundleContext.registerService(clazz, service, null));

			return;
		}

		_serviceRegistrations.add(
			bundleContext.registerService(
				clazz, service,
				HashMapDictionaryBuilder.<String, Object>put(
					"item.class.name", itemClassName
				).build()));
	}

	private void _testGetSiteContentSetProvidersPageWhenContentSetProviderIsNotAvailable()
		throws Exception {

		AtomicBoolean available = new AtomicBoolean(true);
		DefaultContentSetProvider defaultContentSetProvider =
			_createRandomDefaultContentSetProvider();

		_registerInfoCollectionProvider(
			available::get, defaultContentSetProvider);

		assertContains(
			defaultContentSetProvider,
			_getContentSetProviders(
				null, testGroup.getGroupId(), null, null, null));

		available.set(false);

		_assertNotContains(
			defaultContentSetProvider,
			_getContentSetProviders(
				null, testGroup.getGroupId(), null, null, null));
	}

	private void _testGetSiteContentSetProvidersPageWhenInfoCollectionProviderIsNotSingleFormVariation()
		throws Exception {

		DefaultContentSetProvider defaultContentSetProvider =
			_createRandomDefaultContentSetProvider();

		defaultContentSetProvider.setItemSubtype((String)null);

		_registerService(
			InfoCollectionProvider.class, null,
			new InfoCollectionProvider<Object>() {

				@Override
				public InfoPage<Object> getCollectionInfoPage(
					CollectionQuery collectionQuery) {

					return null;
				}

				@Override
				public String getCollectionItemClassName() {
					return defaultContentSetProvider.getItemType();
				}

				@Override
				public String getKey() {
					return defaultContentSetProvider.getKey();
				}

				@Override
				public String getLabel(Locale locale) {
					return defaultContentSetProvider.getTitle();
				}

			});

		assertContains(
			defaultContentSetProvider,
			_getContentSetProviders(
				null, testGroup.getGroupId(), null, null, null));
	}

	private void _testGetSiteContentSetProvidersPageWithInvalidType()
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.OFF)) {

			assertHttpResponseStatusCode(
				400,
				contentSetProviderResource.
					getSiteContentSetProvidersPageHttpResponse(
						testGroup.getGroupId(), null, null, null,
						RandomTestUtil.randomString(), Pagination.of(1, 10)));
		}
	}

	private void _testGetSiteContentSetProvidersPageWithRelatedType()
		throws Exception {

		String sourceItemType = RandomTestUtil.randomString();

		RelatedContentSetProvider relatedContentSetProvider =
			_createRandomRelatedContentSetProvider(sourceItemType);

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider);

		_registerRelatedInfoItemCollectionProvider(
			false, _createRandomRelatedContentSetProvider(sourceItemType));
		_registerRelatedInfoItemCollectionProvider(
			true,
			_createRandomRelatedContentSetProvider(
				RandomTestUtil.randomString()));

		assertEquals(
			Collections.singletonList(relatedContentSetProvider),
			_getContentSetProviders(
				null, testGroup.getGroupId(), null, sourceItemType,
				ContentSetProvider.Type.RELATED_CONTENT_SET_PROVIDER));
	}

	private void _testGetSiteContentSetProvidersPageWithRelatedTypeAndAssetSourceItemType()
		throws Exception {

		RelatedContentSetProvider relatedContentSetProvider1 =
			_createRandomRelatedContentSetProvider(AssetEntry.class.getName());

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider1);

		RelatedContentSetProvider relatedContentSetProvider2 =
			_createRandomRelatedContentSetProvider(
				JournalArticle.class.getName());

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider2);

		List<ContentSetProvider> contentSetProviders = _getContentSetProviders(
			null, testGroup.getGroupId(), null, JournalArticle.class.getName(),
			ContentSetProvider.Type.RELATED_CONTENT_SET_PROVIDER);

		assertContains(relatedContentSetProvider1, contentSetProviders);
		assertContains(relatedContentSetProvider2, contentSetProviders);
	}

	private void _testGetSiteContentSetProvidersPageWithRelatedTypeWithoutSourceItemType()
		throws Exception {

		_registerRelatedInfoItemCollectionProvider(
			true,
			_createRandomRelatedContentSetProvider(
				RandomTestUtil.randomString()));

		Assert.assertEquals(
			Collections.emptyList(),
			_getContentSetProviders(
				null, testGroup.getGroupId(), null, null,
				ContentSetProvider.Type.RELATED_CONTENT_SET_PROVIDER));
	}

	private void _testGetSiteContentSetProvidersPageWithRepeatableFieldType()
		throws Exception {

		InfoField<?> infoField = _createInfoField(
			RandomTestUtil.randomString(), true);
		InfoFieldSet infoFieldSet = _createInfoFieldSet(
			RandomTestUtil.randomString());

		String sourceItemSubtype = RandomTestUtil.randomString();
		String sourceItemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(
				infoField,
				_createInfoField(RandomTestUtil.randomString(), false),
				infoFieldSet),
			sourceItemSubtype, sourceItemType);

		assertEqualsIgnoringOrder(
			Arrays.asList(
				_toRepeatableFieldContentSetProvider(
					infoField, sourceItemSubtype, sourceItemType),
				_toRepeatableFieldContentSetProvider(
					infoFieldSet, sourceItemSubtype, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));
	}

	private void _testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenSourceItemSubtypeIsFromAnotherSite()
		throws Exception {

		InfoField<?> infoField = _createInfoField(
			RandomTestUtil.randomString(), true);

		String sourceItemSubtype = RandomTestUtil.randomString();
		String sourceItemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField), sourceItemSubtype, sourceItemType);

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField, sourceItemSubtype, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));

		Assert.assertEquals(
			Collections.emptyList(),
			_getRepeatableFieldContentSetProviders(
				null, irrelevantGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));
	}

	private void _testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenSourceItemSubtypeIsInvalid()
		throws Exception {

		InfoField<?> infoField = _createInfoField(
			RandomTestUtil.randomString(), true);

		String sourceItemSubtype = RandomTestUtil.randomString();
		String sourceItemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField), sourceItemSubtype, sourceItemType);

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField, sourceItemSubtype, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));

		Assert.assertEquals(
			Collections.emptyList(),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), RandomTestUtil.randomString(),
				sourceItemType));
	}

	private void _testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenSourceItemTypeFormVariationsIsEmpty()
		throws Exception {

		InfoField<?> infoField = _createInfoField(
			RandomTestUtil.randomString(), true);

		String sourceItemSubtype = RandomTestUtil.randomString();
		String sourceItemType = RandomTestUtil.randomString();

		_registerService(
			RepeatableFieldsInfoItemFormProvider.class, sourceItemType,
			new TestRepeatableFieldsInfoItemFormProvider(
				sourceItemSubtype, Arrays.asList(infoField)));

		Assert.assertEquals(
			Collections.emptyList(),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));

		_registerService(
			InfoItemFormVariationsProvider.class, sourceItemType,
			new TestInfoItemFormVariationsProvider(
				sourceItemSubtype, testGroup.getGroupId()));

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField, sourceItemSubtype, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));
	}

	private void _testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenSourceItemTypeIsNotSupported()
		throws Exception {

		InfoField<?> infoField = _createInfoField(
			RandomTestUtil.randomString(), true);

		String sourceItemSubtype = RandomTestUtil.randomString();
		String sourceItemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField), sourceItemSubtype, sourceItemType);

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField, sourceItemSubtype, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));

		Assert.assertEquals(
			Collections.emptyList(),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), null,
				RandomTestUtil.randomString()));
	}

	private void _testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWhenTitleIsNull()
		throws Exception {

		InfoField<?> infoField1 = _createInfoField(
			RandomTestUtil.randomString(), true);
		InfoField<?> infoField2 = InfoField.builder(
		).infoFieldType(
			TextInfoFieldType.INSTANCE
		).namespace(
			RandomTestUtil.randomString()
		).name(
			RandomTestUtil.randomString()
		).labelInfoLocalizedValue(
			InfoLocalizedValue.<String>builder(
			).build()
		).repeatable(
			true
		).build();

		String sourceItemSubtype = RandomTestUtil.randomString();
		String sourceItemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField2, infoField1), sourceItemSubtype,
			sourceItemType);

		assertEquals(
			Arrays.asList(
				_toRepeatableFieldContentSetProvider(
					infoField1, sourceItemSubtype, sourceItemType),
				_toRepeatableFieldContentSetProvider(
					infoField2, sourceItemSubtype, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField1, sourceItemSubtype, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				infoField1.getLabel(LocaleUtil.getDefault()),
				testGroup.getGroupId(), sourceItemSubtype, sourceItemType));
	}

	private void _testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWithoutRequiredSourceItemSubtype()
		throws Exception {

		InfoField<?> infoField = _createInfoField(
			RandomTestUtil.randomString(), true);

		String sourceItemSubtype = RandomTestUtil.randomString();
		String sourceItemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField), sourceItemSubtype, sourceItemType);

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField, sourceItemSubtype, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), sourceItemSubtype,
				sourceItemType));

		Assert.assertEquals(
			Collections.emptyList(),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), null, sourceItemType));
	}

	private void _testGetSiteContentSetProvidersPageWithRepeatableFieldTypeWithoutSourceItemSubtype()
		throws Exception {

		InfoField<?> infoField = _createInfoField(
			RandomTestUtil.randomString(), true);

		String sourceItemType = RandomTestUtil.randomString();

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField), null, sourceItemType);

		assertEquals(
			Collections.singletonList(
				_toRepeatableFieldContentSetProvider(
					infoField, null, sourceItemType)),
			_getRepeatableFieldContentSetProviders(
				null, testGroup.getGroupId(), null, sourceItemType));
	}

	private void _testGetSiteContentSetProvidersPageWithSearch()
		throws Exception {

		String search = StringUtil.toLowerCase(RandomTestUtil.randomString());

		DefaultContentSetProvider defaultContentSetProvider1 =
			_createRandomDefaultContentSetProvider();

		defaultContentSetProvider1.setTitle(
			StringBundler.concat(
				"B", RandomTestUtil.randomString(),
				StringUtil.toUpperCase(search), RandomTestUtil.randomString()));

		_registerInfoCollectionProvider(() -> true, defaultContentSetProvider1);

		DefaultContentSetProvider defaultContentSetProvider2 =
			_createRandomDefaultContentSetProvider();

		defaultContentSetProvider2.setTitle(
			StringBundler.concat(
				"a", RandomTestUtil.randomString(), search,
				RandomTestUtil.randomString()));

		_registerInfoCollectionProvider(() -> true, defaultContentSetProvider2);

		_registerInfoCollectionProvider(
			() -> true, _createRandomDefaultContentSetProvider());

		assertEquals(
			Arrays.asList(
				defaultContentSetProvider2, defaultContentSetProvider1),
			_getContentSetProviders(
				search, testGroup.getGroupId(), null, null, null));
	}

	private void _testGetSiteContentSetProvidersPageWithServiceContextScopeGroup()
		throws Exception {

		DefaultContentSetProvider defaultContentSetProvider =
			_createRandomDefaultContentSetProvider();

		defaultContentSetProvider.setTitle(
			String.valueOf(testGroup.getGroupId()));

		_registerService(
			InfoCollectionProvider.class, null,
			new TestInfoCollectionProvider(
				() -> {
					ServiceContext serviceContext =
						ServiceContextThreadLocal.getServiceContext();

					return serviceContext.getScopeGroupId() ==
						testGroup.getGroupId();
				},
				defaultContentSetProvider) {

				@Override
				public String getLabel(Locale locale) {
					ServiceContext serviceContext =
						ServiceContextThreadLocal.getServiceContext();

					return String.valueOf(serviceContext.getScopeGroupId());
				}

			});

		assertContains(
			defaultContentSetProvider,
			_getContentSetProviders(
				null, testGroup.getGroupId(), null, null, null));
		_assertNotContains(
			defaultContentSetProvider,
			_getContentSetProviders(
				null, irrelevantGroup.getGroupId(), null, null, null));
	}

	private void _testGetSiteContentSetProvidersPageWithServiceContextUser()
		throws Exception {

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		DefaultContentSetProvider defaultContentSetProvider =
			_createRandomDefaultContentSetProvider();

		_registerInfoCollectionProvider(
			() -> {
				ServiceContext serviceContext =
					ServiceContextThreadLocal.getServiceContext();

				return serviceContext.getUserId() == user.getUserId();
			},
			defaultContentSetProvider);

		ContentSetProviderResource userContentSetProviderResource =
			_getContentSetProviderResource(password, user);

		Page<ContentSetProvider> page =
			userContentSetProviderResource.getSiteContentSetProvidersPage(
				testGroup.getGroupId(), null, null, null, null,
				Pagination.of(1, 500));

		assertContains(
			defaultContentSetProvider,
			(List<ContentSetProvider>)page.getItems());

		_assertNotContains(
			defaultContentSetProvider,
			_getContentSetProviders(
				null, testGroup.getGroupId(), null, null, null));
	}

	private void _testGetSiteContentSetProvidersPageWithSourceItemType()
		throws Exception {

		DefaultContentSetProvider defaultContentSetProvider =
			_createRandomDefaultContentSetProvider();

		_registerInfoCollectionProvider(() -> true, defaultContentSetProvider);

		String sourceItemType = RandomTestUtil.randomString();

		RelatedContentSetProvider relatedContentSetProvider =
			_createRandomRelatedContentSetProvider(sourceItemType);

		_registerRelatedInfoItemCollectionProvider(
			true, relatedContentSetProvider);

		InfoField<?> infoField = _createInfoField(
			RandomTestUtil.randomString(), true);

		_registerRepeatableFieldsInfoItemFormProvider(
			Arrays.asList(infoField), null, sourceItemType);

		List<ContentSetProvider> contentSetProviders = _getContentSetProviders(
			null, testGroup.getGroupId(), null, sourceItemType, null);

		assertContains(
			_toRepeatableFieldContentSetProvider(
				infoField, null, sourceItemType),
			contentSetProviders);
		assertContains(defaultContentSetProvider, contentSetProviders);
		assertContains(relatedContentSetProvider, contentSetProviders);

		contentSetProviders = _getContentSetProviders(
			null, testGroup.getGroupId(), null, null, null);

		assertContains(defaultContentSetProvider, contentSetProviders);
		_assertNotContains(relatedContentSetProvider, contentSetProviders);
	}

	private void _testGetSiteContentSetProvidersPageWithoutViewPermission()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		group.setType(GroupConstants.TYPE_SITE_PRIVATE);

		group = _groupLocalService.updateGroup(group);

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		_userLocalService.addGroupUsers(
			group.getGroupId(), new long[] {user.getUserId()});

		ContentSetProviderResource userContentSetProviderResource =
			_getContentSetProviderResource(password, user);

		assertHttpResponseStatusCode(
			200,
			userContentSetProviderResource.
				getSiteContentSetProvidersPageHttpResponse(
					group.getGroupId(), null, null, null, null,
					Pagination.of(1, 10)));

		_userLocalService.deleteGroupUser(group.getGroupId(), user);

		assertHttpResponseStatusCode(
			404,
			userContentSetProviderResource.
				getSiteContentSetProvidersPageHttpResponse(
					group.getGroupId(), null, null, null, null,
					Pagination.of(1, 10)));
	}

	private ContentSetProvider _toRepeatableFieldContentSetProvider(
		InfoFieldSetEntry infoFieldSetEntry, String sourceItemSubtype,
		String sourceItemType) {

		RepeatableFieldContentSetProvider repeatableFieldContentSetProvider =
			new RepeatableFieldContentSetProvider();

		repeatableFieldContentSetProvider.setFieldName(
			infoFieldSetEntry.getUniqueId());
		repeatableFieldContentSetProvider.setKey(
			RepeatableFieldInfoItemCollectionProvider.class.getName());
		repeatableFieldContentSetProvider.setSourceItemSubtype(
			sourceItemSubtype);
		repeatableFieldContentSetProvider.setSourceItemType(sourceItemType);
		repeatableFieldContentSetProvider.setTitle(
			infoFieldSetEntry.getLabel(LocaleUtil.getDefault()));
		repeatableFieldContentSetProvider.setType(
			ContentSetProvider.Type.REPEATABLE_FIELD_CONTENT_SET_PROVIDER);

		return repeatableFieldContentSetProvider;
	}

	@Inject
	private GroupLocalService _groupLocalService;

	private final List<ServiceRegistration<?>> _serviceRegistrations =
		new ArrayList<>();

	@Inject
	private UserLocalService _userLocalService;

	private static class TestInfoCollectionProvider
		implements SingleFormVariationInfoCollectionProvider<Object> {

		public TestInfoCollectionProvider(
			BooleanSupplier availableBooleanSupplier,
			DefaultContentSetProvider defaultContentSetProvider) {

			_availableBooleanSupplier = availableBooleanSupplier;
			_defaultContentSetProvider = defaultContentSetProvider;
		}

		@Override
		public InfoPage<Object> getCollectionInfoPage(
			CollectionQuery collectionQuery) {

			return null;
		}

		@Override
		public String getCollectionItemClassName() {
			return _defaultContentSetProvider.getItemType();
		}

		@Override
		public String getFormVariationKey() {
			return _defaultContentSetProvider.getItemSubtype();
		}

		@Override
		public String getKey() {
			return _defaultContentSetProvider.getKey();
		}

		@Override
		public String getLabel(Locale locale) {
			return _defaultContentSetProvider.getTitle();
		}

		@Override
		public boolean isAvailable() {
			return _availableBooleanSupplier.getAsBoolean();
		}

		private final BooleanSupplier _availableBooleanSupplier;
		private final DefaultContentSetProvider _defaultContentSetProvider;

	}

	private static class TestInfoItemFormVariationsProvider
		implements InfoItemFormVariationsProvider<Object> {

		public TestInfoItemFormVariationsProvider(
			String formVariationKey, long groupId) {

			_formVariationKey = formVariationKey;
			_groupId = groupId;
		}

		@Override
		public Collection<InfoItemFormVariation> getInfoItemFormVariations(
			long groupId) {

			if (groupId != _groupId) {
				return Collections.emptyList();
			}

			return Collections.singletonList(
				new InfoItemFormVariation(
					groupId, _formVariationKey,
					InfoLocalizedValue.singleValue(
						RandomTestUtil.randomString())));
		}

		private final String _formVariationKey;
		private final long _groupId;

	}

	private static class TestRelatedInfoItemCollectionProvider
		implements RelatedInfoItemCollectionProvider<Object, Object>,
				   SingleFormVariationInfoCollectionProvider<Object> {

		public TestRelatedInfoItemCollectionProvider(
			boolean available,
			RelatedContentSetProvider relatedContentSetProvider) {

			_available = available;
			_relatedContentSetProvider = relatedContentSetProvider;
		}

		@Override
		public InfoPage<Object> getCollectionInfoPage(
			CollectionQuery collectionQuery) {

			return null;
		}

		@Override
		public String getCollectionItemClassName() {
			return _relatedContentSetProvider.getItemType();
		}

		@Override
		public String getFormVariationKey() {
			return _relatedContentSetProvider.getItemSubtype();
		}

		@Override
		public String getKey() {
			return _relatedContentSetProvider.getKey();
		}

		@Override
		public String getLabel(Locale locale) {
			return _relatedContentSetProvider.getTitle();
		}

		@Override
		public String getSourceItemClassName() {
			return _relatedContentSetProvider.getSourceItemType();
		}

		@Override
		public boolean isAvailable() {
			return _available;
		}

		private final boolean _available;
		private final RelatedContentSetProvider _relatedContentSetProvider;

	}

	private static class TestRepeatableFieldsInfoItemFormProvider
		implements RepeatableFieldsInfoItemFormProvider<Object> {

		public TestRepeatableFieldsInfoItemFormProvider(
			String formVariationKey,
			List<InfoFieldSetEntry> infoFieldSetEntries) {

			_formVariationKey = formVariationKey;
			_infoFieldSetEntries = infoFieldSetEntries;
		}

		@Override
		public InfoForm getInfoForm() {
			return null;
		}

		@Override
		public InfoForm getRepeatableFieldsInfoForm(String formVariationKey)
			throws NoSuchFormVariationException {

			if (!Objects.equals(formVariationKey, _formVariationKey)) {
				throw new NoSuchFormVariationException(formVariationKey, null);
			}

			return InfoForm.builder(
			).infoFieldSetEntries(
				_infoFieldSetEntries
			).build();
		}

		private final String _formVariationKey;
		private final List<InfoFieldSetEntry> _infoFieldSetEntries;

	}

}