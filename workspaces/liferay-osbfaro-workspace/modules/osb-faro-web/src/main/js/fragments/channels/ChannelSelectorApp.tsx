import AppProviders from '../../AppProviders';
import ChannelsMenu from 'shared/components/channels-menu';
import React, {useState} from 'react';
import {buildConfig} from 'shared/util/config';
import {IPageAppProps} from '../PageApp';
import {PageConfigProvider} from 'shared/context/pageConfig';

const ChannelSelectorApp: React.FC<IPageAppProps> = ({
	channelId,
	channels,
	currentUser,
	friendlyURL,
	groupId,
	ldpEnabled,
	pageURLs,
	params,
	signOutURL,
}) => {
	const [config] = useState(() =>
		buildConfig({
			channelId,
			channels,
			currentUser,
			friendlyURL,
			groupId,
			ldpEnabled,
			pageURLs,
			params,
			signOutURL,
		})
	);

	return (
		<PageConfigProvider config={config}>
			<AppProviders>
				<ChannelsMenu
					channels={channels ?? []}
					className="c-mb-3 c-mt-0 c-px-3"
					defaultChannelId={channelId}
					groupId={groupId}
				/>
			</AppProviders>
		</PageConfigProvider>
	);
};

export default ChannelSelectorApp;
