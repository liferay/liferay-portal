/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {SidePanel} from '@clayui/core';
import {IPortalBaseProps} from '@clayui/shared';
import classNames from 'classnames';
import {sub} from 'frontend-js-web';
import React, {useRef} from 'react';

import UnifiedSidebarPersonalMenu, {
	UnifiedSidebarPersonalMenuProps,
} from './UnifiedSidebarPersonalMenu';
import UnifiedSidebarToggler from './UnifiedSidebarToggler';
import {useUnifiedSidebarPeek} from './useUnifiedSidebarPeek';

import './UnifiedSidebar.scss';

export type HeaderMessages = {
	backAriaLabel?: string;
	closeAriaLabel?: string;
};

export interface UnifiedSidebarProps {
	backdrop?: boolean;
	backdropContainerProps?: IPortalBaseProps;
	canonicalName?: string;
	categoryImageUrl: string;
	children?: React.ReactNode;
	containerRef?: React.RefObject<HTMLElement>;
	headerMessages?: HeaderMessages;
	label: string;
	navigationId?: string;
	onBack?: () => void;
	onOpenChange?: (open: boolean) => void;
	open?: boolean;
	personalMenu?: UnifiedSidebarPersonalMenuProps;
	testId?: string;
	togglerContainer?: Element | null;
}

function UnifiedSidebarTop({children}: {children?: React.ReactNode}) {
	return <>{children}</>;
}

export default function UnifiedSidebar({
	backdrop,
	backdropContainerProps,
	canonicalName,
	categoryImageUrl,
	children,
	containerRef: externalContainerRef,
	headerMessages,
	label,
	navigationId,
	onBack,
	onOpenChange,
	open = false,
	personalMenu,
	testId = 'unified-sidebar',
	togglerContainer,
}: UnifiedSidebarProps) {
	const internalContainerRef = useRef<HTMLElement>(null);
	const togglerRef = useRef<HTMLDivElement>(null);

	const containerRef = externalContainerRef ?? internalContainerRef;

	const {dismiss, peek} = useUnifiedSidebarPeek({
		navigationId,
		open,
	});

	const mergedHeaderMessages = {
		backAriaLabel: Liferay.Language.get('go-back'),
		closeAriaLabel: Liferay.Language.get('close-product-menu'),
		...headerMessages,
	};

	const hasToggler = !!navigationId;

	return (
		<>
			{hasToggler && (
				<UnifiedSidebarToggler
					categoryImageUrl={categoryImageUrl}
					container={togglerContainer}
					navigationId={navigationId}
					onOpenChange={onOpenChange}
					open={open}
					peek={peek}
					togglerRef={togglerRef}
				/>
			)}

			<SidePanel
				aria-label={sub(Liferay.Language.get('x-menu'), label)}
				as="aside"
				backdrop={backdrop && open}
				backdropContainerProps={backdropContainerProps}
				className={classNames('unified-sidebar', {
					'unified-sidebar-has-toggler': hasToggler,
				})}
				closeOnEscape={peek}
				containerRef={containerRef}
				data-canonical-name={canonicalName}
				data-qa-id={testId}
				data-testid={testId}
				direction="left"
				displayType="light"
				floating={peek}
				fullHeight
				id={navigationId}
				keepUsableOutside={[togglerRef]}
				onOpenChange={peek ? dismiss : onOpenChange}
				open={open || peek}
				position="fixed"
			>
				<SidePanel.Header
					className={classNames('unified-sidebar-header', {
						'c-mr-1 c-pr-2 c-py-0': hasToggler,
						'c-mx-1 c-px-2': !hasToggler,
					})}
					closeButtonVisibility="keyboard"
					data-qa-id="unifiedSidebarHeader"
					messages={mergedHeaderMessages}
					onBack={onBack}
				>
					<SidePanel.Title
						className={classNames('align-items-center d-flex', {
							'c-my-0': !hasToggler,
							'c-my-auto': hasToggler,
						})}
					>
						<span
							className="c-ml-1 text-5 text-truncate"
							data-qa-id="unifiedSidebarLabel"
							title={label}
						>
							{label}
						</span>
					</SidePanel.Title>
				</SidePanel.Header>

				{children}

				{personalMenu && (
					<SidePanel.Footer className="unified-sidebar-footer">
						<UnifiedSidebarPersonalMenu
							{...personalMenu}
							visible={open || peek}
						/>
					</SidePanel.Footer>
				)}
			</SidePanel>
		</>
	);
}

UnifiedSidebar.Body = SidePanel.Body;
UnifiedSidebar.Top = UnifiedSidebarTop;
