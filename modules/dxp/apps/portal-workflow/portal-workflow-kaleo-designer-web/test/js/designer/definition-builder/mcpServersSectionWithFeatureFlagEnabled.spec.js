/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

describe('MCP servers section with the feature flag enabled', () => {
	let contents;

	beforeAll(() => {
		Liferay.FeatureFlags['LPD-62272'] = true;
		Liferay.FeatureFlags['LPD-65213'] = true;
		Liferay.PropsValues = {
			...Liferay.PropsValues,
			ENTERPRISE_PRODUCT_AI_HUB_ENABLED: true,
		};

		contents =
			require('../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/sidebar/Sidebar').contents;
	});

	afterAll(() => {
		Liferay.FeatureFlags['LPD-62272'] = false;
		Liferay.FeatureFlags['LPD-65213'] = false;

		delete Liferay.PropsValues.ENTERPRISE_PRODUCT_AI_HUB_ENABLED;
	});

	it('offers the MCP servers in the AI Decision node', () => {
		expect(contents['ai-decision'].sections).toContain('mcpServers');
	});

	it('offers the MCP servers in the LLM node', () => {
		expect(contents['llm'].sections).toContain('mcpServers');
	});
});
