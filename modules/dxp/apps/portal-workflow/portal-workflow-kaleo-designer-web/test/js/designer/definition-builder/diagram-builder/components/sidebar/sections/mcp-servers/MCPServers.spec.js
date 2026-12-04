/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React, {useContext} from 'react';

import '@testing-library/jest-dom';

import {DiagramBuilderContext} from '../../../../../../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/DiagramBuilderContext';
import SidebarHeader from '../../../../../../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/sidebar/SidebarHeader';
import MCPServers from '../../../../../../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/sidebar/sections/mcp-servers/MCPServers';
import ToolsSummary from '../../../../../../../../../src/main/resources/META-INF/resources/designer/js/definition-builder/diagram-builder/components/sidebar/sections/tools/ToolsSummary';
import MockDefinitionBuilderContext from '../../../../../../../../mock/MockDefinitionBuilderContext';
import MockDiagramBuilderContext from '../../../../../../../../mock/MockDiagramBuilderContext';

const IMAGE_GENERATION_TOOL = {
	externalReferenceCode: 'L_IMAGE_GENERATION',
	type: 'tool',
};

const MCP_SERVERS = {
	items: [
		{active: true, externalReferenceCode: 'blogsERC', title: 'Blogs'},
		{
			active: false,
			externalReferenceCode: 'commerceERC',
			title: 'Commerce',
		},
		{active: true, externalReferenceCode: 'contentERC', title: 'Content'},
	],
};

const MCP_SERVERS_WITH_THE_SAME_TITLE = {
	items: [
		{active: true, externalReferenceCode: 'docsERC1', title: 'Docs'},
		{active: true, externalReferenceCode: 'docsERC2', title: 'Docs'},
	],
};

const MCP_SERVERS_URL = 'http://localhost:8080/web/ai-hub/mcp-servers';

const SUMMARIZE_NODE = {
	data: {label: {en_US: 'Summarize'}},
	id: 'summarizeNode',
	type: 'llm',
};

const TOOLS_PLACEHOLDER =
	'[{"externalReferenceCode":"L_LIFERAY_AI_HUB_MCP_SERVER","type":"mcpServer"}]';

const getOption = (name) => screen.getByRole('option', {name});

const getTools = () =>
	JSON.parse(screen.getByPlaceholderText(TOOLS_PLACEHOLDER).value || '[]');

const openMCPServers = () =>
	userEvent.click(screen.getByLabelText('mcp-server-name'));

function SelectNodeButton({node}) {
	const {setSelectedItem} = useContext(DiagramBuilderContext);

	return <button onClick={() => setSelectedItem(node)}>select-node</button>;
}

const renderMCPServers = ({
	accountEntryId = 41081,
	mcpServersURL = MCP_SERVERS_URL,
	tools,
} = {}) =>
	render(
		<MockDefinitionBuilderContext
			mockAccountEntryId={accountEntryId}
			mockMCPServersURL={mcpServersURL}
		>
			<MockDiagramBuilderContext
				mockSelectedNode={{
					data: {label: {en_US: 'Classify'}, tools},
					id: 'classifyNode',
					type: 'ai-decision',
				}}
			>
				<SidebarHeader contentName="ai-decision" title="ai-decision" />

				<MCPServers setContentName={() => {}} />

				<ToolsSummary setContentName={() => {}} />

				<SelectNodeButton node={SUMMARIZE_NODE} />
			</MockDiagramBuilderContext>
		</MockDefinitionBuilderContext>
	);

describe('MCPServers', () => {
	it('Adds the selected MCP server to the tools and keeps the other tools', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({tools: [IMAGE_GENERATION_TOOL]});

		await screen.findByLabelText('mcp-server-name');

		await openMCPServers();

		await userEvent.click(getOption('Content'));

		expect(
			screen.queryByPlaceholderText('choose-an-option')
		).not.toBeInTheDocument();
		expect(getTools()).toEqual([
			IMAGE_GENERATION_TOOL,
			{externalReferenceCode: 'contentERC', type: 'mcpServer'},
		]);
	});

	it('Adds the MCP server selected with the keyboard', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers();

		await screen.findByLabelText('mcp-server-name');

		await userEvent.tab();
		await userEvent.tab();
		await userEvent.tab();

		expect(screen.getByLabelText('mcp-server-name')).toHaveFocus();

		await userEvent.keyboard('Cont');
		await userEvent.keyboard('{ArrowDown}');
		await userEvent.keyboard('{Enter}');

		expect(getTools()).toEqual([
			{externalReferenceCode: 'contentERC', type: 'mcpServer'},
		]);
	});

	it('Asks to delete the node with the backspace key outside the MCP servers field', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers();

		await screen.findByLabelText('mcp-server-name');

		await userEvent.keyboard('{Backspace}');

		expect(
			await screen.findByText('delete-ai-decision-node')
		).toBeInTheDocument();
	});

	it('Clears the MCP servers and keeps the other tools', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({
			tools: [
				{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
				IMAGE_GENERATION_TOOL,
				{externalReferenceCode: 'contentERC', type: 'mcpServer'},
			],
		});

		await screen.findByLabelText('mcp-server-name');

		await userEvent.click(screen.getByRole('button', {name: 'clear-all'}));

		expect(getTools()).toEqual([IMAGE_GENERATION_TOOL]);
	});

	it('Clears the typed text and keeps every MCP server listed after one is selected', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers();

		await screen.findByLabelText('mcp-server-name');

		await userEvent.type(screen.getByLabelText('mcp-server-name'), 'Con');

		await userEvent.click(screen.getByRole('option'));

		expect(screen.getByLabelText('mcp-server-name')).toHaveFocus();
		expect(screen.getByLabelText('mcp-server-name')).toHaveValue('');
		expect(screen.getAllByRole('option')).toHaveLength(3);
		expect(getOption('Content')).toHaveAttribute('aria-selected', 'true');
	});

	it('Filters the MCP servers by the typed text', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers();

		await screen.findByLabelText('mcp-server-name');

		await userEvent.type(screen.getByLabelText('mcp-server-name'), 'blo');

		expect(screen.getByRole('option')).toHaveTextContent('Blogs');
	});

	it('Keeps the hand-typed tools and the repeated MCP server when another MCP server is selected', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		const tools = [
			'L_PLAIN_TOOL',
			null,
			{externalReferenceCode: 'contentERC'},
			{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
			{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
		];

		renderMCPServers({tools});

		await screen.findByLabelText('mcp-server-name');

		await openMCPServers();

		await userEvent.click(getOption('Content'));

		expect(getTools()).toEqual([
			...tools,
			{externalReferenceCode: 'contentERC', type: 'mcpServer'},
		]);
	});

	it('Keeps the node with the backspace and delete keys in the MCP servers field', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers();

		await screen.findByLabelText('mcp-server-name');

		await userEvent.type(
			screen.getByLabelText('mcp-server-name'),
			'ab{Backspace}{Delete}'
		);

		await expect(
			screen.findByText('delete-ai-decision-node')
		).rejects.toThrow();
		expect(screen.getByLabelText('mcp-server-name')).toHaveValue('a');
	});

	it('Lists a selected MCP server that is not in the first page of the account', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));
		fetch.mockResponseOnce(
			JSON.stringify({
				items: [
					{
						active: true,
						externalReferenceCode: "news'ERC",
						title: 'News',
					},
				],
			})
		);

		renderMCPServers({
			tools: [{externalReferenceCode: "news'ERC", type: 'mcpServer'}],
		});

		await screen.findByLabelText('mcp-server-name');

		expect(fetch).toHaveBeenLastCalledWith(
			expect.stringContaining(
				'+and+externalReferenceCode+in+%28%27news%27%27ERC%27%29'
			),
			expect.any(Object)
		);
		expect(
			screen.queryByText(
				'some-selected-mcp-servers-are-unavailable-in-this-account-remove-them-or-add-them-to-this-account-again'
			)
		).not.toBeInTheDocument();

		await openMCPServers();

		expect(getOption('News')).toHaveAttribute('aria-selected', 'true');
	});

	it('Lists the MCP servers of the account of the workflow when the empty field gets the focus', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers();

		await screen.findByLabelText('mcp-server-name');

		expect(fetch).toHaveBeenCalledWith(
			expect.stringContaining(
				'/o/ai-hub/mcp-servers?fields=active%2CexternalReferenceCode%2Ctitle&filter=r_accountToAIHubMCPServers_accountEntryId+eq+%2741081%27'
			),
			expect.any(Object)
		);
		expect(screen.getByLabelText('mcp-server-name')).toHaveAttribute(
			'placeholder',
			'choose-an-option'
		);
		expect(screen.queryByRole('option')).not.toBeInTheDocument();

		await openMCPServers();

		expect(getOption('Blogs')).not.toHaveAttribute('aria-selected');
		expect(getOption('Content')).not.toHaveAttribute('aria-selected');
		expect(getOption('x-inactive')).not.toHaveAttribute('aria-selected');
	});

	it('Removes the MCP server of a removed tag from the tools', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({
			tools: [
				{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
				IMAGE_GENERATION_TOOL,
			],
		});

		await screen.findByLabelText('mcp-server-name');

		await userEvent.click(
			screen.getByRole('button', {name: 'Remove Blogs'})
		);

		expect(getTools()).toEqual([IMAGE_GENERATION_TOOL]);
	});

	it('Removes the MCP server of the last tag with the backspace key', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({
			tools: [
				{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
				{externalReferenceCode: 'contentERC', type: 'mcpServer'},
			],
		});

		await screen.findByLabelText('mcp-server-name');

		await openMCPServers();

		await userEvent.keyboard('{Backspace}');
		await userEvent.keyboard('{Backspace}');

		await expect(
			screen.findByText('delete-ai-decision-node')
		).rejects.toThrow();
		expect(getTools()).toEqual([
			{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
		]);
	});

	it('Removes the selected MCP server again with the enter key', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({
			tools: [
				{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
				IMAGE_GENERATION_TOOL,
			],
		});

		await screen.findByLabelText('mcp-server-name');

		await openMCPServers();

		await userEvent.keyboard('{ArrowDown}');
		await userEvent.keyboard('{Enter}');

		expect(getTools()).toEqual([IMAGE_GENERATION_TOOL]);
	});

	it('Removes the selected MCP server clicked again in the list', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({
			tools: [
				{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
				IMAGE_GENERATION_TOOL,
				{externalReferenceCode: 'contentERC', type: 'mcpServer'},
			],
		});

		await screen.findByLabelText('mcp-server-name');

		await openMCPServers();

		expect(getOption('Blogs')).toHaveAttribute('aria-selected', 'true');

		await userEvent.click(getOption('Blogs'));

		expect(getTools()).toEqual([
			IMAGE_GENERATION_TOOL,
			{externalReferenceCode: 'contentERC', type: 'mcpServer'},
		]);
	});

	it('Removes only the MCP server of the removed tag when two MCP servers have the same title', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS_WITH_THE_SAME_TITLE));

		renderMCPServers({
			tools: [
				{externalReferenceCode: 'docsERC1', type: 'mcpServer'},
				{externalReferenceCode: 'docsERC2', type: 'mcpServer'},
			],
		});

		await screen.findByLabelText('mcp-server-name');

		await userEvent.click(
			screen.getAllByRole('button', {name: 'Remove Docs'})[1]
		);

		expect(getTools()).toEqual([
			{externalReferenceCode: 'docsERC1', type: 'mcpServer'},
		]);
	});

	it('Resets the typed text when another node is selected', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers();

		await screen.findByLabelText('mcp-server-name');

		await userEvent.type(screen.getByLabelText('mcp-server-name'), 'Blo');

		expect(
			screen.queryByRole('option', {name: 'Content'})
		).not.toBeInTheDocument();

		await userEvent.click(screen.getByText('select-node'));

		await screen.findByLabelText('mcp-server-name');

		expect(screen.getByLabelText('mcp-server-name')).toHaveValue('');

		await openMCPServers();

		expect(getOption('Blogs')).not.toHaveAttribute('aria-selected');
		expect(getOption('Content')).not.toHaveAttribute('aria-selected');
	});

	it('Retries the list when another node is selected after an error', async () => {
		fetch.mockResponseOnce(JSON.stringify({}), {status: 500});
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers();

		expect(
			await screen.findByText('an-unexpected-error-occurred')
		).toBeInTheDocument();

		await userEvent.click(screen.getByText('select-node'));

		await screen.findByLabelText('mcp-server-name');

		expect(
			screen.queryByText('an-unexpected-error-occurred')
		).not.toBeInTheDocument();
	});

	it('Shows a message instead of the MCP servers when the account is unknown', () => {
		renderMCPServers({accountEntryId: 0});

		expect(
			screen.getByText(
				'unable-to-list-the-mcp-servers-because-the-account-of-this-workflow-is-unknown'
			)
		).toBeInTheDocument();
		expect(fetch).not.toHaveBeenCalled();
	});

	it('Shows a message instead of the MCP servers when the tools are not a JSON array', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({tools: 'not JSON'});

		expect(
			await screen.findByText(
				'tools-must-be-a-valid-json-array-in-the-x-node'
			)
		).toBeInTheDocument();
		expect(
			screen.queryByLabelText('mcp-server-name')
		).not.toBeInTheDocument();
		expect(screen.getByPlaceholderText(TOOLS_PLACEHOLDER)).toHaveValue(
			'not JSON'
		);
	});

	it('Shows a message instead of the MCP servers when the tools are null', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({tools: null});

		expect(
			await screen.findByText(
				'tools-must-be-a-valid-json-array-in-the-x-node'
			)
		).toBeInTheDocument();
		expect(
			screen.queryByLabelText('mcp-server-name')
		).not.toBeInTheDocument();
	});

	it('Shows an error when the MCP servers cannot be listed', async () => {
		fetch.mockResponseOnce(JSON.stringify({}), {status: 500});

		renderMCPServers();

		expect(
			await screen.findByText('an-unexpected-error-occurred')
		).toBeInTheDocument();
	});

	it('Shows an MCP server entry without type as not selected', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({tools: [{externalReferenceCode: 'blogsERC'}]});

		await screen.findByLabelText('mcp-server-name');

		await openMCPServers();

		expect(getOption('Blogs')).not.toHaveAttribute('aria-selected');
	});

	it('Shows a selected MCP server once when the tools repeat it', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));

		renderMCPServers({
			tools: [
				{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
				{externalReferenceCode: 'blogsERC', type: 'mcpServer'},
			],
		});

		await screen.findByLabelText('mcp-server-name');

		expect(
			screen.getAllByRole('button', {name: 'Remove Blogs'})
		).toHaveLength(1);
	});

	it('Shows a selected MCP server the account does not list as unavailable', async () => {
		fetch.mockResponseOnce(JSON.stringify(MCP_SERVERS));
		fetch.mockResponseOnce(JSON.stringify({items: []}));

		renderMCPServers({
			tools: [{externalReferenceCode: 'deletedERC', type: 'mcpServer'}],
		});

		await screen.findByLabelText('mcp-server-name');

		expect(
			screen.getByText(
				'some-selected-mcp-servers-are-unavailable-in-this-account-remove-them-or-add-them-to-this-account-again'
			)
		).toBeInTheDocument();

		await userEvent.click(
			screen.getByRole('button', {name: 'Remove x-unavailable'})
		);

		expect(getTools()).toEqual([]);
	});

	it('Shows the empty state with a link to the MCP servers when the account has none', async () => {
		fetch.mockResponseOnce(JSON.stringify({items: []}));

		renderMCPServers();

		expect(
			await screen.findByText('no-mcp-servers-yet')
		).toBeInTheDocument();
		expect(screen.getByRole('link', {name: /mcp-servers/})).toHaveAttribute(
			'href',
			MCP_SERVERS_URL
		);
		expect(screen.getByRole('link', {name: /mcp-servers/})).toHaveAttribute(
			'target',
			'_blank'
		);
	});

	it('Shows the empty state without a link when the MCP servers URL is unknown', async () => {
		fetch.mockResponseOnce(JSON.stringify({items: []}));

		renderMCPServers({mcpServersURL: ''});

		expect(
			await screen.findByText('no-mcp-servers-yet')
		).toBeInTheDocument();
		expect(
			screen.queryByRole('link', {name: /mcp-servers/})
		).not.toBeInTheDocument();
	});
});
