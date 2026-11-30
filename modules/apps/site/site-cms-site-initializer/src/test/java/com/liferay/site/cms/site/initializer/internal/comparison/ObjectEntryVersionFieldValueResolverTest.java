/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.comparison;

import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.exception.NoSuchObjectEntryException;
import com.liferay.object.model.ObjectEntryVersion;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryVersionService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.security.xml.SecureXMLFactoryProvider;
import com.liferay.portal.kernel.security.xml.SecureXMLFactoryProviderUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.FastDateFormatFactoryImpl;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.stream.XMLInputFactory;
import javax.xml.transform.TransformerFactory;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.xml.sax.XMLReader;

/**
 * @author Jürgen Kappler
 */
public class ObjectEntryVersionFieldValueResolverTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		FastDateFormatFactoryUtil fastDateFormatFactoryUtil =
			new FastDateFormatFactoryUtil();

		fastDateFormatFactoryUtil.setFastDateFormatFactory(
			new FastDateFormatFactoryImpl());

		Mockito.when(
			_language.isAvailableLocale(Mockito.any(Locale.class))
		).thenReturn(
			true
		);

		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(_language);

		SecureXMLFactoryProviderUtil secureXMLFactoryProviderUtil =
			new SecureXMLFactoryProviderUtil();

		secureXMLFactoryProviderUtil.setSecureXMLFactoryProvider(
			new SecureXMLFactoryProvider() {

				@Override
				public DocumentBuilderFactory newDocumentBuilderFactory() {
					return DocumentBuilderFactory.newInstance();
				}

				@Override
				public TransformerFactory newTransformerFactory() {
					return TransformerFactory.newInstance();
				}

				@Override
				public XMLInputFactory newXMLInputFactory() {
					return XMLInputFactory.newInstance();
				}

				@Override
				public XMLReader newXMLReader() {
					return null;
				}

			});

		_objectEntryVersionFieldValueResolver =
			new ObjectEntryVersionFieldValueResolver(
				_dlAppLocalService, _dlFileEntryLocalService, _dlURLHelper,
				_language, _listTypeEntryLocalService, _objectEntryLocalService,
				_objectEntryVersionService, _objectRelationshipLocalService);
	}

	@Test
	public void testGetFieldValues() throws Exception {
		_testGetFieldValuesWithEmptyTranslation();
		_testGetFieldValuesWithoutTranslation();
		_testGetFieldValuesWithTranslation();
	}

	@Test
	public void testToDiffHtml() throws Exception {
		_testToDiffHtmlWithAttachmentObjectField();
		_testToDiffHtmlWithDateObjectField();
		_testToDiffHtmlWithoutDiffHtml();
		_testToDiffHtmlWithTextObjectField();
	}

	@Test
	public void testToDisplayValue() throws Exception {
		_testToDisplayValueWithAttachmentObjectField();
		_testToDisplayValueWithBooleanObjectField();
		_testToDisplayValueWithDateObjectField();
		_testToDisplayValueWithDateTimeObjectField();
		_testToDisplayValueWithHTMLFileName();
		_testToDisplayValueWithHTMLListTypeEntryName();
		_testToDisplayValueWithHTMLObjectEntryTitle();
		_testToDisplayValueWithHTMLTextValue();
		_testToDisplayValueWithLocationObjectField();
		_testToDisplayValueWithMultiselectPicklistObjectField();
		_testToDisplayValueWithNonexistentFileEntry();
		_testToDisplayValueWithNonexistentObjectEntry();
		_testToDisplayValueWithNullValue();
		_testToDisplayValueWithPicklistObjectField();
		_testToDisplayValueWithRelationshipObjectField();
		_testToDisplayValueWithRichTextObjectField();
	}

	private void _assertNullDisplayValue(String businessType) {
		Assert.assertEquals(
			StringPool.BLANK,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, _mockObjectField(businessType), null, null));
	}

	private ObjectField _mockObjectField(String businessType) {
		return _mockObjectField(businessType, null);
	}

	private ObjectField _mockObjectField(
		String businessType, String timeStorage) {

		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.getBusinessType()
		).thenReturn(
			businessType
		);

		List<ObjectFieldSetting> objectFieldSettings = Collections.emptyList();

		if (timeStorage != null) {
			ObjectFieldSetting objectFieldSetting = Mockito.mock(
				ObjectFieldSetting.class);

			Mockito.when(
				objectFieldSetting.getName()
			).thenReturn(
				ObjectFieldSettingConstants.NAME_TIME_STORAGE
			);

			Mockito.when(
				objectFieldSetting.getValue()
			).thenReturn(
				timeStorage
			);

			objectFieldSettings = Collections.singletonList(objectFieldSetting);
		}

		Mockito.when(
			objectField.getObjectFieldSettings()
		).thenReturn(
			objectFieldSettings
		);

		return objectField;
	}

	private ObjectField _mockRelationshipObjectField(long objectDefinitionId) {
		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP);

		long objectFieldId = RandomTestUtil.randomLong();

		Mockito.when(
			objectField.getObjectFieldId()
		).thenReturn(
			objectFieldId
		);

		ObjectRelationship objectRelationship = Mockito.mock(
			ObjectRelationship.class);

		Mockito.when(
			objectRelationship.getObjectDefinitionId1()
		).thenReturn(
			objectDefinitionId
		);

		Mockito.when(
			_objectRelationshipLocalService.
				fetchObjectRelationshipByObjectFieldId2(objectFieldId)
		).thenReturn(
			objectRelationship
		);

		return objectField;
	}

	private void _setUpAttachment(
			long fileEntryId, String fileName, String previewURL)
		throws Exception {

		DLFileEntry dlFileEntry = Mockito.mock(DLFileEntry.class);

		Mockito.when(
			dlFileEntry.getFileName()
		).thenReturn(
			fileName
		);

		Mockito.when(
			_dlFileEntryLocalService.fetchDLFileEntry(fileEntryId)
		).thenReturn(
			dlFileEntry
		);

		FileEntry fileEntry = Mockito.mock(FileEntry.class);
		FileVersion fileVersion = Mockito.mock(FileVersion.class);

		Mockito.when(
			fileEntry.getFileVersion()
		).thenReturn(
			fileVersion
		);

		Mockito.when(
			_dlAppLocalService.getFileEntry(fileEntryId)
		).thenReturn(
			fileEntry
		);

		Mockito.when(
			_dlURLHelper.getPreviewURL(
				fileEntry, fileVersion, null, StringPool.BLANK)
		).thenReturn(
			previewURL
		);
	}

	private void _setUpBooleanLabels() {
		Mockito.when(
			_language.get(Mockito.any(Locale.class), Mockito.eq("no"))
		).thenReturn(
			"No"
		);

		Mockito.when(
			_language.get(Mockito.any(Locale.class), Mockito.eq("yes"))
		).thenReturn(
			"Yes"
		);
	}

	private void _setUpListTypeEntry(
		long listTypeDefinitionId, String key, String name) {

		ListTypeEntry listTypeEntry = Mockito.mock(ListTypeEntry.class);

		Mockito.when(
			listTypeEntry.getName(_LANGUAGE_ID)
		).thenReturn(
			name
		);

		Mockito.when(
			_listTypeEntryLocalService.fetchListTypeEntry(
				listTypeDefinitionId, key)
		).thenReturn(
			listTypeEntry
		);
	}

	private void _setUpObjectEntryVersion(
			long objectEntryId, String content, int version)
		throws Exception {

		ObjectEntryVersion objectEntryVersion = Mockito.mock(
			ObjectEntryVersion.class);

		Mockito.when(
			objectEntryVersion.getContent()
		).thenReturn(
			content
		);

		Mockito.when(
			_objectEntryVersionService.getObjectEntryVersion(
				objectEntryId, version)
		).thenReturn(
			objectEntryVersion
		);
	}

	private void _testGetFieldValuesWithEmptyTranslation() throws Exception {
		long objectEntryId = RandomTestUtil.randomLong();
		int version = RandomTestUtil.randomInt();

		_setUpObjectEntryVersion(
			objectEntryId,
			JSONUtil.put(
				"friendlyUrlPath", "hello-world"
			).put(
				"friendlyUrlPath_i18n", JSONUtil.put("en_US", "hello-world")
			).put(
				"properties",
				JSONUtil.put(
					"title", "Hallo"
				).put(
					"title_i18n",
					JSONUtil.put(
						"de_DE", "Hallo"
					).put(
						"en_US", "Hello"
					).put(
						"es_ES", ""
					)
				)
			).toString(),
			version);

		Map<String, Object> fieldValues =
			_objectEntryVersionFieldValueResolver.getFieldValues(
				"en_US", "es_ES", objectEntryId, version);

		Assert.assertEquals(
			"hello-world", fieldValues.get("objectEntryFriendlyURL"));
		Assert.assertEquals("Hello", fieldValues.get("title"));

		Assert.assertEquals(fieldValues.toString(), 2, fieldValues.size());
	}

	private void _testGetFieldValuesWithTranslation() throws Exception {
		long objectEntryId = RandomTestUtil.randomLong();
		int version = RandomTestUtil.randomInt();

		_setUpObjectEntryVersion(
			objectEntryId,
			JSONUtil.put(
				"friendlyUrlPath", "hello-world"
			).put(
				"friendlyUrlPath_i18n",
				JSONUtil.put(
					"en_US", "hello-world"
				).put(
					"es_ES", "hola-mundo"
				)
			).put(
				"properties",
				JSONUtil.put(
					"content", "<p>Hello</p>"
				).put(
					"contentRawText", "Hello"
				).put(
					"title", "Hello"
				).put(
					"title_i18n",
					JSONUtil.put(
						"en_US", "Hello"
					).put(
						"es_ES", "Hola"
					)
				)
			).toString(),
			version);

		Map<String, Object> fieldValues =
			_objectEntryVersionFieldValueResolver.getFieldValues(
				"en_US", "es_ES", objectEntryId, version);

		Assert.assertEquals("<p>Hello</p>", fieldValues.get("content"));
		Assert.assertEquals(
			"hola-mundo", fieldValues.get("objectEntryFriendlyURL"));
		Assert.assertEquals("Hola", fieldValues.get("title"));

		Assert.assertEquals(fieldValues.toString(), 3, fieldValues.size());
	}

	private void _testGetFieldValuesWithoutTranslation() throws Exception {
		long objectEntryId = RandomTestUtil.randomLong();
		int version = RandomTestUtil.randomInt();

		_setUpObjectEntryVersion(
			objectEntryId,
			JSONUtil.put(
				"friendlyUrlPath", "hello-world"
			).put(
				"friendlyUrlPath_i18n", JSONUtil.put("en_US", "hello-world")
			).put(
				"properties",
				JSONUtil.put(
					"title", "Hallo"
				).put(
					"title_i18n",
					JSONUtil.put(
						"de_DE", "Hallo"
					).put(
						"en_US", "Hello"
					)
				)
			).toString(),
			version);

		Map<String, Object> fieldValues =
			_objectEntryVersionFieldValueResolver.getFieldValues(
				"en_US", "es_ES", objectEntryId, version);

		Assert.assertEquals(
			"hello-world", fieldValues.get("objectEntryFriendlyURL"));
		Assert.assertEquals("Hello", fieldValues.get("title"));

		Assert.assertEquals(fieldValues.toString(), 2, fieldValues.size());
	}

	private void _testToDiffHtmlWithAttachmentObjectField() throws Exception {
		Assert.assertEquals(
			"<span class=\"diff-html-removed\">old.png</span>" +
				"<span class=\"diff-html-added\">new.png</span>",
			_objectEntryVersionFieldValueResolver.toDiffHtml(
				"new.png",
				_mockObjectField(ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT),
				"old.png"));
	}

	private void _testToDiffHtmlWithDateObjectField() throws Exception {
		Assert.assertEquals(
			"<span class=\"diff-html-added\">09/15/2026</span>",
			_objectEntryVersionFieldValueResolver.toDiffHtml(
				"09/15/2026",
				_mockObjectField(ObjectFieldConstants.BUSINESS_TYPE_DATE),
				StringPool.BLANK));
	}

	private void _testToDiffHtmlWithTextObjectField() throws Exception {
		Assert.assertEquals(
			StringBundler.concat(
				"<span class=\"diff-html-removed\" id=\"removed-diff-0\" ",
				"previous=\"first-diff\" changeId=\"removed-diff-0\" ",
				"next=\"added-diff-0\">old</span>",
				"<span class=\"diff-html-added\" id=\"added-diff-0\" ",
				"previous=\"removed-diff-0\" changeId=\"added-diff-0\" ",
				"next=\"last-diff\">new</span>"),
			_objectEntryVersionFieldValueResolver.toDiffHtml(
				"new",
				_mockObjectField(ObjectFieldConstants.BUSINESS_TYPE_TEXT),
				"old"));
	}

	private void _testToDiffHtmlWithoutDiffHtml() throws Exception {
		_testToDiffHtmlWithoutDiffHtml(
			ObjectFieldConstants.BUSINESS_TYPE_DECIMAL);
		_testToDiffHtmlWithoutDiffHtml(
			ObjectFieldConstants.BUSINESS_TYPE_EMAIL_ADDRESS);
		_testToDiffHtmlWithoutDiffHtml(
			ObjectFieldConstants.BUSINESS_TYPE_INTEGER);
		_testToDiffHtmlWithoutDiffHtml(
			ObjectFieldConstants.BUSINESS_TYPE_LOCATION);
		_testToDiffHtmlWithoutDiffHtml(
			ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER);
		_testToDiffHtmlWithoutDiffHtml(
			ObjectFieldConstants.BUSINESS_TYPE_PHONE_NUMBER);
		_testToDiffHtmlWithoutDiffHtml(
			ObjectFieldConstants.BUSINESS_TYPE_PRECISION_DECIMAL);
		_testToDiffHtmlWithoutDiffHtml(
			ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP);
	}

	private void _testToDiffHtmlWithoutDiffHtml(String businessType)
		throws Exception {

		String addedDisplayValue = RandomTestUtil.randomString();
		String removedDisplayValue = RandomTestUtil.randomString();

		Assert.assertEquals(
			StringBundler.concat(
				"<span class=\"diff-html-removed\">", removedDisplayValue,
				"</span><span class=\"diff-html-added\">", addedDisplayValue,
				"</span>"),
			_objectEntryVersionFieldValueResolver.toDiffHtml(
				addedDisplayValue, _mockObjectField(businessType),
				removedDisplayValue));
	}

	private void _testToDisplayValueWithAttachmentObjectField()
		throws Exception {

		long fileEntryId = RandomTestUtil.randomLong();
		String fileName = RandomTestUtil.randomString();
		String previewURL = RandomTestUtil.randomString();

		_setUpAttachment(fileEntryId, fileName, previewURL);

		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT);

		String expectedDisplayValue = StringBundler.concat(
			"<img alt=\"", fileName,
			"\" class=\"border cms-compare-versions-attachment d-block mb-2 ",
			"mw-100 rounded\" src=\"", previewURL, "\" /> ", fileName);

		Assert.assertEquals(
			expectedDisplayValue,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null,
				HashMapBuilder.<String, Object>put(
					"id", fileEntryId
				).build()));
		Assert.assertEquals(
			expectedDisplayValue,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, fileEntryId));
	}

	private void _testToDisplayValueWithBooleanObjectField() {
		_setUpBooleanLabels();

		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_BOOLEAN);

		Assert.assertEquals(
			"No",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, false));
		Assert.assertEquals(
			"No",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, null));
		Assert.assertEquals(
			"Yes",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, true));
	}

	private void _testToDisplayValueWithDateObjectField() {
		Assert.assertEquals(
			"09/15/2026",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID,
				_mockObjectField(ObjectFieldConstants.BUSINESS_TYPE_DATE), null,
				_DATE_VALUE));
		Assert.assertEquals(
			"15.09.2026",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				"de_DE",
				_mockObjectField(ObjectFieldConstants.BUSINESS_TYPE_DATE), null,
				_DATE_VALUE));
	}

	private void _testToDisplayValueWithDateTimeObjectField() {
		ObjectField convertToUTCObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME,
			ObjectFieldSettingConstants.VALUE_CONVERT_TO_UTC);
		ObjectField useInputAsEnteredObjectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME,
			ObjectFieldSettingConstants.VALUE_USE_INPUT_AS_ENTERED);

		User user = Mockito.mock(User.class);

		Mockito.when(
			user.getTimeZoneId()
		).thenReturn(
			"America/New_York"
		);

		String convertToUTCDisplayValue =
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, convertToUTCObjectField, user,
				"2026-09-15T12:00:00.000Z");

		Assert.assertTrue(
			convertToUTCDisplayValue.startsWith("09/15/2026, 08:00"));

		String useInputAsEnteredDisplayValue =
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, useInputAsEnteredObjectField, user,
				"2026-09-15T12:00:00.000");

		Assert.assertTrue(
			useInputAsEnteredDisplayValue.startsWith("09/15/2026, 12:00"));
	}

	private void _testToDisplayValueWithHTMLFileName() throws Exception {
		long fileEntryId = RandomTestUtil.randomLong();
		String previewURL = RandomTestUtil.randomString();

		_setUpAttachment(
			fileEntryId, "\"><img src=x onerror=alert(1)>", previewURL);

		String escapedFileName = "&#34;&gt;&lt;img src=x onerror=alert(1)&gt;";

		Assert.assertEquals(
			StringBundler.concat(
				"<img alt=\"", escapedFileName,
				"\" class=\"border cms-compare-versions-attachment d-block ",
				"mb-2 mw-100 rounded\" src=\"", previewURL, "\" /> ",
				escapedFileName),
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID,
				_mockObjectField(ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT),
				null, fileEntryId));
	}

	private void _testToDisplayValueWithHTMLListTypeEntryName() {
		long listTypeDefinitionId = RandomTestUtil.randomLong();
		String key = RandomTestUtil.randomString();

		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_PICKLIST);

		Mockito.when(
			objectField.getListTypeDefinitionId()
		).thenReturn(
			listTypeDefinitionId
		);

		_setUpListTypeEntry(
			listTypeDefinitionId, key, "<img src=x onerror=alert(1)>");

		Assert.assertEquals(
			"&lt;img src=x onerror=alert(1)&gt;",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, key));
	}

	private void _testToDisplayValueWithHTMLObjectEntryTitle()
		throws Exception {

		long objectDefinitionId = RandomTestUtil.randomLong();
		long primaryKey = RandomTestUtil.randomLong();

		Mockito.when(
			_objectEntryLocalService.getTitleValue(
				objectDefinitionId, primaryKey)
		).thenReturn(
			"<img src=x onerror=alert(1)>"
		);

		Assert.assertEquals(
			"&lt;img src=x onerror=alert(1)&gt;",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, _mockRelationshipObjectField(objectDefinitionId),
				null, primaryKey));
	}

	private void _testToDisplayValueWithHTMLTextValue() {
		Assert.assertEquals(
			"&lt;img src=x onerror=alert(1)&gt;",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID,
				_mockObjectField(ObjectFieldConstants.BUSINESS_TYPE_TEXT), null,
				"<img src=x onerror=alert(1)>"));
	}

	private void _testToDisplayValueWithLocationObjectField() {
		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_LOCATION);

		Assert.assertEquals(
			"Passeig de Gracia &amp; Diagonal",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null,
				HashMapBuilder.<String, Object>put(
					"address", "Passeig de Gracia & Diagonal"
				).put(
					"coordinates",
					HashMapBuilder.<String, Object>put(
						"latitude", RandomTestUtil.randomDouble()
					).put(
						"longitude", RandomTestUtil.randomDouble()
					).build()
				).build()));
		Assert.assertEquals(
			StringPool.BLANK,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null,
				HashMapBuilder.<String, Object>put(
					"coordinates",
					HashMapBuilder.<String, Object>put(
						"latitude", RandomTestUtil.randomDouble()
					).put(
						"longitude", RandomTestUtil.randomDouble()
					).build()
				).build()));
		Assert.assertEquals(
			"&lt;img src=x onerror=alert(1)&gt;",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null,
				"<img src=x onerror=alert(1)>"));
	}

	private void _testToDisplayValueWithMultiselectPicklistObjectField() {
		long listTypeDefinitionId = RandomTestUtil.randomLong();

		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_MULTISELECT_PICKLIST);

		Mockito.when(
			objectField.getListTypeDefinitionId()
		).thenReturn(
			listTypeDefinitionId
		);

		String firstKey = RandomTestUtil.randomString();

		_setUpListTypeEntry(listTypeDefinitionId, firstKey, "First");

		String secondKey = RandomTestUtil.randomString();

		_setUpListTypeEntry(listTypeDefinitionId, secondKey, "Second");

		Assert.assertEquals(
			"First",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, firstKey));
		Assert.assertEquals(
			"First, Second",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null,
				new Object[] {firstKey, secondKey}));
		Assert.assertEquals(
			"First, Second",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null,
				Arrays.asList(firstKey, secondKey)));
		Assert.assertEquals(
			StringPool.BLANK,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, new Object[0]));
	}

	private void _testToDisplayValueWithNonexistentFileEntry() {
		long fileEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			_dlFileEntryLocalService.fetchDLFileEntry(fileEntryId)
		).thenReturn(
			null
		);

		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT);

		Assert.assertEquals(
			StringPool.BLANK,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, Collections.emptyMap()));
		Assert.assertEquals(
			StringPool.BLANK,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, fileEntryId));
	}

	private void _testToDisplayValueWithNonexistentObjectEntry()
		throws Exception {

		long primaryKey = RandomTestUtil.randomLong();

		Assert.assertEquals(
			StringPool.BLANK,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID,
				_mockObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP),
				null, primaryKey));

		NoSuchObjectEntryException noSuchObjectEntryException =
			new NoSuchObjectEntryException();
		long objectDefinitionId = RandomTestUtil.randomLong();

		Mockito.when(
			_objectEntryLocalService.getTitleValue(
				objectDefinitionId, primaryKey)
		).thenThrow(
			noSuchObjectEntryException
		);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ObjectEntryVersionFieldValueResolver.class.getName(),
				LoggerTestUtil.WARN)) {

			Assert.assertEquals(
				StringPool.BLANK,
				_objectEntryVersionFieldValueResolver.toDisplayValue(
					_LANGUAGE_ID,
					_mockRelationshipObjectField(objectDefinitionId), null,
					primaryKey));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertSame(
				noSuchObjectEntryException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private void _testToDisplayValueWithNullValue() {
		_setUpBooleanLabels();

		_assertNullDisplayValue(ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT);
		_assertNullDisplayValue(ObjectFieldConstants.BUSINESS_TYPE_DATE);
		_assertNullDisplayValue(ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME);
		_assertNullDisplayValue(ObjectFieldConstants.BUSINESS_TYPE_LOCATION);
		_assertNullDisplayValue(
			ObjectFieldConstants.BUSINESS_TYPE_MULTISELECT_PICKLIST);
		_assertNullDisplayValue(ObjectFieldConstants.BUSINESS_TYPE_PICKLIST);
		_assertNullDisplayValue(
			ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP);
		_assertNullDisplayValue(ObjectFieldConstants.BUSINESS_TYPE_TEXT);

		Assert.assertEquals(
			StringPool.BLANK,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, null, null, null));
	}

	private void _testToDisplayValueWithPicklistObjectField() {
		long listTypeDefinitionId = RandomTestUtil.randomLong();
		String key = RandomTestUtil.randomString();

		ObjectField objectField = _mockObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_PICKLIST);

		Mockito.when(
			objectField.getListTypeDefinitionId()
		).thenReturn(
			listTypeDefinitionId
		);

		_setUpListTypeEntry(listTypeDefinitionId, key, "Label");

		Assert.assertEquals(
			"Label",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, key));
		Assert.assertEquals(
			"Label",
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null,
				HashMapBuilder.<String, Object>put(
					"key", key
				).build()));

		String unknownKey = RandomTestUtil.randomString();

		Assert.assertEquals(
			unknownKey,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, objectField, null, unknownKey));
	}

	private void _testToDisplayValueWithRelationshipObjectField()
		throws Exception {

		long objectDefinitionId = RandomTestUtil.randomLong();
		long primaryKey = RandomTestUtil.randomLong();
		String title = RandomTestUtil.randomString();

		Mockito.when(
			_objectEntryLocalService.getTitleValue(
				objectDefinitionId, primaryKey)
		).thenReturn(
			title
		);

		Assert.assertEquals(
			title,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID, _mockRelationshipObjectField(objectDefinitionId),
				null, primaryKey));
	}

	private void _testToDisplayValueWithRichTextObjectField() {
		String richText = "<p>Hello <b>World</b></p>";

		Assert.assertEquals(
			richText,
			_objectEntryVersionFieldValueResolver.toDisplayValue(
				_LANGUAGE_ID,
				_mockObjectField(ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT),
				null, richText));
	}

	private static final String _DATE_VALUE = "2026-09-15T00:00:00.000Z";

	private static final String _LANGUAGE_ID = "en_US";

	private final DLAppLocalService _dlAppLocalService = Mockito.mock(
		DLAppLocalService.class);
	private final DLFileEntryLocalService _dlFileEntryLocalService =
		Mockito.mock(DLFileEntryLocalService.class);
	private final DLURLHelper _dlURLHelper = Mockito.mock(DLURLHelper.class);
	private final Language _language = Mockito.mock(Language.class);
	private final ListTypeEntryLocalService _listTypeEntryLocalService =
		Mockito.mock(ListTypeEntryLocalService.class);
	private final ObjectEntryLocalService _objectEntryLocalService =
		Mockito.mock(ObjectEntryLocalService.class);
	private ObjectEntryVersionFieldValueResolver
		_objectEntryVersionFieldValueResolver;
	private final ObjectEntryVersionService _objectEntryVersionService =
		Mockito.mock(ObjectEntryVersionService.class);
	private final ObjectRelationshipLocalService
		_objectRelationshipLocalService = Mockito.mock(
			ObjectRelationshipLocalService.class);

}