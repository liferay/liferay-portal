/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayForm, {ClaySelectWithOption} from '@clayui/form';
import React, {useEffect, useState} from 'react';

import BasePage from '../../components/BasePage';
import {fetchSDKConfiguration, updateSDKConfiguration} from '../../utils/api';
import {IGenericPageProps} from './DefaultPage';

const SDKVersionPage: React.FC<IGenericPageProps> = ({title}) => {
	const [sdkVersion, setSDKVersion] = useState('latest');
	const [sdkVersions, setSDKVersions] = useState<string[]>([]);

	useEffect(() => {
		fetchSDKConfiguration().then((response) => {
			if (!response.error) {
				setSDKVersion(response.selectedSDKVersion);
				setSDKVersions(response.availableSDKVersions);
			}
		});
	}, []);

	const onSave = async () => {
		const {ok} = await updateSDKConfiguration(sdkVersion);

		if (ok) {
			Liferay.Util.openToast({
				message: Liferay.Language.get(
					'analytics-sdk-version-has-been-saved'
				),
			});
		}
	};

	return (
		<BasePage
			description={Liferay.Language.get('analytics-sdk-version-help')}
			title={title}
		>
			<ClayForm.Group>
				<label htmlFor="sdkVersion">
					{Liferay.Language.get('analytics-sdk-version')}
				</label>

				<ClaySelectWithOption
					id="sdkVersion"
					onChange={({target}) => setSDKVersion(target.value)}
					options={[
						{
							label: Liferay.Language.get('latest'),
							value: 'latest',
						},
						...sdkVersions.map((version) => ({
							label: version,
							value: version,
						})),
					]}
					value={sdkVersion}
				/>
			</ClayForm.Group>

			<BasePage.Footer>
				<ClayButton onClick={onSave}>
					{Liferay.Language.get('save')}
				</ClayButton>
			</BasePage.Footer>
		</BasePage>
	);
};

export default SDKVersionPage;
