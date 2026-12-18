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
import {
	DefaultSection,
	OWN_PERMISSIONS,
	PermissionsSection,
	PermissionsSource,
} from './PermissionsPageConfig';
import PermissionsSectionHeader from './PermissionsSectionHeader';
import getPermissionChanges from './getPermissionChanges';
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
	const [activeSectionKey, setActiveSectionKey] = useState(OWN_PERMISSIONS);
	const [failedSectionKeys, setFailedSectionKeys] = useState<string[]>([]);
	const [saving, setSaving] = useState(false);

	const [draftPermissions, setDraftPermissions] = useState<
		Record<string, RoleSelectedActions>
	>({});
	const [persistedPermissions, setPersistedPermissions] = useState<
		Record<string, RoleSelectedActions>
	>({});

	const requestedSectionKeysRef = useRef<Set<string>>(new Set());

	const {sections} = useMemo(() => {
		return getPermissionsPageConfig({
			actions,
			classExternalReferenceCode,
			className,
			classPK,
			defaultSections,
		});
	}, [
		actions,
		classExternalReferenceCode,
		className,
		classPK,
		defaultSections,
	]);

	const activeSection =
		sections.find((section) => section.key === activeSectionKey) ||
		sections[0];

	const changedSections = sections.filter(({key}) => {
		return (
			draftPermissions[key] &&
			getPermissionChanges(
				persistedPermissions[key],
				draftPermissions[key]
			).length
		);
	});

	useEffect(() => {
		const {key, source} = activeSection;

		if (!source || requestedSectionKeysRef.current.has(key)) {
			return;
		}

		requestedSectionKeysRef.current.add(key);

		setFailedSectionKeys((previousFailedSectionKeys) => {
			return previousFailedSectionKeys.filter(
				(failedSectionKey) => failedSectionKey !== key
			);
		});

		source
			.load()
			.then((sourcePermissions) => {
				const sectionPermissions = sourcePermissions[key] || {};

				setPersistedPermissions((previousPersistedPermissions) => ({
					...previousPersistedPermissions,
					[key]: sectionPermissions,
				}));
				setDraftPermissions((previousDraftPermissions) => ({
					...previousDraftPermissions,
					[key]: sectionPermissions,
				}));
			})
			.catch((error: Error) => {
				requestedSectionKeysRef.current.delete(key);

				openToast({message: escapeHTML(error.message), type: 'danger'});

				setFailedSectionKeys((previousFailedSectionKeys) => [
					...previousFailedSectionKeys,
					key,
				]);
			});
	}, [activeSection]);

	const save = async () => {
		setSaving(true);

		const sourceSections = new Map<
			PermissionsSource,
			PermissionsSection[]
		>();

		for (const section of changedSections) {
			const {source} = section;

			if (source) {
				sourceSections.set(source, [
					...(sourceSections.get(source) || []),
					section,
				]);
			}
		}

		const failedSources: PermissionsSource[] = [];

		await Promise.all(
			Array.from(
				sourceSections,
				async ([source, sourceChangedSections]) => {
					try {
						await source.save(
							Object.fromEntries(
								sourceChangedSections.map(({key}) => [
									key,
									draftPermissions[key],
								])
							)
						);
					}
					catch {
						failedSources.push(source);

						return;
					}

					const sourcePermissions = await source.load();

					setPersistedPermissions((previousPersistedPermissions) => ({
						...previousPersistedPermissions,
						...Object.fromEntries(
							sourceChangedSections.map(({key}) => [
								key,
								sourcePermissions[key],
							])
						),
					}));
				}
			)
		);

		if (failedSources.length) {
			for (const {errorMessage} of failedSources) {
				openToast({message: errorMessage, type: 'danger'});
			}
		}
		else {
			openToast({
				message: Liferay.Language.get(
					'permissions-were-saved.-new-items-created-inside-will-use-the-updated-defaults'
				),
				type: 'success',
			});
		}

		setSaving(false);
	};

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

				<Toolbar.Item>
					<ClayButton
						disabled={!changedSections.length || saving}
						displayType="primary"
						onClick={save}
						size="sm"
					>
						{Liferay.Language.get('save')}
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
									onChange={(sectionDraftPermissions) => {
										setDraftPermissions(
											(previousDraftPermissions) => ({
												...previousDraftPermissions,
												[activeSection.key]:
													sectionDraftPermissions,
											})
										);
									}}
									roles={roles}
									section={activeSection}
									values={draftPermissions[activeSection.key]}
								/>
							)}
						</ClayLayout.ContainerFluid>
					</ClayLayout.Col>

					{!!changedSections.length && (
						<aside className="cms-permissions-aside">
							<p>{Liferay.Language.get('unsaved-changes')}</p>
						</aside>
					)}
				</ClayLayout.Row>
			</ClayLayout.ContainerFluid>
		</>
	);
}
