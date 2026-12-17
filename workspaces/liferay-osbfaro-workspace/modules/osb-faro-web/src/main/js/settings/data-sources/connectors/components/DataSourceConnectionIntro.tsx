import ClayIcon from 'shared/components/Icon';
import ClayLink from '@clayui/link';
import React from 'react';
import URLConstants from 'shared/util/url-constants';

interface IDataSourceConnectionIntroProps {
	message: string;
}

export const DataSourceConnectionIntro: React.FC<
	IDataSourceConnectionIntroProps
> = ({message}) => (
	<>
		<p className="mb-2 text-5 text-secondary">{message}</p>

		<ClayLink
			className="d-block mb-3 text-4 text-weight-semi-bold"
			decoration="underline"
			href={URLConstants.DataSourceConnection}
			target="_blank"
		>
			{Liferay.Language.get('learn-more-about-data-sources')}

			<span className="inline-item inline-item-after">
				<ClayIcon fontSize={16} symbol="shortcut" />
			</span>
		</ClayLink>
	</>
);

export default DataSourceConnectionIntro;
