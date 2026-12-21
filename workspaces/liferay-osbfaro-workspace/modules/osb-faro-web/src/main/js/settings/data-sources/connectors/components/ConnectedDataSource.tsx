import ClayAlert from '@clayui/alert';
import React from 'react';
import {ClayInput} from '@clayui/form';
import {useDisclosure} from 'shared/hooks/useDisclosure';

interface IConnectedDataSourceProps {
	connectorName: string;
	dataSourceId: string;
}

export const ConnectedDataSource: React.FC<IConnectedDataSourceProps> = ({
	connectorName,
	dataSourceId,
}) => {
	const {close, isOpen} = useDisclosure({initialOpen: true});

	return (
		<>
			{isOpen && (
				<ClayAlert
					displayType="success"
					onClose={close}
					title={Liferay.Language.get('success')}
				>
					{`${Liferay.Language.get(
						'connection-established-successfully'
					)} ${Liferay.Language.get(
						'you-can-now-select-the-data-to-sync'
					)}`}
				</ClayAlert>
			)}

			<ClayInput.Group className="mb-3">
				<ClayInput.GroupItem>
					<label htmlFor="connectedSource">
						{Liferay.Language.get('source')}
					</label>

					<ClayInput
						id="connectedSource"
						readOnly
						type="text"
						value={connectorName}
					/>
				</ClayInput.GroupItem>

				<ClayInput.GroupItem>
					<label htmlFor="connectedDataSourceId">
						{Liferay.Language.get('data-source-id')}
					</label>

					<ClayInput
						id="connectedDataSourceId"
						readOnly
						type="text"
						value={dataSourceId}
					/>
				</ClayInput.GroupItem>
			</ClayInput.Group>
		</>
	);
};

export default ConnectedDataSource;
