/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayLayout from '@clayui/layout';
import {ClayVerticalNav} from '@clayui/nav';
import {openToast} from 'frontend-js-components-web';
import {escapeHTML, navigate} from 'frontend-js-web';
import React, {useEffect, useMemo, useRef, useState} from 'react';

import Toolbar from '../../common/components/Toolbar';
import {
	ActionsMap,
	Role,
	RoleSelectedActions,
} from '../default_permission/DefaultPermissionTypes';
import PermissionsMatrix from './PermissionsMatrix';
import {DefaultSection, OWN_PERMISSIONS} from './PermissionsPageConfig';
import PermissionsSectionHeader from './PermissionsSectionHeader';
import createDefaultPermissionsLoader from './createDefaultPermissionsLoader';
import getPermissionsPageConfig from './getPermissionsPageConfig';

import './Permissions.scss';

interface PermissionsProps {
	actions: ActionsMap;
	backURL: string;
	classExternalReferenceCode: string;
	className: string;
	classPK: number;
	defaultSections: DefaultSection[];
	roles: Role[];
}

export default function Permissions({
	actions,
	backURL,
	classExternalReferenceCode,
	className,
	classPK,
	defaultSections,
	roles,
}: PermissionsProps) {
	const [activeSectionKey, setActiveSectionKey] =
		useState<string>(OWN_PERMISSIONS);
	const [failedSectionKeys, setFailedSectionKeys] = useState<string[]>([]);
	const [values, setValues] = useState<Record<string, RoleSelectedActions>>(
		{}
	);

	const requestedSectionKeysRef = useRef<Set<string>>(new Set());

	const {sections} = useMemo(
		() =>
			getPermissionsPageConfig({
				actions,
				className,
				classPK,
				defaultSections,
				loadDefaultPermissions: createDefaultPermissionsLoader({
					classExternalReferenceCode,
					className,
				}),
			}),
		[
			actions,
			classExternalReferenceCode,
			className,
			classPK,
			defaultSections,
		]
	);

	const activeSection =
		sections.find((section) => section.key === activeSectionKey) ||
		sections[0];

	useEffect(() => {
		const {key} = activeSection;

		if (
			!activeSection.loadValues ||
			requestedSectionKeysRef.current.has(key)
		) {
			return;
		}

		requestedSectionKeysRef.current.add(key);

		setFailedSectionKeys((previousFailedSectionKeys) =>
			previousFailedSectionKeys.filter(
				(failedSectionKey) => failedSectionKey !== key
			)
		);

		activeSection
			.loadValues()
			.then((loadedValues) =>
				setValues((previousValues) => ({
					...previousValues,
					[key]: loadedValues,
				}))
			)
			.catch((error: Error) => {
				requestedSectionKeysRef.current.delete(key);

				openToast({message: escapeHTML(error.message), type: 'danger'});

				setFailedSectionKeys((previousFailedSectionKeys) => [
					...previousFailedSectionKeys,
					key,
				]);
			});
	}, [activeSection]);

	return (
		<>
			<Toolbar
				backURL={backURL}
				title={Liferay.Language.get('permissions')}
			>
				<Toolbar.Item>
					<ClayButton
						borderless
						displayType="secondary"
						onClick={() => navigate(backURL)}
						size="sm"
					>
						{Liferay.Language.get('cancel')}
					</ClayButton>
				</Toolbar.Item>
			</Toolbar>

			<ClayLayout.ContainerFluid size={false}>
				<ClayLayout.Row className="min-vh-100">
					{sections.length > 1 && (
						<ClayLayout.Col
							className="cms-sidebar-nav sidebar-layout"
							md="auto"
							sm={12}
						>
							<div className="px-md-2 py-3 py-md-4">
								<ClayVerticalNav
									items={sections.map((section) => ({
										active: activeSection === section,
										label: section.label,
										onClick: () => {
											setActiveSectionKey(section.key);
										},
									}))}
								/>
							</div>
						</ClayLayout.Col>
					)}

					<ClayLayout.Col className="col-md px-4 py-4" sm={12}>
						<ClayLayout.ContainerFluid size="xxl">
							<PermissionsSectionHeader
								description={activeSection.description}
								label={activeSection.label}
							/>

							{!failedSectionKeys.includes(activeSection.key) && (
								<PermissionsMatrix
									key={activeSection.key}
									onChange={(sectionValues) =>
										setValues((previousValues) => ({
											...previousValues,
											[activeSection.key]: sectionValues,
										}))
									}
									roles={roles}
									section={activeSection}
									values={values[activeSection.key]}
								/>
							)}
						</ClayLayout.ContainerFluid>
					</ClayLayout.Col>

					<aside className="cms-permissions-aside">
						<p>{Liferay.Language.get('unsaved-changes')}</p>
					</aside>
				</ClayLayout.Row>
			</ClayLayout.ContainerFluid>
		</>
	);
}
