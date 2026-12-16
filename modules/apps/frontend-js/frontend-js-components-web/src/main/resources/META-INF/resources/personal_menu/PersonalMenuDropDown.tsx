/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayDropDownWithItems} from '@clayui/drop-down';
import ClayLoadingIndicator from '@clayui/loading-indicator';
import {fetch, loadModule} from 'frontend-js-web';
import React, {useEffect, useRef, useState} from 'react';

import ColorSchemeButton from '../color_scheme_button/ColorSchemeButton';

type DropDownProps = React.ComponentProps<typeof ClayDropDownWithItems>;

type DropDownItem = DropDownProps['items'][number];

interface PersonalMenuItem extends DropDownItem {
	items?: Array<PersonalMenuItem>;
	jsOnClickConfig?: unknown;
	onClickESModule?: string;
}

interface PersonalMenuDropDownTriggerProps {
	onFocus: () => void;
	onKeyDown: () => void;
	onMouseOver: () => void;
	onPointerDown: () => void;
	ref: (node: HTMLElement | null) => void;
}

interface PersonalMenuDropDownProps {
	active?: boolean;
	alignmentPosition?: DropDownProps['alignmentPosition'];
	className?: string;
	itemsURL: string;
	menuClassName: string;
	onActiveChange?: (active: boolean) => void;
	showColorSchemeButton: boolean;
	trigger: (props: PersonalMenuDropDownTriggerProps) => React.ReactElement;
}

function toMenuItems(items: Array<PersonalMenuItem>): Array<PersonalMenuItem> {
	return items.map(
		({items: childItems, jsOnClickConfig, onClickESModule, ...item}) => {
			const menuItem: PersonalMenuItem = {...item};

			if (childItems) {
				menuItem.items = toMenuItems(childItems);
			}

			if (onClickESModule) {
				menuItem.onClick = async () => {
					const onClick = await loadModule(onClickESModule);

					onClick(jsOnClickConfig);
				};
			}

			return menuItem;
		}
	);
}

function getHeaderAndMenuItems({
	items,
	showHeader,
}: {
	items: Array<PersonalMenuItem>;
	showHeader: boolean;
}) {
	const [firstItem, ...otherItems] = items;

	if (!showHeader || firstItem?.type !== 'group') {
		return {menuItems: items};
	}

	const {label: headerLabel, ...firstGroup} = firstItem;

	return {headerLabel, menuItems: [firstGroup, ...otherItems]};
}

function MenuHeader({label, onFocus}: {label: string; onFocus: () => void}) {
	return (
		<div
			className="align-items-center d-flex dropdown-subheader justify-content-between p-0"
			onFocus={onFocus}
		>
			{label}

			<ColorSchemeButton className="c-ml-2 c-mr-n1" />
		</div>
	);
}

function MenuLoadingIndicator() {
	return (
		<div
			aria-label={Liferay.Language.get('loading')}
			className="d-flex justify-content-center"
			role="progressbar"
		>
			<ClayLoadingIndicator />
		</div>
	);
}

export default function PersonalMenuDropDown({
	active,
	alignmentPosition,
	className,
	itemsURL,
	menuClassName,
	onActiveChange,
	showColorSchemeButton,
	trigger,
}: PersonalMenuDropDownProps) {
	const [items, setItems] = useState<Array<PersonalMenuItem>>([]);
	const [loading, setLoading] = useState(false);
	const itemsRequestRef = useRef<Promise<void>>();
	const openedByRef = useRef<'keyboard' | 'pointer' | null>(null);
	const triggerRef = useRef<HTMLElement | null>(null);

	const loadItems = () => {
		if (!itemsRequestRef.current) {
			setLoading(true);
		}

		itemsRequestRef.current ??= fetch(itemsURL)
			.then((response: Response) => response.json())
			.then((responseItems: Array<PersonalMenuItem>) =>
				setItems(toMenuItems(responseItems))
			)
			.finally(() => setLoading(false));
	};

	useEffect(
		function focusFirstItemAfterKeyboardOpen() {
			const menuId = triggerRef.current?.getAttribute('aria-controls');

			if (menuId && openedByRef.current === 'keyboard') {
				document
					.getElementById(menuId)
					?.querySelector<HTMLElement>('button, [role=menuitem]')
					?.focus();
			}
		},
		[items]
	);

	const returnFocusToTriggerAfterPointerOpen = () => {
		if (openedByRef.current === 'pointer') {
			openedByRef.current = null;

			triggerRef.current?.focus();
		}
	};

	const {headerLabel, menuItems} = getHeaderAndMenuItems({
		items,
		showHeader: showColorSchemeButton,
	});

	const header = headerLabel ? (
		<MenuHeader
			label={headerLabel}
			onFocus={returnFocusToTriggerAfterPointerOpen}
		/>
	) : undefined;

	return (
		<ClayDropDownWithItems
			active={active}
			alignmentPosition={alignmentPosition}
			className={className}
			headerContent={loading ? <MenuLoadingIndicator /> : header}
			items={menuItems}
			menuElementAttrs={{className: menuClassName}}
			onActiveChange={onActiveChange}
			trigger={trigger({
				onFocus: loadItems,
				onKeyDown: () => {
					openedByRef.current = 'keyboard';
				},
				onMouseOver: loadItems,
				onPointerDown: () => {
					openedByRef.current = 'pointer';
				},
				ref: (node) => {
					triggerRef.current = node;
				},
			})}
		/>
	);
}
