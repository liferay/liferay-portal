import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import React from 'react';
import {ClayDropDownWithItems} from '@clayui/drop-down';

interface IChangeMetricMenuProps {
	onCreate: () => void;
	onSelectExisting: () => void;
}

const ChangeMetricMenu: React.FC<IChangeMetricMenuProps> = ({
	onCreate,
	onSelectExisting,
}) => (
	<ClayDropDownWithItems
		items={[
			{
				label: Liferay.Language.get('select-existing-metric'),
				onClick: onSelectExisting,
				symbolLeft: 'search',
			},
			{
				label: Liferay.Language.get('create-new-metric'),
				onClick: onCreate,
				symbolLeft: 'plus',
			},
		]}
		trigger={
			<ClayButton
				className="flex-shrink-0"
				displayType="secondary"
				size="sm"
			>
				<ClayIcon className="mr-2" symbol="change" />

				{Liferay.Language.get('change-metric')}

				<ClayIcon className="ml-2" symbol="caret-bottom" />
			</ClayButton>
		}
	/>
);

export default ChangeMetricMenu;
