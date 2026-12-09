/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import {Option, Picker} from '@clayui/core';
import ClayForm from '@clayui/form';
import ClayIcon from '@clayui/icon';
import ClayLink from '@clayui/link';
import ClayModal from '@clayui/modal';
import {useId} from 'frontend-js-components-web';
import {cancelDebounce, debounce, fetch} from 'frontend-js-web';
import PropTypes from 'prop-types';
import React, {useEffect, useState} from 'react';

const ManageDeprecatedVariationsModal = ({
	audiences,
	copyAssetListEntrySegmentsEntryRelURL,
	createAudienceURL,
	deprecatedVariations,
	getAvailableAudiencesURL,
	observer,
	onClose,
	portletNamespace,
}) => {
	const [audienceEntryERC, setAudienceEntryERC] = useState(null);
	const [availableAudiences, setAvailableAudiences] = useState(audiences);
	const [segmentsEntryId, setSegmentsEntryId] = useState(null);

	const audiencePickerId = useId();
	const deprecatedVariationPickerId = useId();

	useEffect(() => {
		const loadAvailableAudiences = () =>
			fetch(getAvailableAudiencesURL)
				.then((response) => response.json())
				.then((nextAvailableAudiences) => {
					setAvailableAudiences(nextAvailableAudiences);

					setAudienceEntryERC((currentAudienceEntryERC) =>
						nextAvailableAudiences.some(
							(audience) =>
								audience.value === currentAudienceEntryERC
						)
							? currentAudienceEntryERC
							: null
					);
				});

		const debouncedLoadAvailableAudiences = debounce(
			loadAvailableAudiences,
			100
		);

		const handleVisibilityChange = () => {
			if (document.visibilityState === 'visible') {
				debouncedLoadAvailableAudiences();
			}
		};

		loadAvailableAudiences();

		document.addEventListener('visibilitychange', handleVisibilityChange);
		window.addEventListener('focus', debouncedLoadAvailableAudiences);

		return () => {
			cancelDebounce(debouncedLoadAvailableAudiences);

			document.removeEventListener(
				'visibilitychange',
				handleVisibilityChange
			);
			window.removeEventListener(
				'focus',
				debouncedLoadAvailableAudiences
			);
		};
	}, [getAvailableAudiencesURL]);

	return (
		<ClayModal center observer={observer} size="md">
			<ClayModal.Header>
				{Liferay.Language.get('manage-hidden-variations')}
			</ClayModal.Header>

			<form action={copyAssetListEntrySegmentsEntryRelURL} method="post">
				<ClayModal.Body>
					<p>
						{Liferay.Language.get(
							'create-a-copy-of-a-personalized-variation-that-uses-a-segment,-with-an-audience-instead.-the-original-personalized-variation-and-its-segment-stay-as-they-are'
						)}
					</p>

					<ClayForm.Group>
						<label htmlFor={deprecatedVariationPickerId}>
							{Liferay.Language.get(
								'deprecated-personalized-variation'
							)}
						</label>

						<Picker
							id={deprecatedVariationPickerId}
							items={deprecatedVariations}
							onSelectionChange={setSegmentsEntryId}
							placeholder={Liferay.Language.get(
								'select-an-option'
							)}
							selectedKey={segmentsEntryId}
						>
							{(deprecatedVariation) => (
								<Option
									key={deprecatedVariation.value}
									textValue={deprecatedVariation.label}
								>
									{deprecatedVariation.label}
								</Option>
							)}
						</Picker>
					</ClayForm.Group>

					<p>
						{Liferay.Language.get(
							'select-the-audience-the-new-variation-will-use'
						)}
					</p>

					<ClayForm.Group className="mb-0">
						<label htmlFor={audiencePickerId}>
							{Liferay.Language.get('audience')}
						</label>

						<div className="d-flex">
							<div className="flex-grow-1 mr-2">
								<Picker
									disabled={!availableAudiences.length}
									id={audiencePickerId}
									items={availableAudiences}
									onSelectionChange={setAudienceEntryERC}
									placeholder={Liferay.Language.get(
										'select-an-option'
									)}
									selectedKey={audienceEntryERC}
								>
									{(audience) => (
										<Option
											key={audience.value}
											textValue={audience.label}
										>
											{audience.label}
										</Option>
									)}
								</Picker>
							</div>

							<ClayLink
								button
								className="flex-shrink-0"
								displayType="secondary"
								href={createAudienceURL}
								target="_blank"
							>
								<span className="inline-item inline-item-before">
									<ClayIcon symbol="shortcut" />
								</span>

								{Liferay.Language.get('new-audience')}
							</ClayLink>
						</div>
					</ClayForm.Group>

					<input
						name={`${portletNamespace}audienceEntryERC`}
						type="hidden"
						value={audienceEntryERC ?? ''}
					/>

					<input
						name={`${portletNamespace}segmentsEntryId`}
						type="hidden"
						value={segmentsEntryId ?? ''}
					/>
				</ClayModal.Body>

				<ClayModal.Footer
					last={
						<ClayButton.Group spaced>
							<ClayButton
								displayType="secondary"
								onClick={onClose}
							>
								{Liferay.Language.get('cancel')}
							</ClayButton>

							<ClayButton
								disabled={!audienceEntryERC || !segmentsEntryId}
								type="submit"
							>
								{Liferay.Language.get(
									'create-personalized-variation'
								)}
							</ClayButton>
						</ClayButton.Group>
					}
				/>
			</form>
		</ClayModal>
	);
};

const optionsPropType = PropTypes.arrayOf(
	PropTypes.shape({
		label: PropTypes.string.isRequired,
		value: PropTypes.string.isRequired,
	})
);

ManageDeprecatedVariationsModal.propTypes = {
	audiences: optionsPropType.isRequired,
	copyAssetListEntrySegmentsEntryRelURL: PropTypes.string.isRequired,
	createAudienceURL: PropTypes.string.isRequired,
	deprecatedVariations: optionsPropType.isRequired,
	getAvailableAudiencesURL: PropTypes.string.isRequired,
	observer: PropTypes.object.isRequired,
	onClose: PropTypes.func.isRequired,
	portletNamespace: PropTypes.string.isRequired,
};

export default ManageDeprecatedVariationsModal;
