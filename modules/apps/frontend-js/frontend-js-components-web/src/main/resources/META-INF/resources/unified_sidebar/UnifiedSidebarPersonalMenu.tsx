/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayBadge from '@clayui/badge';
import ClayButton from '@clayui/button';
import {Align} from '@clayui/drop-down';
import ClayIcon from '@clayui/icon';
import ClaySticker from '@clayui/sticker';
import {sub} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import PersonalMenuDropDown from '../personal_menu/PersonalMenuDropDown';

import './UnifiedSidebarPersonalMenu.scss';

export interface UnifiedSidebarPersonalMenuProps {
	color: number;
	isImpersonated: boolean;
	itemsURL: string;
	notificationsCount: number;
	notificationsURL?: string;
	showColorSchemeButton: boolean;
	userName: string;
	userPortraitURL?: string;
}

function UserAvatar({
	color,
	isImpersonated,
	portraitURL,
}: {
	color: number;
	isImpersonated: boolean;
	portraitURL?: string;
}) {
	return (
		<span className="unified-sidebar-personal-menu-avatar">
			<ClaySticker
				className={`sticker-user-icon user-icon-color-${color}`}
				shape="circle"
				size="sm"
			>
				{portraitURL ? (
					<ClaySticker.Image alt="" src={portraitURL} />
				) : (
					<ClayIcon symbol="user" />
				)}
			</ClaySticker>

			{isImpersonated && (
				<ClaySticker
					className="unified-sidebar-personal-menu-impersonation"
					outside
					position="bottom-right"
					shape="circle"
					size="sm"
				>
					<ClayIcon symbol="user" />
				</ClaySticker>
			)}
		</span>
	);
}

function NotificationsLink({count, url}: {count: number; url?: string}) {
	const label = sub(
		count === 1
			? Liferay.Language.get('x-new-notification')
			: Liferay.Language.get('x-new-notifications'),
		count
	);

	return (
		<a aria-label={label} className="autofit-col" href={url} title={label}>
			<ClayBadge displayType="danger" label={count} />
		</a>
	);
}

export default function UnifiedSidebarPersonalMenu({
	color,
	isImpersonated,
	itemsURL,
	notificationsCount,
	notificationsURL,
	showColorSchemeButton,
	userName,
	userPortraitURL,
	visible,
}: UnifiedSidebarPersonalMenuProps & {visible: boolean}) {
	const [active, setActive] = useState(false);

	useEffect(
		function closeMenuWhenHidden() {
			setActive((wasActive) => wasActive && visible);
		},
		[visible]
	);

	return (
		<div className="autofit-row autofit-row-center c-gap-2">
			<PersonalMenuDropDown
				active={active}
				alignmentPosition={Align.TopLeft}
				className="autofit-col autofit-col-shrink"
				itemsURL={itemsURL}
				menuClassName="unified-sidebar-personal-menu-dropdown-menu"
				onActiveChange={setActive}
				showColorSchemeButton={showColorSchemeButton}
				trigger={(triggerProps) => (
					<ClayButton
						aria-label={sub(
							Liferay.Language.get('x-user-profile'),
							userName
						)}
						className="unified-sidebar-personal-menu-trigger"
						displayType={null}
						title={Liferay.Language.get('user-profile-menu')}
						{...triggerProps}
					>
						<span className="inline-item inline-item-before">
							<UserAvatar
								color={color}
								isImpersonated={isImpersonated}
								portraitURL={userPortraitURL}
							/>
						</span>

						<span className="text-truncate-inline">
							<span className="text-truncate">{userName}</span>
						</span>

						<span className="inline-item inline-item-after">
							<ClayIcon symbol="caret-bottom" />
						</span>
					</ClayButton>
				)}
			/>

			{notificationsCount > 0 && (
				<NotificationsLink
					count={notificationsCount}
					url={notificationsURL}
				/>
			)}
		</div>
	);
}
