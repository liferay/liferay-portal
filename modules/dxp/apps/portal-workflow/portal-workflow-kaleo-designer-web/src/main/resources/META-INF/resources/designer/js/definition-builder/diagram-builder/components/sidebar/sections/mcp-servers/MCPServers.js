/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAlert from '@clayui/alert';
import ClayForm from '@clayui/form';
import ClayLink from '@clayui/link';
import ClayLoadingIndicator from '@clayui/loading-indicator';
import ClayMultiSelect from '@clayui/multi-select';
import {sub} from 'frontend-js-web';
import PropTypes from 'prop-types';
import React, {useContext, useEffect, useMemo, useRef, useState} from 'react';

import {DefinitionBuilderContext} from '../../../../../DefinitionBuilderContext';
import {defaultLanguageId} from '../../../../../constants';
import {retrieveMCPServers} from '../../../../../util/fetchUtil';
import {DiagramBuilderContext} from '../../../../DiagramBuilderContext';
import SidebarPanel from '../../SidebarPanel';
import HelpIcon from '../shared-components/HelpIcon';

const MCP_SERVER_TYPE = 'mcpServer';

function getSelectedExternalReferenceCodes(tools) {
	return [
		...new Set(
			tools
				.filter(
					(tool) =>
						tool?.type === MCP_SERVER_TYPE &&
						tool.externalReferenceCode
				)
				.map((tool) => tool.externalReferenceCode)
		),
	];
}

function updateTools(tools, externalReferenceCodes) {
	const keptTools = tools.filter(
		(tool) =>
			tool?.type !== MCP_SERVER_TYPE ||
			!tool.externalReferenceCode ||
			externalReferenceCodes.includes(tool.externalReferenceCode)
	);

	const keptExternalReferenceCodes =
		getSelectedExternalReferenceCodes(keptTools);

	return [
		...keptTools,
		...externalReferenceCodes
			.filter(
				(externalReferenceCode) =>
					!keptExternalReferenceCodes.includes(externalReferenceCode)
			)
			.map((externalReferenceCode) => ({
				externalReferenceCode,
				type: MCP_SERVER_TYPE,
			})),
	];
}

const MCPServers = () => {
	const {accountEntryId, mcpServersURL, selectedLanguageId} = useContext(
		DefinitionBuilderContext
	);
	const {selectedItem, setSelectedItem} = useContext(DiagramBuilderContext);

	const inputRef = useRef();

	const [error, setError] = useState(false);
	const [lookedUpExternalReferenceCodes, setLookedUpExternalReferenceCodes] =
		useState([]);
	const [mcpServers, setMCPServers] = useState(null);
	const [query, setQuery] = useState('');

	const hasAccountEntryId = Number(accountEntryId) > 0;

	const {tools = []} = selectedItem?.data ?? {};

	const missingExternalReferenceCodes = useMemo(
		() =>
			mcpServers && Array.isArray(tools)
				? getSelectedExternalReferenceCodes(tools).filter(
						(externalReferenceCode) =>
							!mcpServers.some(
								(mcpServer) =>
									mcpServer.externalReferenceCode ===
									externalReferenceCode
							)
					)
				: [],
		[mcpServers, tools]
	);

	const lookupExternalReferenceCodes = useMemo(
		() =>
			missingExternalReferenceCodes.filter(
				(externalReferenceCode) =>
					!lookedUpExternalReferenceCodes.includes(
						externalReferenceCode
					)
			),
		[lookedUpExternalReferenceCodes, missingExternalReferenceCodes]
	);

	useEffect(() => {
		let ignore = false;

		setError(false);
		setLookedUpExternalReferenceCodes([]);
		setMCPServers(null);
		setQuery('');

		if (!hasAccountEntryId) {
			return;
		}

		const makeFetch = async () => {
			const response = await retrieveMCPServers(Number(accountEntryId));

			const items = response.ok ? (await response.json()).items : null;

			if (ignore) {
				return;
			}

			if (items) {
				setMCPServers(items);
			}
			else {
				setError(true);
			}
		};

		makeFetch().catch(() => {
			if (!ignore) {
				setError(true);
			}
		});

		return () => {
			ignore = true;
		};
	}, [accountEntryId, hasAccountEntryId, selectedItem?.id]);

	useEffect(() => {
		if (!lookupExternalReferenceCodes.length) {
			return;
		}

		let ignore = false;

		const makeFetch = async () => {
			const response = await retrieveMCPServers(
				Number(accountEntryId),
				lookupExternalReferenceCodes
			);

			const items = response.ok ? (await response.json()).items : null;

			if (ignore) {
				return;
			}

			if (items) {
				setLookedUpExternalReferenceCodes((previous) => [
					...previous,
					...lookupExternalReferenceCodes,
				]);
				setMCPServers((previous) => [...previous, ...items]);
			}
			else {
				setError(true);
			}
		};

		makeFetch().catch(() => {
			if (!ignore) {
				setError(true);
			}
		});

		return () => {
			ignore = true;
		};
	}, [accountEntryId, lookupExternalReferenceCodes]);

	const renderContent = () => {
		if (!hasAccountEntryId) {
			return (
				<ClayAlert displayType="warning">
					{Liferay.Language.get(
						'unable-to-list-the-mcp-servers-because-the-account-of-this-workflow-is-unknown'
					)}
				</ClayAlert>
			);
		}

		if (!Array.isArray(tools)) {
			return (
				<ClayAlert displayType="warning">
					{sub(
						Liferay.Language.get(
							'tools-must-be-a-valid-json-array-in-the-x-node'
						),
						selectedItem.data?.label?.[
							selectedLanguageId || defaultLanguageId
						] || selectedItem.id
					)}
				</ClayAlert>
			);
		}

		if (error) {
			return (
				<ClayAlert displayType="danger">
					{Liferay.Language.get('an-unexpected-error-occurred')}
				</ClayAlert>
			);
		}

		if (!mcpServers || lookupExternalReferenceCodes.length) {
			return <ClayLoadingIndicator displayType="secondary" size="sm" />;
		}

		if (!mcpServers.length && !missingExternalReferenceCodes.length) {
			return (
				<div className="text-secondary">
					<p className="font-weight-semi-bold mb-1">
						{Liferay.Language.get('no-mcp-servers-yet')}
					</p>

					<p className="mb-1">
						{Liferay.Language.get(
							'connect-an-mcp-server-to-give-your-agents-access-to-external-tools-and-data-sources'
						)}
					</p>

					{mcpServersURL && (
						<ClayLink href={mcpServersURL} target="_blank">
							{Liferay.Language.get('mcp-servers')}
						</ClayLink>
					)}
				</div>
			);
		}

		const sourceItems = mcpServers.map((mcpServer) => ({
			label: mcpServer.active
				? mcpServer.title
				: sub(Liferay.Language.get('x-inactive'), mcpServer.title),
			value: mcpServer.externalReferenceCode,
		}));

		const selectedExternalReferenceCodes =
			getSelectedExternalReferenceCodes(tools);

		const setSelectedExternalReferenceCodes = (externalReferenceCodes) =>
			setSelectedItem({
				...selectedItem,
				data: {
					...selectedItem.data,
					tools: updateTools(tools, externalReferenceCodes),
				},
			});

		return (
			<>
				<ClayMultiSelect
					allowDuplicateValues={false}
					allowsCustomLabel={false}
					clearAllTitle={Liferay.Language.get('clear-all')}
					id="mcpServerName"
					items={selectedExternalReferenceCodes.map(
						(externalReferenceCode) =>
							sourceItems.find(
								(sourceItem) =>
									sourceItem.value === externalReferenceCode
							) ?? {
								label: sub(
									Liferay.Language.get('x-unavailable'),
									externalReferenceCode
								),
								value: externalReferenceCode,
							}
					)}
					onChange={setQuery}
					onItemsChange={(items) =>
						setSelectedExternalReferenceCodes(
							items.map((item) => item.value)
						)
					}
					placeholder={Liferay.Language.get('choose-an-option')}
					ref={inputRef}
					sourceItems={sourceItems}
					value={query}
				>
					{(item) => (
						<ClayMultiSelect.Item
							key={item.value}
							onClick={(event) => {
								event.preventDefault();

								setSelectedExternalReferenceCodes(
									selectedExternalReferenceCodes.includes(
										item.value
									)
										? selectedExternalReferenceCodes.filter(
												(externalReferenceCode) =>
													externalReferenceCode !==
													item.value
											)
										: [
												...selectedExternalReferenceCodes,
												item.value,
											]
								);

								setQuery('');

								inputRef.current?.focus();
							}}
							textValue={item.label}
						>
							{item.label}
						</ClayMultiSelect.Item>
					)}
				</ClayMultiSelect>

				{!!missingExternalReferenceCodes.length && (
					<ClayAlert className="mt-3" displayType="warning">
						{Liferay.Language.get(
							'some-selected-mcp-servers-are-unavailable-in-this-account-remove-them-or-add-them-to-this-account-again'
						)}
					</ClayAlert>
				)}
			</>
		);
	};

	return (
		<SidebarPanel panelTitle={Liferay.Language.get('mcp')}>
			<ClayForm.Group>
				<label htmlFor="mcpServerName">
					{Liferay.Language.get('mcp-server-name')}

					<HelpIcon
						className="ml-1"
						message={Liferay.Language.get(
							'select-the-mcp-servers-whose-tools-this-node-can-use'
						)}
					/>
				</label>

				{renderContent()}
			</ClayForm.Group>
		</SidebarPanel>
	);
};

MCPServers.propTypes = {
	setContentName: PropTypes.func.isRequired,
};

export default MCPServers;
