import ClayIcon from 'shared/components/Icon';
import ClayLink from '@clayui/link';
import React from 'react';
import URLConstants from 'shared/util/url-constants';
import {Text} from '@clayui/core';

interface ILearnMoreProps {
	children: React.ReactNode;
}

const LearnMore: React.FC<ILearnMoreProps> = ({children}) => (
	<div className="mb-4">
		<Text color="secondary">
			<span className="mr-1">{children}</span>

			<ClayLink href={URLConstants.DataSourceConnection} target="_blank">
				<strong>
					{Liferay.Language.get('learn-more-about-data-sources')}
				</strong>

				<ClayIcon className="ml-1" symbol="shortcut" />
			</ClayLink>
		</Text>
	</div>
);

export default LearnMore;
