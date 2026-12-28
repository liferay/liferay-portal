/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import {ReactPortal} from '@liferay/frontend-js-react-web';
import React, {useLayoutEffect, useRef} from 'react';

import {useUnifiedSidebarAnnouncement} from './useUnifiedSidebarAnnouncement';
import {useUnifiedSidebarFocusReturn} from './useUnifiedSidebarFocusReturn';
import {useUnifiedSidebarShortcut} from './useUnifiedSidebarShortcut';
import {useUnifiedSidebarTogglerTabOrder} from './useUnifiedSidebarTogglerTabOrder';

interface UnifiedSidebarTogglerContentProps {
	categoryImageUrl: string;
	navigationId: string;
	onOpenChange?: (open: boolean) => void;
	open: boolean;
	peek: boolean;
	togglerRef: React.RefObject<HTMLDivElement>;
}

interface UnifiedSidebarTogglerProps extends UnifiedSidebarTogglerContentProps {
	container?: Element | null;
}

function UnifiedSidebarTogglerContent({
	categoryImageUrl,
	navigationId,
	onOpenChange,
	open,
	peek,
	togglerRef,
}: UnifiedSidebarTogglerContentProps) {
	const label = open
		? Liferay.Language.get('close-menu')
		: Liferay.Language.get('pin-menu');

	const buttonRef = useRef<HTMLButtonElement>(null);

	const trackFocus = useUnifiedSidebarFocusReturn({
		buttonRef,
		navigationId,
		visible: open,
	});

	useLayoutEffect(() => {
		trackFocus(open);
	}, [open, trackFocus]);

	useUnifiedSidebarTogglerTabOrder({buttonRef, navigationId});

	const {announceNextChange, announcement} =
		useUnifiedSidebarAnnouncement(open);

	useUnifiedSidebarShortcut(navigationId, () => {
		announceNextChange();

		onOpenChange?.(!open);
	});

	const state = open ? 'pinned' : peek ? 'peek' : 'closed';

	return (
		<div
			className="unified-sidebar-toggler"
			data-state={state}
			ref={togglerRef}
		>
			<ClayButton
				aria-controls={navigationId}
				aria-expanded={open}
				aria-keyshortcuts="Control+Alt+M"
				aria-label={label}
				borderless
				data-qa-id="sideNavigationToggler"
				displayType="secondary"
				monospaced
				onClick={() => onOpenChange?.(!open)}
				ref={buttonRef}
				size="sm"
				title={label}
			>
				{state === 'peek' && (
					<img
						alt=""
						className="unified-sidebar-toggler-category-image"
						src={categoryImageUrl}
					/>
				)}

				<ClayIcon
					symbol={open ? 'product-menu-open' : 'product-menu-closed'}
				/>
			</ClayButton>

			<span aria-live="polite" className="sr-only">
				{announcement}
			</span>
		</div>
	);
}

function UnifiedSidebarToggler({
	container,
	...otherProps
}: UnifiedSidebarTogglerProps) {
	if (container) {
		return (
			<ReactPortal container={container}>
				<UnifiedSidebarTogglerContent {...otherProps} />
			</ReactPortal>
		);
	}

	return <UnifiedSidebarTogglerContent {...otherProps} />;
}

export default UnifiedSidebarToggler;
