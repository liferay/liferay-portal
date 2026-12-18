/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayIcon from '@clayui/icon';
import {dateUtils, sub} from 'frontend-js-web';
import React from 'react';

import StateLabel from '../../../common/components/StateLabel';
import {CMPTask} from '../../../common/services/CMPTaskService';

const CMPTaskRenderer = ({
	itemData,
}: {
	itemData: CMPTask & {cmpTaskURL: string};
}) => {
	const cmpProjectTitle = itemData.r_cmpProjectToCMPTasks_c_cmpProject?.title;

	const titleLink = (
		<a
			className="font-weight-bold text-decoration-underline"
			href={itemData.cmpTaskURL}
			key="title"
		>
			{itemData.title}
		</a>
	);

	return (
		<span className="align-items-start d-flex pb-2">
			<div className="flex-shrink-0 mr-3 sticker sticker-circle sticker-secondary">
				<ClayIcon symbol="check-circle" />
			</div>

			<div className="flex-grow-1">
				<p className="list-group-text mb-0 text-3 text-dark">
					{cmpProjectTitle
						? sub(Liferay.Language.get('x-in-x'), [
								titleLink,
								cmpProjectTitle,
							])
						: titleLink}
				</p>

				<StateLabel dueDate={itemData.dueDate} state={itemData.state} />

				<p className="mb-0 text-3 text-secondary">
					{dateUtils.fromNow(new Date(itemData.dateModified))}
				</p>
			</div>
		</span>
	);
};

export default CMPTaskRenderer;
