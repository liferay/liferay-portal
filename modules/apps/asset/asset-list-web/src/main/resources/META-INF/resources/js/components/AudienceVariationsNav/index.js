/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import {ClayDropDownWithItems} from '@clayui/drop-down';
import ClayEmptyState from '@clayui/empty-state';
import {useModal} from '@clayui/modal';
import {ClayTooltipProvider} from '@clayui/tooltip';
import {sub} from 'frontend-js-web';
import PropTypes from 'prop-types';
import React, {useEffect} from 'react';

import AddAudienceVariationModal from './AddAudienceVariationModal';
import HiddenVariationsModal from './HiddenVariationsModal';
import ManageDeprecatedVariationsModal from './ManageDeprecatedVariationsModal';
import SortableList from './SortableList';

const AudienceVariationsNav = ({
	addAssetListEntryAudienceEntryRelURL,
	assetListEntryId,
	assetListEntryValid,
	audiences,
	copyAssetListEntrySegmentsEntryRelURL,
	createAudienceURL,
	defaultVariation,
	deprecatedVariations,
	getAvailableAudiencesURL,
	portletNamespace,
	updateAssetListEntryAudienceEntryRelPrioritiesURL,
	variations,
}) => {
	const hasDeprecatedVariations = !!deprecatedVariations.length;

	const showAddVariationButton =
		assetListEntryValid && (!!audiences.length || hasDeprecatedVariations);

	const addVariationModal = useModal();

	const hiddenVariationsModal = useModal();

	const manageDeprecatedVariationsModal = useModal();

	const {onOpenChange: onHiddenVariationsModalOpenChange} =
		hiddenVariationsModal;

	useEffect(() => {
		if (!hasDeprecatedVariations || !audiences.length) {
			return;
		}

		const handleVisibility = async () => {
			const shown = await Liferay.Util.Session.get(
				`${portletNamespace}hasHiddenVariationsModalBeenShown_${assetListEntryId}`
			);

			if (shown === 'true') {
				return;
			}

			onHiddenVariationsModalOpenChange(true);

			Liferay.Util.Session.set(
				`${portletNamespace}hasHiddenVariationsModalBeenShown_${assetListEntryId}`,
				'true'
			);
		};

		handleVisibility();
	}, [
		assetListEntryId,
		audiences.length,
		hasDeprecatedVariations,
		onHiddenVariationsModalOpenChange,
		portletNamespace,
	]);

	const handleAddVariation = () => addVariationModal.onOpenChange(true);

	const handleManageDeprecatedVariations = () =>
		manageDeprecatedVariationsModal.onOpenChange(true);

	const getAddVariationButton = (trigger) => {
		if (!hasDeprecatedVariations) {
			return React.cloneElement(trigger, {onClick: handleAddVariation});
		}

		return (
			<ClayDropDownWithItems
				items={[
					{
						disabled: !audiences.length,
						label: sub(
							Liferay.Language.get('new-x'),
							Liferay.Language.get('personalized-variation')
						),
						onClick: handleAddVariation,
					},
					{
						label: Liferay.Language.get(
							'manage-deprecated-personalized-variations'
						),
						onClick: handleManageDeprecatedVariations,
					},
				]}
				trigger={trigger}
			/>
		);
	};

	return (
		<>
			{addVariationModal.open && (
				<AddAudienceVariationModal
					addAssetListEntryAudienceEntryRelURL={
						addAssetListEntryAudienceEntryRelURL
					}
					audiences={audiences}
					observer={addVariationModal.observer}
					onClose={() => addVariationModal.onOpenChange(false)}
					portletNamespace={portletNamespace}
				/>
			)}

			{hiddenVariationsModal.open && (
				<HiddenVariationsModal
					observer={hiddenVariationsModal.observer}
					onAssignAudiences={() => {
						hiddenVariationsModal.onOpenChange(false);

						handleManageDeprecatedVariations();
					}}
					onClose={() => hiddenVariationsModal.onOpenChange(false)}
				/>
			)}

			{manageDeprecatedVariationsModal.open && (
				<ManageDeprecatedVariationsModal
					audiences={audiences}
					copyAssetListEntrySegmentsEntryRelURL={
						copyAssetListEntrySegmentsEntryRelURL
					}
					createAudienceURL={createAudienceURL}
					deprecatedVariations={deprecatedVariations}
					getAvailableAudiencesURL={getAvailableAudiencesURL}
					observer={manageDeprecatedVariationsModal.observer}
					onClose={() =>
						manageDeprecatedVariationsModal.onOpenChange(false)
					}
					portletNamespace={portletNamespace}
				/>
			)}

			<div className="align-items-center d-flex justify-content-between mb-3">
				<p className="font-weight-semi-bold h5 mb-0 text-uppercase">
					{Liferay.Language.get('personalized-variations')}
				</p>

				{showAddVariationButton && (
					<ClayTooltipProvider>
						{getAddVariationButton(
							<ClayButtonWithIcon
								aria-label={Liferay.Language.get(
									'create-variation'
								)}
								data-tooltip-align="top"
								displayType="unstyled"
								size="sm"
								symbol="plus"
								title={Liferay.Language.get('create-variation')}
							/>
						)}
					</ClayTooltipProvider>
				)}
			</div>

			{variations.length ? (
				<>
					<p className="mb-3 small text-secondary">
						{Liferay.Language.get(
							'create-personalized-variations-of-the-collections-for-different-audiences'
						)}
					</p>

					<SortableList
						defaultItem={defaultVariation}
						items={variations}
						namespace={portletNamespace}
						savePriorityURL={
							updateAssetListEntryAudienceEntryRelPrioritiesURL
						}
					/>
				</>
			) : (
				<ClayEmptyState
					description={Liferay.Language.get(
						'no-personalized-variations-were-found-please-create-a-personalized-variation-by-selecting-an-audience'
					)}
					title={Liferay.Language.get(
						'no-personalized-variations-yet'
					)}
				>
					{showAddVariationButton &&
						getAddVariationButton(
							<ClayButton displayType="primary" size="sm">
								{Liferay.Language.get(
									'add-personalized-variation'
								)}
							</ClayButton>
						)}
				</ClayEmptyState>
			)}
		</>
	);
};

AudienceVariationsNav.propTypes = {
	addAssetListEntryAudienceEntryRelURL: PropTypes.string.isRequired,
	assetListEntryId: PropTypes.number.isRequired,
	assetListEntryValid: PropTypes.bool.isRequired,
	audiences: PropTypes.array.isRequired,
	copyAssetListEntrySegmentsEntryRelURL: PropTypes.string.isRequired,
	createAudienceURL: PropTypes.string.isRequired,
	defaultVariation: PropTypes.object.isRequired,
	deprecatedVariations: PropTypes.array.isRequired,
	getAvailableAudiencesURL: PropTypes.string.isRequired,
	updateAssetListEntryAudienceEntryRelPrioritiesURL:
		PropTypes.string.isRequired,
	variations: PropTypes.array.isRequired,
};

export default AudienceVariationsNav;
