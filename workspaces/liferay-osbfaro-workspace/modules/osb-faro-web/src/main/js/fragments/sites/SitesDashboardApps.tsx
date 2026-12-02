import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React, {lazy} from 'react';
import SitesDashboard, {IDashboardContentArgs} from 'sites/pages';

const InterestDetails = lazy(() => import('sites/pages/InterestDetails'));
const Interests = lazy(() => import('sites/pages/Interests'));
const Overview = lazy(() => import('sites/pages/Overview'));
const SearchTermsPage = lazy(() => import('sites/pages/SearchTermsPage'));
const Touchpoints = lazy(() => import('sites/pages/Touchpoints'));

function createSitesDashboardApp(
	renderContent: (args: IDashboardContentArgs) => React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<BundleRouter
				componentProps={{renderContent}}
				data={SitesDashboard}
				destructured={false}
			/>
		</PageApp>
	);
}

export const PagesApp = createSitesDashboardApp(() => (
	<BundleRouter data={Touchpoints} destructured={false} />
));

export const SearchTermsApp = createSitesDashboardApp(() => (
	<BundleRouter data={SearchTermsPage} destructured={false} />
));

export const SiteInterestApp = createSitesDashboardApp(() => (
	<BundleRouter data={InterestDetails} destructured={false} />
));

export const SiteInterestsApp = createSitesDashboardApp(() => (
	<BundleRouter data={Interests} destructured={false} />
));

export const SitesApp = createSitesDashboardApp(({channelName}) => (
	<BundleRouter
		componentProps={{channelName}}
		data={Overview}
		destructured={false}
	/>
));
