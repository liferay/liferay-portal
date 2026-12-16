/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import ClaySticker from '@clayui/sticker';
import {PersonalMenuDropDown} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import PropTypes from 'prop-types';
import React from 'react';

function PersonalMenu({
	color,
	isImpersonated,
	itemsURL,
	label,
	showColorSchemeButton,
	size,
	userName,
	userPortraitURL,
}) {
	return (
		<PersonalMenuDropDown
			itemsURL={itemsURL}
			menuClassName="dropdown-menu-personal-menu"
			showColorSchemeButton={showColorSchemeButton}
			trigger={(triggerProps) =>
				label ? (
					<div
						{...triggerProps}
						dangerouslySetInnerHTML={{__html: label}}
					/>
				) : (
					<ClayButton
						{...triggerProps}
						aria-label={sub(
							Liferay.Language.get('x-user-profile'),
							userName
						)}
						className="rounded-circle"
						data-qa-id="userPersonalMenu"
						displayType="unstyled"
						title={Liferay.Language.get('user-profile-menu')}
					>
						<span
							className={`sticker sticker-user-icon sticker-${size}`}
						>
							<ClaySticker
								className={`user-icon-color-${color}`}
								shape="circle"
								size={size}
							>
								{userPortraitURL ? (
									<img
										alt=""
										className="sticker-img"
										src={userPortraitURL}
									/>
								) : (
									<ClayIcon symbol="user" />
								)}
							</ClaySticker>

							{isImpersonated && (
								<ClaySticker
									className="sticker-user-icon"
									id="impersonate-user-sticker"
									outside
									position="bottom-right"
									shape="circle"
									size={size ? 'sm' : ''}
								>
									<span id="impersonate-user-icon">
										<ClayIcon symbol="user" />
									</span>
								</ClaySticker>
							)}
						</span>
					</ClayButton>
				)
			}
		/>
	);
}

PersonalMenu.propTypes = {
	itemsURL: PropTypes.string,
	showColorSchemeButton: PropTypes.bool,
};

export default PersonalMenu;
