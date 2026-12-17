/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.Author;
import com.liferay.osb.faro.engine.client.model.FieldMapping;
import com.liferay.osb.faro.engine.client.model.IndividualSegment;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Eudaldo Alonso
 */
public class IndividualSegmentDisplayTest {

	@Test
	public void testAddCalculatedFieldMappings() {
		IndividualSegment individualSegment = new IndividualSegment();

		individualSegment.setAuthor(new Author());

		FieldMapping fieldMapping = new FieldMapping();

		fieldMapping.setContext("example");
		fieldMapping.setDisplayName("Example Intent Score");
		fieldMapping.setDisplayType("input-field");
		fieldMapping.setFieldName("example/intentScore");
		fieldMapping.setFieldType("Number");
		fieldMapping.setOwnerType("account");

		IndividualSegmentDisplay individualSegmentDisplay =
			new IndividualSegmentDisplay(individualSegment);

		individualSegmentDisplay.addCalculatedFieldMappings(
			List.of(fieldMapping));

		Map<String, Object> referencedObjects =
			ReflectionTestUtil.getFieldValue(
				individualSegmentDisplay, "_referencedObjects");

		Map<String, Map<String, Map<String, FieldMappingDisplay>>>
			fieldMappingDisplays =
				(Map<String, Map<String, Map<String, FieldMappingDisplay>>>)
					referencedObjects.get("fieldMappings");

		Map<String, Map<String, FieldMappingDisplay>>
			accountFieldMappingDisplays = fieldMappingDisplays.get("account");

		Map<String, FieldMappingDisplay> exampleFieldMappingDisplays =
			accountFieldMappingDisplays.get("example");

		FieldMappingDisplay fieldMappingDisplay = exampleFieldMappingDisplays.get(
			"intentScore");

		Assert.assertEquals(
			"example",
			ReflectionTestUtil.getFieldValue(fieldMappingDisplay, "_context"));
		Assert.assertEquals(
			"Example Intent Score",
			ReflectionTestUtil.getFieldValue(
				fieldMappingDisplay, "_displayName"));
		Assert.assertEquals("example/intentScore", fieldMappingDisplay.getId());
		Assert.assertEquals(
			"Number",
			ReflectionTestUtil.getFieldValue(fieldMappingDisplay, "_rawType"));
	}

	@Test
	public void testIndividualSegmentDisplay() {
		Map<String, CampaignDisplay> campaignDisplays = _getCampaignDisplays(
			HashMapBuilder.<String, Object>put(
				"field-mappings", Collections.emptyList()
			).build());

		Assert.assertTrue(campaignDisplays.isEmpty());

		campaignDisplays = _getCampaignDisplays(
			HashMapBuilder.<String, Object>put(
				"campaigns",
				List.of(
					Map.of("campaignName", "Alpha", "id", "C1"),
					Map.of("campaignName", "Bravo", "id", "C2"))
			).put(
				"field-mappings", Collections.emptyList()
			).build());

		CampaignDisplay campaignDisplay = campaignDisplays.get("C1");

		Assert.assertEquals(
			"Alpha",
			ReflectionTestUtil.getFieldValue(campaignDisplay, "_campaignName"));
		Assert.assertEquals(
			"C1", ReflectionTestUtil.getFieldValue(campaignDisplay, "_id"));

		campaignDisplay = campaignDisplays.get("C2");

		Assert.assertEquals(
			"Bravo",
			ReflectionTestUtil.getFieldValue(campaignDisplay, "_campaignName"));
		Assert.assertEquals(
			"C2", ReflectionTestUtil.getFieldValue(campaignDisplay, "_id"));

		Assert.assertEquals(
			campaignDisplays.toString(), 2, campaignDisplays.size());
	}

	private Map<String, CampaignDisplay> _getCampaignDisplays(
		Map<String, Object> referencedObjects) {

		IndividualSegment individualSegment = new IndividualSegment();

		individualSegment.setAuthor(new Author());
		individualSegment.setEmbeddedResources(
			Map.of("referenced-objects", referencedObjects));

		Map<String, Object> displayReferencedObjects =
			ReflectionTestUtil.getFieldValue(
				new IndividualSegmentDisplay(individualSegment),
				"_referencedObjects");

		return (Map<String, CampaignDisplay>)displayReferencedObjects.get(
			"campaigns");
	}

}