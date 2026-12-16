/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayForm, {ClayInput} from '@clayui/form';
import {openToast} from 'frontend-js-components-web';
import {escapeHTML} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import useRequest from '../hooks/useRequest';
import LaunchService from '../services/LaunchService';

interface Props {
	launchSetId: number;
	portletNamespace: string;
}

export default function LaunchDetailsForm({
	launchSetId,
	portletNamespace,
}: Props) {
	const [description, setDescription] = useState('');
	const [name, setName] = useState('');

	const {
		data: launch,
		error: loadError,
		loading,
	} = useRequest(LaunchService.getLaunch, launchSetId);

	useEffect(() => {
		if (launch) {
			setDescription(launch.description ?? '');
			setName(launch.name);
		}
	}, [launch]);

	useEffect(() => {
		if (loadError) {
			openToast({
				message: escapeHTML(loadError),
				type: 'danger',
			});
		}
	}, [loadError]);

	async function handleSubmit(event: React.FormEvent) {
		event.preventDefault();

		const {error} = await LaunchService.patchLaunch({
			description,
			id: launchSetId,
			name,
		});

		if (error) {
			openToast({
				message: escapeHTML(error),
				type: 'danger',
			});

			return;
		}

		openToast({
			message: Liferay.Language.get('the-launch-was-saved-successfully'),
			type: 'success',
		});

		const url = new URL(window.location.href);

		url.searchParams.set(`${portletNamespace}launchSetName`, name);

		window.location.href = url.toString();
	}

	if (loading) {
		return <div>{Liferay.Language.get('loading')}</div>;
	}

	return (
		<ClayForm className="sheet" onSubmit={handleSubmit}>
			<ClayForm.Group>
				<label htmlFor="launchName">
					{Liferay.Language.get('name')}

					<span className="reference-mark text-warning">*</span>
				</label>

				<ClayInput
					id="launchName"
					onChange={(event) => setName(event.target.value)}
					required
					type="text"
					value={name}
				/>
			</ClayForm.Group>

			<ClayForm.Group>
				<label htmlFor="launchDescription">
					{Liferay.Language.get('description')}
				</label>

				<ClayInput
					component="textarea"
					id="launchDescription"
					onChange={(event) => setDescription(event.target.value)}
					value={description}
				/>
			</ClayForm.Group>

			<ClayButton disabled={!name} type="submit">
				{Liferay.Language.get('save')}
			</ClayButton>
		</ClayForm>
	);
}
