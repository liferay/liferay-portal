/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.translation.exporter.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializer;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeRequest;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeResponse;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFieldValuesProvider;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.petra.io.StreamUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.translation.exporter.TranslationInfoItemFieldValuesExporter;
import com.liferay.translation.exporter.TranslationInfoItemFieldValuesExporterRegistry;
import com.liferay.translation.importer.TranslationInfoItemFieldValuesImporter;
import com.liferay.translation.test.util.TranslationTestUtil;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alejandro Tardín
 */
@RunWith(Arquillian.class)
public class XLIFF12TranslationInfoItemFieldValuesExporterTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_xliffTranslationInfoItemFieldValuesExporter =
			_translationInfoItemFieldValuesExporterRegistry.
				getTranslationInfoItemFieldValuesExporter(
					"application/x-xliff+xml");
	}

	@Test
	public void testExportProtectsHTMLFieldWithInlineCodes() throws Exception {
		TranslationTestUtil.withHTMLInlineCodeProtectionEnabled(
			() -> {
				InfoItemFieldValuesProvider<JournalArticle>
					infoItemFieldValuesProvider =
						(InfoItemFieldValuesProvider<JournalArticle>)
							_infoItemServiceRegistry.getFirstInfoItemService(
								InfoItemFieldValuesProvider.class,
								JournalArticle.class.getName());

				JournalArticle journalArticle =
					TranslationTestUtil.getJournalArticleWithRichHTML(
						_group, _ddmFormDeserializer);

				String xliff = StreamUtil.toString(
					_xliffTranslationInfoItemFieldValuesExporter.
						exportInfoItemFieldValues(
							infoItemFieldValuesProvider.getInfoItemFieldValues(
								journalArticle),
							LocaleUtil.getDefault(),
							LocaleUtil.fromLanguageId("es_ES")));

				Assert.assertEquals(
					TranslationTestUtil.toFormattedString(
						StringUtil.replace(
							TranslationTestUtil.readFileToString(
								"test-journal-article-rich-html-v12.xlf"),
							"[$JOURNAL_ARTICLE_ID$]",
							String.valueOf(
								journalArticle.getResourcePrimKey()))),
					TranslationTestUtil.toFormattedString(xliff));
				Assert.assertTrue(
					xliff,
					xliff.contains(
						"<ept id=\"2\">&lt;/b&gt;</ept> <ph " +
							"id=\"3\">&amp;amp;</ph> more"));
			});
	}

	@Test
	public void testExportProtectsRepeatableHTMLFieldWithInlineCodes()
		throws Exception {

		TranslationTestUtil.withHTMLInlineCodeProtectionEnabled(
			() -> {
				InfoItemFieldValuesProvider<JournalArticle>
					infoItemFieldValuesProvider =
						(InfoItemFieldValuesProvider<JournalArticle>)
							_infoItemServiceRegistry.getFirstInfoItemService(
								InfoItemFieldValuesProvider.class,
								JournalArticle.class.getName());

				JournalArticle journalArticle =
					_getJournalArticleWithRepeatableHTMLField();

				String xliff = StreamUtil.toString(
					_xliffTranslationInfoItemFieldValuesExporter.
						exportInfoItemFieldValues(
							infoItemFieldValuesProvider.getInfoItemFieldValues(
								journalArticle),
							LocaleUtil.getDefault(),
							LocaleUtil.fromLanguageId("es_ES")));

				Assert.assertEquals(
					TranslationTestUtil.toFormattedString(
						StringUtil.replace(
							TranslationTestUtil.readFileToString(
								"test-journal-article-repeatable-html-inline-" +
									"codes-v12.xlf"),
							"[$JOURNAL_ARTICLE_ID$]",
							String.valueOf(
								journalArticle.getResourcePrimKey()))),
					TranslationTestUtil.toFormattedString(xliff));
				Assert.assertTrue(
					xliff,
					xliff.contains(
						" one</mrk><mrk mid=\"1\" mtype=\"seg\">beta <bpt " +
							"id=\"2\">"));
			});
	}

	@Test
	public void testExportReturnsCDATAForRichHTMLField() throws Exception {
		InfoItemFieldValuesProvider<JournalArticle>
			infoItemFieldValuesProvider =
				(InfoItemFieldValuesProvider<JournalArticle>)
					_infoItemServiceRegistry.getFirstInfoItemService(
						InfoItemFieldValuesProvider.class,
						JournalArticle.class.getName());

		JournalArticle journalArticle =
			TranslationTestUtil.getJournalArticleWithRichHTML(
				_group, _ddmFormDeserializer);

		Assert.assertEquals(
			TranslationTestUtil.toFormattedString(
				StringUtil.replace(
					TranslationTestUtil.readFileToString(
						"test-journal-article-rich-html-cdata-v12.xlf"),
					"[$JOURNAL_ARTICLE_ID$]",
					String.valueOf(journalArticle.getResourcePrimKey()))),
			TranslationTestUtil.toFormattedString(
				StreamUtil.toString(
					_xliffTranslationInfoItemFieldValuesExporter.
						exportInfoItemFieldValues(
							infoItemFieldValuesProvider.getInfoItemFieldValues(
								journalArticle),
							LocaleUtil.getDefault(),
							LocaleUtil.fromLanguageId("es_ES")))));
	}

	@Test
	public void testExportReturnsEmptyTargetForUntranslatedField()
		throws Exception {

		InfoItemFieldValuesProvider<JournalArticle>
			infoItemFieldValuesProvider =
				(InfoItemFieldValuesProvider<JournalArticle>)
					_infoItemServiceRegistry.getFirstInfoItemService(
						InfoItemFieldValuesProvider.class,
						JournalArticle.class.getName());

		String xliff = StreamUtil.toString(
			_xliffTranslationInfoItemFieldValuesExporter.
				exportInfoItemFieldValues(
					infoItemFieldValuesProvider.getInfoItemFieldValues(
						TranslationTestUtil.getJournalArticle(
							_group, _ddmFormDeserializer)),
					LocaleUtil.getDefault(),
					LocaleUtil.fromLanguageId("es_ES")));

		Assert.assertTrue(
			xliff, xliff.contains("<![CDATA[Test Article]]></source>"));
		Assert.assertFalse(
			xliff, xliff.contains("<![CDATA[Test Article]]></target>"));
		Assert.assertTrue(
			xliff, xliff.contains("<target xml:lang=\"es-ES\"></target>"));
		Assert.assertTrue(
			xliff, xliff.contains("<![CDATA[Un poco de texto]]></target>"));
	}

	@Test
	public void testExportReturnsTheXLIFFRepresentationOfAJournalArticle()
		throws Exception {

		InfoItemFieldValuesProvider<JournalArticle>
			infoItemFieldValuesProvider =
				(InfoItemFieldValuesProvider<JournalArticle>)
					_infoItemServiceRegistry.getFirstInfoItemService(
						InfoItemFieldValuesProvider.class,
						JournalArticle.class.getName());

		JournalArticle journalArticle = TranslationTestUtil.getJournalArticle(
			_group, _ddmFormDeserializer);

		Assert.assertEquals(
			TranslationTestUtil.toFormattedString(
				StringUtil.replace(
					TranslationTestUtil.readFileToString(
						"test-journal-article-v12.xlf"),
					"[$JOURNAL_ARTICLE_ID$]",
					String.valueOf(journalArticle.getResourcePrimKey()))),
			TranslationTestUtil.toFormattedString(
				StreamUtil.toString(
					_xliffTranslationInfoItemFieldValuesExporter.
						exportInfoItemFieldValues(
							infoItemFieldValuesProvider.getInfoItemFieldValues(
								journalArticle),
							LocaleUtil.getDefault(),
							LocaleUtil.fromLanguageId("es_ES")))));
	}

	@Test
	public void testExportedInlineCodesSurviveImportRoundTrip()
		throws Exception {

		TranslationTestUtil.withHTMLInlineCodeProtectionEnabled(
			() -> {
				InfoItemFieldValuesProvider<JournalArticle>
					infoItemFieldValuesProvider =
						(InfoItemFieldValuesProvider<JournalArticle>)
							_infoItemServiceRegistry.getFirstInfoItemService(
								InfoItemFieldValuesProvider.class,
								JournalArticle.class.getName());

				JournalArticle journalArticle =
					TranslationTestUtil.getJournalArticleWithRichHTML(
						_group, _ddmFormDeserializer);

				InfoItemFieldValues infoItemFieldValues =
					_xliffTranslationInfoItemFieldValuesImporter.
						importInfoItemFieldValues(
							_group.getGroupId(),
							new InfoItemReference(
								JournalArticle.class.getName(),
								journalArticle.getResourcePrimKey()),
							_xliffTranslationInfoItemFieldValuesExporter.
								exportInfoItemFieldValues(
									infoItemFieldValuesProvider.
										getInfoItemFieldValues(journalArticle),
									LocaleUtil.getDefault(),
									LocaleUtil.fromLanguageId("es_ES")));

				InfoFieldValue<Object> infoFieldValue =
					infoItemFieldValues.getInfoFieldValue("HTML4acl");

				Assert.assertEquals(
					"<p class=\"intro\">Hola <b>mundo</b> &amp; mas</p><br/>" +
						"<img src=\"/images/logo.png\"><script>console.log(" +
							"\"protect\");</script><em>sin cerrar",
					infoFieldValue.getValue(LocaleUtil.SPAIN));
			});
	}

	private JournalArticle _getJournalArticleWithRepeatableHTMLField()
		throws Exception {

		DDMFormDeserializerDeserializeRequest.Builder builder =
			DDMFormDeserializerDeserializeRequest.Builder.newBuilder(
				TranslationTestUtil.readFileToString(
					"test-ddm-form-repeatable-html.json"));

		DDMFormDeserializerDeserializeResponse
			ddmFormDeserializerDeserializeResponse =
				_ddmFormDeserializer.deserialize(builder.build());

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(),
			ddmFormDeserializerDeserializeResponse.getDDMForm());

		return JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			TranslationTestUtil.readFileToString(
				"test-journal-content-repeatable-html-inline-codes.xml"),
			ddmStructure.getStructureKey(), null);
	}

	@Inject(filter = "ddm.form.deserializer.type=json")
	private DDMFormDeserializer _ddmFormDeserializer;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Inject
	private TranslationInfoItemFieldValuesExporterRegistry
		_translationInfoItemFieldValuesExporterRegistry;

	private TranslationInfoItemFieldValuesExporter
		_xliffTranslationInfoItemFieldValuesExporter;

	@Inject(filter = "content.type=application/xliff+xml")
	private TranslationInfoItemFieldValuesImporter
		_xliffTranslationInfoItemFieldValuesImporter;

}