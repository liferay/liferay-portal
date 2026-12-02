import AssetDashboard, {
	ACCOUNTS_TAB_ID,
	KNOWN_INDIVIDUALS_TAB_ID,
	OVERVIEW_TAB_ID,
} from 'assets/pages/Dashboard';
import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React from 'react';

function createAssetTabApp(tabId: string): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<BundleRouter
				componentProps={{tabId}}
				data={AssetDashboard}
				destructured={false}
			/>
		</PageApp>
	);
}

export const AssetAccountsApp = createAssetTabApp(ACCOUNTS_TAB_ID);

export const AssetApp = createAssetTabApp(OVERVIEW_TAB_ID);

export const AssetKnownIndividualsApp = createAssetTabApp(
	KNOWN_INDIVIDUALS_TAB_ID
);
