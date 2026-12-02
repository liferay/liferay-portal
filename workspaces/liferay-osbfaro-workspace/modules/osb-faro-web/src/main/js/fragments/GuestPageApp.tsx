import AppProviders from '../AppProviders';
import AppShell from '../AppShell';
import React, {useState} from 'react';
import {PageConfigProvider} from 'shared/context/pageConfig';
import {buildConfig} from 'shared/util/config';

export interface IGuestPageAppProps {
	currentUser: {[key: string]: unknown};
	friendlyURL: string;
	ldpEnabled?: boolean;
	pageURLs: {[friendlyURL: string]: string};
	params?: {[name: string]: string | undefined} | null;
	signOutURL: string;
}

const GuestPageApp: React.FC<
	IGuestPageAppProps & {children: React.ReactNode}
> = ({
	children,
	currentUser,
	friendlyURL,
	ldpEnabled,
	pageURLs,
	params,
	signOutURL,
}) => {
	const [config] = useState(() =>
		buildConfig({
			currentUser,
			friendlyURL,
			ldpEnabled,
			pageURLs,
			params,
			signOutURL,
		})
	);

	return (
		<PageConfigProvider config={config}>
			<AppProviders>
				<AppShell>{children}</AppShell>
			</AppProviders>
		</PageConfigProvider>
	);
};

export default GuestPageApp;
