/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayInput} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import classNames from 'classnames';
import {sub} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

export function isValidURL(value: string): boolean {
	try {
		const url = new URL(value.trim());

		return url.protocol === 'http:' || url.protocol === 'https:';
	}
	catch (error) {
		return false;
	}
}

export default function URLSelector({
	onURLChange,
	url,
}: {
	onURLChange: (url: string) => void;
	url: string;
}) {
	const [previewError, setPreviewError] = useState(false);

	const trimmed = url.trim();
	const isValid = isValidURL(trimmed);
	const isInvalid = !!trimmed && !isValid;

	useEffect(() => {
		setPreviewError(false);
	}, [url]);

	return (
		<div className={classNames('p-5', {'has-error': isInvalid})}>
			<label htmlFor="cmsItemSelectorURL">
				{Liferay.Language.get('external-image-url')}
			</label>

			<ClayInput
				id="cmsItemSelectorURL"
				onChange={(event) => onURLChange(event.target.value)}
				placeholder="https://example.com/photo.jpg"
				type="url"
				value={url}
			/>

			{isInvalid ? (
				<div className="form-feedback-group">
					<div className="form-feedback-item">
						<ClayIcon
							className="inline-item inline-item-before"
							symbol="times-circle-full"
						/>

						{sub(
							Liferay.Language.get(
								'enter-a-full-url-starting-with-x-or-x'
							),
							'http://',
							'https://'
						)}
					</div>
				</div>
			) : (
				<div className="form-feedback-group">
					<div className="form-text">
						{Liferay.Language.get(
							'direct-link-to-a-publicly-reachable-image'
						)}
					</div>
				</div>
			)}

			{isValid && (
				<div
					className="d-flex mt-4"
					style={{
						height: '240px',
					}}
				>
					{previewError ? (
						<span className="text-secondary">
							{Liferay.Language.get(
								'the-image-could-not-be-loaded'
							)}
						</span>
					) : (
						<img
							alt={Liferay.Language.get('external-image-url')}
							className="rounded"
							onError={() => setPreviewError(true)}
							src={trimmed}
							style={{maxHeight: '320px', maxWidth: '100%'}}
						/>
					)}
				</div>
			)}
		</div>
	);
}
