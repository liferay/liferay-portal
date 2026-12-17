import * as breadcrumbs from 'shared/util/breadcrumbs';
import BasePage from 'settings/components/base-page/BasePage';
import ClayAlert, {DisplayType} from '@clayui/alert';
import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import ClayLink from '@clayui/link';
import React, {useEffect, useRef, useState} from 'react';
import URLConstants from 'shared/util/url-constants';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {AssignedPropertiesTable} from '../AssignedPropertiesTable';
import {Card} from 'shared/components/revamping/Card';
import {ClayInput} from '@clayui/form';
import {CopyInputValue} from '../CopyInputValue';
import {DataSource} from 'shared/util/records';
import {DataSourceEditableTitle} from '../data-source/DataSourceEditableTitle';
import {DataSourceStatuses} from 'shared/util/constants';
import {Entity} from '../3rd-party-connector/types';
import {
	fetch,
	fetchChannelsMetric,
	fetchToken,
	updateLiferay,
} from 'shared/api/data-source';
import {getDataSourceDisplayObject} from 'shared/util/data-sources';
import {getLiferayConfiguredEntities} from '../data-source/configuredEntities';
import {ReviewSyncedDataFragment} from './ReviewSyncedDataFragment';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {useDisconnectDataSource} from '../data-source/utils';
import {useRequest} from 'shared/hooks/useRequest';
import {usePageConfig} from 'shared/context/pageConfig';

const TIMEOUT_INTERVAL = 5000;

interface ILiferayeOverviewProps {
	dataSource: DataSource;
}

const LiferayOverview: React.FC<ILiferayeOverviewProps> = ({
	dataSource: initialDataSource,
}) => {
	const config = usePageConfig();

	const [dataSource, setDataSource] = useState(initialDataSource);
	const [, setLoading] = useState(false);
	const {
		currentUser,
		groupId = '',
		ldpEnabled,
		params: {id = ''},
	} = config;

	const isAdmin = currentUser.isAdmin();
	const [token, setToken] = useState('');
	const isPollingRef = useRef(false);

	const {display, label} = getDataSourceDisplayObject(dataSource);

	type Alert = {
		displayType: DisplayType;
		message: string;
	};

	const [alert, setAlert] = useState<Alert>({
		displayType: 'success',
		message: '',
	});

	const dataSourceActive = dataSource.status === DataSourceStatuses.Active;

	const configuredEntities = getLiferayConfiguredEntities(dataSource);

	const individualsConfigured = configuredEntities[Entity.Individuals];
	const sitesConfigured = configuredEntities[Entity.Sites];

	const {disconnectModal, handleDisconnect} = useDisconnectDataSource({
		groupId,
		id,
		onSubmit: async () => {
			await handleUpdateDataSource();
		},
	});

	const handleUpdateDataSource = async () => {
		try {
			setLoading(true);

			const newDataSource = await fetch({
				groupId,
				id,
			});

			setDataSource(new DataSource(newDataSource));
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
	};

	useEffect(() => {
		const alert: Alert = {
			displayType: 'success',
			message: ldpEnabled
				? Liferay.Language.get(
						'you-have-successfully-authenticated-your-token-with-liferay-data-platform.-you-can-now-select-the-data-to-sync'
					)
				: Liferay.Language.get(
						'you-have-successfully-authenticated-your-token-with-liferay-analytics-cloud.-you-can-now-select-the-data-to-sync'
					),
		};

		if (!dataSourceActive) {
			alert.displayType = 'warning';

			alert.message = sub(
				isAdmin
					? Liferay.Language.get(
							'the-data-source-is-disconnected.-data-is-no-longer-being-synced-from-x,-but-you-can-reconnect-to-resume-syncing'
						)
					: Liferay.Language.get(
							'the-data-source-is-disconnected.-data-is-no-longer-being-synced-from-x'
						),
				[Liferay.Language.get('liferay-dxp')]
			) as string;
		}
		else if (sitesConfigured || individualsConfigured) {
			alert.message = Liferay.Language.get(
				'all-data-coming-from-this-data-source-is-up-to-date.-there-are-no-errors-to-report'
			);
		}

		setAlert(alert);
	}, [
		ldpEnabled,
		dataSourceActive,
		individualsConfigured,
		isAdmin,
		sitesConfigured,
	]);

	let _tokenRequest: ReturnType<typeof setTimeout> | undefined;

	const getNextToken = async (prevToken?: string, hasFailed = false) => {
		try {
			const nextToken = await fetchToken(groupId, id);

			if (!isPollingRef.current) {
				return;
			}

			if (!prevToken) {
				setToken(nextToken);
			}

			if (!prevToken || prevToken === nextToken) {
				_tokenRequest = setTimeout(
					() => getNextToken(nextToken),
					TIMEOUT_INTERVAL
				);
			}
			else {
				handleUpdateDataSource();
			}
		}
		catch (error) {
			if (!isPollingRef.current) {
				return;
			}

			if (!prevToken && !hasFailed) {
				addAlert({
					alertType: Alert.Types.Error,
					message: Liferay.Language.get(
						'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
					),
					timeout: false,
				});
			}

			_tokenRequest = setTimeout(
				() => getNextToken(prevToken, true),
				TIMEOUT_INTERVAL
			);
		}
	};

	useEffect(() => {
		if (!dataSourceActive && isAdmin) {
			isPollingRef.current = true;

			getNextToken();
		}

		return () => {
			isPollingRef.current = false;

			clearTimeout(_tokenRequest);
		};
	}, [dataSourceActive, isAdmin]);

	const {data: channelsMetric} = useRequest({
		dataSourceFn: fetchChannelsMetric,
		variables: {groupId, id},
	});

	return (
		<BasePage
			breadcrumbItems={[
				breadcrumbs.getDataSources(config),
				breadcrumbs.getDataSourceName(
					{
						active: true,
						label: dataSource.name || '',
					},
					config
				),
			]}
			documentTitle={Liferay.Language.get('configure-data-source')}
		>
			<DataSourceEditableTitle
				dataSource={dataSource}
				displayType={display}
				editable={isAdmin}
				groupId={groupId}
				label={label}
				onUpdateName={async (name: string) => {
					await updateLiferay({groupId, id, name} as any);

					await handleUpdateDataSource();
				}}
			/>

			<Card title={Liferay.Language.get('authentication')}>
				<div className="mb-4">
					<Card.SubHeader
						title={Liferay.Language.get('connection-status')}
					/>

					{alert && (
						<ClayAlert displayType={alert.displayType as any}>
							{alert.message}
						</ClayAlert>
					)}

					{!dataSourceActive && !isAdmin && (
						<ClayAlert displayType="info">
							{Liferay.Language.get(
								'contact-a-workspace-administrator-to-get-the-token-and-reconnect-this-data-source'
							)}
						</ClayAlert>
					)}

					{!dataSourceActive && isAdmin && (
						<>
							<div className="mb-4">
								<Text color="secondary" size={4}>
									{ldpEnabled
										? Liferay.Language.get(
												'to-reestablish-the-connection-between-the-liferay-dxp-instance-and-liferay-data-platform,-copy-the-token-below-and-go-to-dxp-instance-settings-liferay-data-platform-to-continue-the-data-source-configuration'
											)
										: Liferay.Language.get(
												'to-reestablish-the-connection-between-the-liferay-dxp-instance-and-liferay-analytics-cloud,-copy-the-token-below-and-go-to-dxp-instance-settings-analytics-cloud-to-continue-the-data-source-configuration'
											)}
								</Text>

								<ClayLink
									className="ml-1"
									href={URLConstants.HelpConnectDxp}
									key="DOCUMENTATION"
									target="_blank"
								>
									{Liferay.Language.get(
										'learn-more-about-data-sources'
									)}
								</ClayLink>
							</div>

							<label htmlFor="token">
								<Text weight="semi-bold">
									{ldpEnabled
										? Liferay.Language.get(
												'liferay-data-platform-token'
											)
										: Liferay.Language.get(
												'analytics-cloud-token'
											)}
								</Text>

								<div>
									<Text color="secondary" weight="normal">
										{Liferay.Language.get(
											'copy-this-token-to-the-dxp-instance-you-would-like-to-connect'
										)}
									</Text>
								</div>
							</label>

							<CopyInputValue disabled={false} value={token} />
						</>
					)}
				</div>

				<div className="mb-4">
					<Card.SubHeader
						title={Liferay.Language.get('data-source-details')}
					/>

					<ClayInput.Group className="d-flex mt-3">
						<ClayInput.GroupItem className="mr-3" shrink>
							<label htmlFor="dataSourceType">
								{Liferay.Language.get('data-source-type')}
							</label>

							<ClayInput
								readOnly
								type="text"
								value={Liferay.Language.get('liferay-portal')}
							/>
						</ClayInput.GroupItem>

						<ClayInput.GroupItem className="ml-0" shrink>
							<label htmlFor="dataSourceId">
								{Liferay.Language.get('data-source-id')}
							</label>

							<ClayInput
								readOnly
								type="text"
								value={dataSource.id}
							/>
						</ClayInput.GroupItem>
					</ClayInput.Group>
				</div>

				{isAdmin && dataSourceActive && (
					<ClayButton
						aria-label={Liferay.Language.get(
							'disconnect-data-source'
						)}
						displayType="danger"
						onClick={handleDisconnect}
						outline
						size="sm"
					>
						<ClayIcon className="mr-2" symbol="logout" />

						{Liferay.Language.get('disconnect-data-source')}
					</ClayButton>
				)}
			</Card>

			<Card title={Liferay.Language.get('synced-data')}>
				<ReviewSyncedDataFragment
					channelsMetric={channelsMetric}
					contactsSelected={individualsConfigured}
					sitesSelected={sitesConfigured}
				/>
			</Card>

			<Card
				innerPadding={false}
				title={Liferay.Language.get('assigned-properties')}
			>
				<AssignedPropertiesTable
					customColumns={[
						{
							accessor: 'groupsCount',
							className: 'text-right',
							label: Liferay.Language.get('sites'),
							sortable: false,
						},
						{
							accessor: 'individualDataSourcesCount',
							className: 'text-right',
							label: Liferay.Language.get('individuals'),
							sortable: false,
						},
					]}
					dataSource={dataSource}
					handleUpdateDataSource={handleUpdateDataSource}
					updateDataSourceFn={
						updateLiferay as (params: {
							[key: string]: any;
						}) => Promise<any>
					}
				/>
			</Card>

			{disconnectModal}
		</BasePage>
	);
};

export default LiferayOverview;
