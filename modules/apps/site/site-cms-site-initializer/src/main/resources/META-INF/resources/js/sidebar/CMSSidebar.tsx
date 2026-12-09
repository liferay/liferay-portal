/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayButtonWithIcon} from '@clayui/button';
import {SearchResultsMessage} from '@liferay/layout-js-components-web';
import {
	UnifiedSidebar,
	UnifiedSidebarItem,
	UnifiedSidebarItemContent,
	UnifiedSidebarNavigation,
	UnifiedSidebarSearchInput,
	countUnifiedSidebarItems,
	useUnifiedSidebarAnnouncement,
	useUnifiedSidebarExpandedKeys,
	useUnifiedSidebarFilter,
	useUnifiedSidebarFocusReturn,
	useUnifiedSidebarPageVisibility,
	useUnifiedSidebarShortcut,
} from 'frontend-js-components-web';
import {navigate, sub} from 'frontend-js-web';
import React, {useEffect, useMemo, useState} from 'react';

import EnterpriseProductMenuBanner from '../common/components/EnterpriseProductMenuBanner';
import SpaceSticker from '../common/components/SpaceSticker';
import {LogoColor} from '../common/types/Space';

import type {SpacesNavigationProps} from '../main_view/spaces_navigation/SpacesNavigation';

interface CMSSidebarItem extends UnifiedSidebarItem {
	items?: Array<CMSSidebarItem>;
	logoColor?: LogoColor;
	menubarAction?: React.ComponentProps<typeof ClayButtonWithIcon>;
}

interface NavigationItem {
	href?: string;
	icon?: string;
	id: string;
	items?: Array<NavigationItem>;
	label: string;
}

type Section =
	| {
			key: string;
			props: {
				active: string;
				expandedKeys: Array<string>;
				navItems: Array<NavigationItem>;
			};
			type: 'navigation';
	  }
	| {
			key: string;
			props: SpacesNavigationProps;
			type: 'spaces';
	  };

type PanelProps = {
	backdrop?: boolean;
	expandedKeys: Array<string> | null;
	expandedKeysSessionKey: string;
	navigationId: string;
	onAddSpace?: (newSpaceURL: string) => void;
	onOpenChange?: (open: boolean) => void;
	open: boolean;
	sections: Array<Section>;
	showBanner: boolean;
};

type InteractiveProps = Omit<
	PanelProps,
	'backdrop' | 'onAddSpace' | 'onOpenChange' | 'open'
> & {
	sidebarStateSessionKey: string;
	visible: boolean;
};

type Props = InteractiveProps & {
	preview: boolean;
};

const SPACES_ITEM_ID = 'spaces';

const TRIGGER_SELECTOR = '.cms-control-menu .sidebar-toggle';

function getPageBar() {

	// The sidebar shows the same title as the page bar.

	const pageBar = document.querySelector('.cms-control-menu');

	return {
		found: !!pageBar,
		label:
			pageBar?.querySelector('.cms-title')?.textContent?.trim() ||
			Liferay.Language.get('cms'),
	};
}

function getTrigger() {
	return document.querySelector<HTMLButtonElement>(TRIGGER_SELECTOR);
}

const TRIGGER_REF = {
	get current() {
		return getTrigger();
	},
};

function usePageBar() {
	const [pageBar, setPageBar] = useState(getPageBar);

	useEffect(() => {
		if (pageBar.found) {
			return;
		}

		// The page editor renders the page bar after the sidebar mounts.

		const mutationObserver = new MutationObserver(() => {
			const nextPageBar = getPageBar();

			if (nextPageBar.found) {
				mutationObserver.disconnect();

				setPageBar(nextPageBar);
			}
		});

		mutationObserver.observe(document.body, {
			childList: true,
			subtree: true,
		});

		return () => mutationObserver.disconnect();
	}, [pageBar]);

	return pageBar;
}

function toNavigationItems(
	navItems: Array<NavigationItem>,
	prefix: string
): Array<CMSSidebarItem> {
	return navItems.map((navItem) => ({
		href: navItem.href || undefined,
		id: `${prefix}-${navItem.id}`,
		items: navItem.items?.length
			? toNavigationItems(navItem.items, prefix)
			: undefined,
		label: navItem.label,
		leadingIcon: navItem.icon || undefined,
	}));
}

function getSpacesItem(
	{
		allSpacesURL,
		assetLibraries,
		assetLibrariesCount,
		newSpaceURL,
		showAddButton,
	}: SpacesNavigationProps,
	onAddSpace?: (newSpaceURL: string) => void
): CMSSidebarItem {
	return {
		id: SPACES_ITEM_ID,
		items: [
			...assetLibraries.map((assetLibrary) => ({
				href: assetLibrary.url,
				id: `space-${assetLibrary.id}`,
				label: assetLibrary.name,
				logoColor: assetLibrary.settings?.logoColor as LogoColor,
			})),
			{
				href: allSpacesURL,
				id: 'all-spaces',
				label: sub(
					Liferay.Language.get('all-spaces-x'),
					assetLibrariesCount
				),
				leadingIcon: 'box-container',
			},
		],
		label: Liferay.Language.get('spaces'),
		menubarAction: showAddButton
			? {
					'aria-label': Liferay.Language.get('add-space'),
					'onClick': (event) => {
						event.preventDefault();
						event.stopPropagation();

						onAddSpace?.(newSpaceURL);
					},
					'role': 'menuitem',
					'symbol': 'plus',
					'title': Liferay.Language.get('add-space'),
				}
			: undefined,
	};
}

function getNavigation(
	sections: Array<Section>,
	onAddSpace?: (newSpaceURL: string) => void
) {
	let active = '';
	const expandedKeys: Array<string> = [];
	const items: Array<CMSSidebarItem> = [];

	sections.forEach((section) => {
		if (section.type === 'spaces') {
			const {allSpacesActive, assetLibraries} = section.props;

			const activeAssetLibrary = assetLibraries.find(
				(assetLibrary) => assetLibrary.active
			);

			if (allSpacesActive) {
				active = 'all-spaces';
			}
			else if (activeAssetLibrary) {
				active = `space-${activeAssetLibrary.id}`;
			}

			expandedKeys.push(SPACES_ITEM_ID);

			items.push(getSpacesItem(section.props, onAddSpace));

			return;
		}

		const prefix = section.key;

		const {
			active: navigationActive,
			expandedKeys: navigationExpandedKeys,
			navItems,
		} = section.props;

		if (navigationActive) {
			active = `${prefix}-${navigationActive}`;
		}

		expandedKeys.push(
			...navigationExpandedKeys.map((key) => `${prefix}-${key}`)
		);

		items.push(...toNavigationItems(navItems, prefix));
	});

	return {active, expandedKeys, items};
}

function CMSSidebarPanel({
	backdrop,
	expandedKeys: externalExpandedKeys,
	expandedKeysSessionKey,
	navigationId,
	onAddSpace,
	onOpenChange,
	open,
	sections,
	showBanner,
}: PanelProps) {
	const pageBar = usePageBar();

	const navigation = useMemo(
		() => getNavigation(sections, onAddSpace),
		[onAddSpace, sections]
	);

	const {
		expandedKeys: filterExpandedKeys,
		isFilterActive,
		items,
		numberOfMatches,
		setQuery,
	} = useUnifiedSidebarFilter(navigation.items);

	const {expandedKeys, initialExpandedKeys, updateExpandedKeys} =
		useUnifiedSidebarExpandedKeys({
			expandedKeys: externalExpandedKeys ?? navigation.expandedKeys,
			expandedKeysSessionKey,
			filterExpandedKeys,
			isFilterActive,
		});

	const numberOfResults = isFilterActive
		? numberOfMatches
		: countUnifiedSidebarItems(items);

	return (
		<UnifiedSidebar
			backdrop={backdrop}
			backdropContainerProps={{className: 'cadmin'}}
			categoryImageUrl={`${Liferay.ThemeDisplay.getPathThemeImages()}/product_icons/cms_sm.svg`}
			label={pageBar.label}
			navigationId={navigationId}
			onOpenChange={onOpenChange}
			open={open}
			testId="cmsSidebar"
		>
			<UnifiedSidebar.Top>
				<UnifiedSidebarSearchInput onChange={setQuery} />

				<SearchResultsMessage
					numberOfResults={numberOfResults}
					resultType={Liferay.Language.get('navigation-items')}
				/>
			</UnifiedSidebar.Top>

			<UnifiedSidebarNavigation
				active={navigation.active}
				empty={!numberOfResults}
				expandedKeys={expandedKeys}
				footer={
					showBanner &&
					!isFilterActive && <EnterpriseProductMenuBanner />
				}
				initialExpandedKeys={initialExpandedKeys}
				items={items}
				label={pageBar.label}
				onExpandedChange={updateExpandedKeys}
			>
				{(item) => (
					<UnifiedSidebarNavigation.Item
						href={item.href}
						items={item.items}
						key={item.id}
						menubarAction={item.menubarAction}
						textValue={item.label}
					>
						{item.logoColor ? (
							<SpaceSticker
								aria-hidden="true"
								displayType={item.logoColor}
								name={item.label}
								size="sm"
							/>
						) : (
							<UnifiedSidebarItemContent item={item} />
						)}
					</UnifiedSidebarNavigation.Item>
				)}
			</UnifiedSidebarNavigation>
		</UnifiedSidebar>
	);
}

function InteractiveCMSSidebar({
	navigationId,
	sidebarStateSessionKey,
	visible: initialVisible,
	...panelProps
}: InteractiveProps) {
	const {overlay, updateVisible, visible} = useUnifiedSidebarPageVisibility({
		bodyClassName: 'cms-sidebar-open',
		initialVisible,
		readyEventName: 'cmsSidebarReady',
		sessionKey: sidebarStateSessionKey,
		stateChangedEventName: 'cmsSidebarStateChanged',
		stateRequestedEventName: 'cmsSidebarStateRequested',
	});

	useEffect(
		function keepColumnInteractive() {

			// The sidebar fragment makes its column inert when the menu it
			// replaces was left closed, and this sidebar renders inside it.
			// This is only needed while that fragment is on the master page,
			// and goes away with it.

			const column = document
				.getElementById(navigationId)
				?.closest('.sidebar-container');

			if (!column) {
				return;
			}

			const removeInert = () => column.removeAttribute('inert');

			removeInert();

			const mutationObserver = new MutationObserver(removeInert);

			mutationObserver.observe(column, {
				attributeFilter: ['inert'],
				attributes: true,
			});

			return () => mutationObserver.disconnect();
		},
		[navigationId]
	);

	useEffect(
		function listenToTrigger() {

			// The click is handled before it reaches the trigger, so the
			// sidebar fragment's own handler does not toggle the menu it
			// replaces. This is only needed while that fragment is on the
			// master page, and goes away with it.

			const handleClick = (event: MouseEvent) => {
				const trigger = getTrigger();

				if (!trigger?.contains(event.target as Node)) {
					return;
				}

				event.stopPropagation();

				updateVisible(!visible);
			};

			document.addEventListener('click', handleClick, {capture: true});

			return () =>
				document.removeEventListener('click', handleClick, {
					capture: true,
				});
		},
		[updateVisible, visible]
	);

	useEffect(
		function syncTrigger() {
			const trigger = getTrigger();

			if (!trigger) {
				return;
			}

			trigger.hidden = visible;

			trigger.removeAttribute('disabled');

			trigger.setAttribute('aria-controls', navigationId);
			trigger.setAttribute('aria-keyshortcuts', 'Control+Alt+M');

			const [openIcon, closedIcon] =
				trigger.querySelectorAll('.inline-item');

			openIcon?.classList.toggle('hide', !visible);
			closedIcon?.classList.toggle('hide', visible);

			trigger.setAttribute('aria-expanded', String(visible));
			trigger.setAttribute('aria-pressed', String(visible));
			trigger.setAttribute(
				'title',
				(visible
					? trigger.dataset.titleclose
					: trigger.dataset.titleopen) ?? ''
			);
		},
		[navigationId, visible]
	);

	const trackFocus = useUnifiedSidebarFocusReturn({
		buttonRef: TRIGGER_REF,
		navigationId,
		visible,
	});

	const changeVisible = (visible: boolean) => {
		trackFocus(visible);

		updateVisible(visible);
	};

	const {announceNextChange, announcement} =
		useUnifiedSidebarAnnouncement(visible);

	useUnifiedSidebarShortcut(navigationId, () => {
		announceNextChange();

		changeVisible(!visible);
	});

	return (
		<>
			<CMSSidebarPanel
				{...panelProps}
				backdrop={overlay}
				navigationId={navigationId}
				onAddSpace={navigate}
				onOpenChange={changeVisible}
				open={visible}
			/>

			<span aria-live="polite" className="sr-only">
				{announcement}
			</span>
		</>
	);
}

export default function CMSSidebar({
	preview,
	sidebarStateSessionKey,
	visible,
	...panelProps
}: Props) {

	// The page editor shows the sidebar pinned, and the trigger there is a
	// fragment being edited.

	if (preview) {
		return <CMSSidebarPanel {...panelProps} onOpenChange={() => {}} open />;
	}

	return (
		<InteractiveCMSSidebar
			{...panelProps}
			sidebarStateSessionKey={sidebarStateSessionKey}
			visible={visible}
		/>
	);
}
