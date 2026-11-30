import ClayButton from '@clayui/button';
import ClayForm from '@clayui/form';
import ClayIcon from 'shared/components/Icon';
import ClayList from '@clayui/list';
import ClaySticker from '@clayui/sticker';
import getCN from 'classnames';
import React, {useEffect, useState} from 'react';
import SelectChannelsModal from 'shared/components/modals/SelectChannelsModal';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {ClayCheckbox} from '@clayui/form';
import {DataSource} from 'shared/util/records';
import {getChannelsAutoSelectFilter} from 'shared/util/data-sources';
import {Routes, toRoute} from 'shared/util/router';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {useModal} from '@clayui/modal';
import {useParams} from 'react-router-dom';
import {useHistoryAdapter} from 'shared/hooks/useHistoryAdapter';
import {useWizardPage} from 'settings/components/base-page/WizardPageContext';
import {WizardPageButtonGroup} from 'settings/components/base-page/WizardPageButtonGroup';

interface IAssignIndividualsDataToPropertiesStepProps {
	onPrev: () => void;
	onSubmit: (dataSource: DataSource) => void;
	updateDataSourceFn: (params: {[key: string]: any}) => Promise<any>;
}

const AssignIndividualsDataToPropertiesStep = ({
	onPrev,
	onSubmit,
	updateDataSourceFn,
}: IAssignIndividualsDataToPropertiesStepProps) => {
	const history = useHistoryAdapter();
	const {groupId = ''} = useParams<{groupId: string}>();
	const [selectedItems, setSelectedItems] = useState<string[]>([]);
	const [allChannelsSelected, setAllChannelsSelected] = useState(false);
	const {dataSource} = useWizardPage();
	const [loading, setLoading] = useState(false);
	const selectChannelsModal = useModal();

	useEffect(() => {
		const channelsConfiguration = dataSource?.provider?.get(
			'channelsConfiguration'
		);

		if (channelsConfiguration) {
			setSelectedItems(
				channelsConfiguration
					.get('channels')
					.toJS()
					.map((channel: {channelId: string}) => channel.channelId)
			);
			setAllChannelsSelected(
				channelsConfiguration.get('enableAllChannels')
			);
		}
	}, [dataSource]);

	return (
		<ClayForm
			onSubmit={async (event) => {
				event.preventDefault();

				if (!dataSource) {
					return;
				}

				try {
					setLoading(true);

					const updatedDataSource = {
						channelsConfiguration: {
							channels: selectedItems.map((channelId) => ({
								channelId,
								enabled: true,
							})),
							enableAllChannels: allChannelsSelected,
						},
						groupId,
						id: dataSource.id,
					} as any;

					await updateDataSourceFn(updatedDataSource);

					onSubmit(dataSource);

					history.push(
						toRoute(Routes.SETTINGS_DATA_SOURCE, {
							groupId,
							id: dataSource.id,
						})
					);
				}
				catch (error) {
					addAlert({
						alertType: Alert.Types.Error,
						message: Liferay.Language.get(
							'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
						),
					});
				}
				finally {
					setLoading(false);
				}
			}}
		>
			<div
				className={getCN({
					'opacity-50': allChannelsSelected,
				})}
			>
				<div className="mb-2">
					<Text size={2} weight="semi-bold">
						{Liferay.Language.get(
							'select-properties'
						).toUpperCase()}
					</Text>
				</div>

				<ClayList>
					<ClayList.Item flex>
						<ClayList.ItemField>
							<ClaySticker displayType="unstyled">
								<ClayIcon
									className="text-secondary"
									symbol="nodes"
								/>
							</ClaySticker>
						</ClayList.ItemField>

						<ClayList.ItemField expand>
							<ClayList.ItemTitle>
								{sub(
									selectedItems.length === 1
										? Liferay.Language.get(
												'x-property-selected'
											)
										: Liferay.Language.get(
												'x-properties-selected'
											),
									[selectedItems.length]
								)}
							</ClayList.ItemTitle>
						</ClayList.ItemField>

						<ClayList.ItemField>
							<ClayButton
								disabled={allChannelsSelected}
								displayType="secondary"
								onClick={() => {
									selectChannelsModal.onOpenChange(true);
								}}
								size="sm"
							>
								{Liferay.Language.get('select')}
							</ClayButton>
						</ClayList.ItemField>
					</ClayList.Item>
				</ClayList>
			</div>

			<div className="d-flex">
				<ClayCheckbox
					checked={allChannelsSelected}
					id="checkAllChannels"
					inline
					onChange={() =>
						setAllChannelsSelected(!allChannelsSelected)
					}
				/>

				<label className="ml-2" htmlFor="checkAllChannels">
					<Text size={3} weight="normal">
						{Liferay.Language.get(
							'make-individual-data-from-this-data-source-available-in-all-properties,-including-those-not-yet-created'
						)}
					</Text>
				</label>
			</div>

			<WizardPageButtonGroup
				nextButtonLabel={Liferay.Language.get('finish-setup')}
				nextButtonLoading={loading}
				onCancel={onPrev}
				prevButtonLabel={Liferay.Language.get('previous')}
			/>

			{selectChannelsModal.open && (
				<SelectChannelsModal
					autoSelectFilter={getChannelsAutoSelectFilter(dataSource)}
					groupId={groupId}
					initialItems={selectedItems}
					observer={selectChannelsModal.observer}
					onClose={() => selectChannelsModal.onOpenChange(false)}
					onSelect={setSelectedItems}
				/>
			)}
		</ClayForm>
	);
};

export {AssignIndividualsDataToPropertiesStep};
