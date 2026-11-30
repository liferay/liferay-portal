/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayModal from '@clayui/modal';
import {sub} from 'frontend-js-web';
import PropTypes from 'prop-types';
import React from 'react';

const HiddenVariationsModal = ({observer, onAssignAudiences, onClose}) => (
	<ClayModal center observer={observer} size="md" status="info">
		<ClayModal.Header>
			{Liferay.Language.get('hidden-variations')}
		</ClayModal.Header>

		<ClayModal.Body>
			<p>
				{Liferay.Language.get(
					'this-collection-has-personalized-variations-that-worked-with-segments.-segments-are-deprecated,-so-these-variations-are-hidden-and-do-not-work'
				)}
			</p>

			<p className="mb-0">
				{sub(
					Liferay.Language.get(
						'assign-them-one-of-the-available-audiences-or-create-a-new-one-so-they-work-again.-you-can-do-it-now,-or-later-from-x'
					),
					<strong key="path">
						{sub(
							Liferay.Language.get('new-x'),
							Liferay.Language.get('personalized-variation')
						)}

						{' > '}

						{Liferay.Language.get(
							'manage-deprecated-personalized-variations'
						)}
					</strong>
				)}
			</p>
		</ClayModal.Body>

		<ClayModal.Footer
			last={
				<ClayButton.Group spaced>
					<ClayButton displayType="secondary" onClick={onClose}>
						{Liferay.Language.get('not-now')}
					</ClayButton>

					<ClayButton onClick={onAssignAudiences}>
						{Liferay.Language.get('assign-audiences')}
					</ClayButton>
				</ClayButton.Group>
			}
		/>
	</ClayModal>
);

HiddenVariationsModal.propTypes = {
	observer: PropTypes.object.isRequired,
	onAssignAudiences: PropTypes.func.isRequired,
	onClose: PropTypes.func.isRequired,
};

export default HiddenVariationsModal;
