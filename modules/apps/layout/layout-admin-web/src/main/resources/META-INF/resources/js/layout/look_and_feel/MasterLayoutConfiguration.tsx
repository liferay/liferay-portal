/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayButtonWithIcon} from '@clayui/button';
import ClayForm, {ClayInput} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import ClayLink from '@clayui/link';
import classNames from 'classnames';
import {openSelectionModal} from 'frontend-js-components-web';
import React, {useEffect, useState} from 'react';

interface IProps {
	changeMasterLayoutURL: string;
	editMasterLayoutURL: string;
	isReadOnly: boolean;
	masterLayoutName: string;
	masterLayoutPageTemplateEntryERC: string;
	portletNamespace: string;
}

export default function MasterLayoutConfiguration({
	changeMasterLayoutURL,
	editMasterLayoutURL,
	isReadOnly,
	masterLayoutName,
	masterLayoutPageTemplateEntryERC,
	portletNamespace,
}: IProps) {
	const [masterLayout, setMasterLayout] = useState({
		erc: masterLayoutPageTemplateEntryERC,
		name: masterLayoutName,
	});

	const handleChangeMasterButtonClick = () => {
		if (isReadOnly) {
			return;
		}

		openSelectionModal({
			iframeBodyCssClass: '',
			onSelect(selectedItem: {value: string}) {
				if (selectedItem) {
					const itemValue = JSON.parse(selectedItem.value);

					setMasterLayout({
						erc: itemValue.masterLayoutPageTemplateEntryERC,
						name: itemValue.name,
					});
				}
			},
			selectEventName: `${portletNamespace}selectMasterLayout`,
			title: Liferay.Language.get('select-master'),
			url: changeMasterLayoutURL,
		});
	};

	useEffect(() => {
		const customCSS = document.getElementById(
			`${portletNamespace}customCSS`
		);

		if (customCSS) {
			if (!masterLayout.erc) {
				customCSS.classList.remove('hide');
			}
			else {
				customCSS.classList.add('hide');
			}
		}

		const themeContainer = document.getElementById(
			`${portletNamespace}themeContainer`
		);

		const sheet = themeContainer?.closest('.sheet');

		if (sheet) {
			if (!masterLayout.erc) {
				sheet.classList.remove('hide');

				sheet.removeAttribute('aria-hidden');
			}
			else {
				sheet.classList.add('hide');

				sheet.setAttribute('aria-hidden', 'true');
			}
		}
	}, [masterLayout.erc, portletNamespace]);

	return (
		<>
			<input
				name={`${portletNamespace}masterLayoutPageTemplateEntryERC`}
				type="hidden"
				value={masterLayout.erc}
			/>

			<label htmlFor={`${portletNamespace}masterLayout`}>
				{Liferay.Language.get('master')}
			</label>

			{editMasterLayoutURL && masterLayout.erc ? (
				<div className="d-flex">
					<ClayForm.Group className="c-mb-0 flex-grow-1">
						<ClayInput
							id={`${portletNamespace}masterLayout`}
							onClick={handleChangeMasterButtonClick}
							readOnly
							value={masterLayout.name}
						/>
					</ClayForm.Group>

					<ClayLink
						aria-disabled={isReadOnly || undefined}
						aria-label={Liferay.Language.get('edit-master')}
						button={{monospaced: true}}
						className={classNames('c-ml-2', {disabled: isReadOnly})}
						displayType="secondary"
						href={editMasterLayoutURL}
					>
						<ClayIcon symbol="pencil" />
					</ClayLink>

					<ClayButtonWithIcon
						aria-label={Liferay.Language.get('change-master')}
						className="c-ml-2"
						disabled={isReadOnly}
						displayType="secondary"
						onClick={handleChangeMasterButtonClick}
						symbol="change"
					/>
				</div>
			) : (
				<div className="d-flex">
					<ClayForm.Group className="c-mb-0 flex-grow-1">
						<ClayInput
							id={`${portletNamespace}masterLayout`}
							onClick={handleChangeMasterButtonClick}
							readOnly
							value={masterLayout.name}
						/>
					</ClayForm.Group>

					<ClayButtonWithIcon
						aria-label={Liferay.Language.get('change-master')}
						className="c-ml-2"
						disabled={isReadOnly}
						displayType="secondary"
						onClick={handleChangeMasterButtonClick}
						symbol="change"
					/>
				</div>
			)}
		</>
	);
}
