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
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {useModal} from '@clayui/modal';
import {useWizardPage} from 'settings/components/base-page/WizardPageContext';
import {WizardPageButtonGroup} from 'settings/components/base-page/WizardPageButtonGroup';
import {usePageConfig} from 'shared/context/pageConfig';
import {setUriQueryValues} from 'shared/util/url';

interface IAssignIndividualsDataToPropertiesStepProps {
	createDataSourceFn?: (params: {[key: string]: any}) => Promise<any>;

	onCancel?: () => void;
	onPrev: () => void;
	onSubmit: (dataSource: DataSource) => void;
	updateDataSourceFn: (params: {[key: string]: any}) => Promise<any>;
}

const AssignIndividualsDataToPropertiesStep = ({
	createDataSourceFn,
	onCancel,
	onPrev,
	onSubmit,
	updateDataSourceFn,
}: IAssignIndividualsDataToPropertiesStepProps) => {
	const {dataSourceURL, groupId = ''} = usePageConfig();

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

				if (!dataSource && !createDataSourceFn) {
					return;
				}

				try {
					setLoading(true);

					const channelsConfiguration = {
						channels: selectedItems.map((channelId) => ({
							channelId,
							enabled: true,
						})),
						enableAllChannels: allChannelsSelected,
					};

					if (dataSource) {
						await updateDataSourceFn({
							channelsConfiguration,
							groupId,
							id: dataSource.id,
						});

						onSubmit(dataSource);

						Liferay.Util.navigate(
							setUriQueryValues(
								{id: dataSource.id},
								dataSourceURL
							)
						);
					}
					else if (createDataSourceFn) {
						const createdDataSource = await createDataSourceFn({
							channelsConfiguration,
							groupId,
						});

						onSubmit(createdDataSource);

						Liferay.Util.navigate(
							setUriQueryValues(
								{id: createdDataSource.id},
								dataSourceURL
							)
						);
					}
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
				onCancel={onCancel ?? onPrev}
				prevButtonLabel={
					onCancel
						? Liferay.Language.get('cancel')
						: Liferay.Language.get('previous')
				}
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
