/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLink from '@clayui/link';
import {FeatureIndicator} from 'frontend-js-components-web';
import PropTypes from 'prop-types';
import React from 'react';

const SegmentsEntryDeprecationFeatureIndicator = ({
	audiencesURL,
	learnResourceContext,
}) => {
	const [beforeLinkText, linkText, afterLinkText] = Liferay.Language.get(
		'convert-this-segment-to-an-audience-in-the-audience-administration'
	).split(/\{\d\}/);

	return (
		<FeatureIndicator
			interactive
			learnResourceContext={learnResourceContext}
			popoverText={
				<>
					{Liferay.Language.get(
						'segments-are-deprecated-and-will-be-replaced-by-audiences'
					)}

					{audiencesURL && (
						<>
							{' '}
							{beforeLinkText}
							<ClayLink
								className="text-decoration-underline"
								href={audiencesURL}
								target="_blank"
							>
								{linkText}
							</ClayLink>
							{afterLinkText}
						</>
					)}
				</>
			}
			type="deprecated"
		/>
	);
};

SegmentsEntryDeprecationFeatureIndicator.propTypes = {
	audiencesURL: PropTypes.string,
	learnResourceContext: PropTypes.object.isRequired,
};

export default SegmentsEntryDeprecationFeatureIndicator;
