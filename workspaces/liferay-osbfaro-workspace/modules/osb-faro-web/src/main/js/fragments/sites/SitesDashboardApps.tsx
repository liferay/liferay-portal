import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React, {lazy} from 'react';
import SitesDashboard, {
	IDashboardContentArgs,
	INTERESTS_TAB_ID,
	INTEREST_TAB_ID,
	OVERVIEW_TAB_ID,
	PAGES_TAB_ID,
	SEARCH_TERMS_TAB_ID,
} from 'sites/pages';

const InterestDetails = lazy(() => import('sites/pages/InterestDetails'));
const Interests = lazy(() => import('sites/pages/Interests'));
const Overview = lazy(() => import('sites/pages/Overview'));
const SearchTermsPage = lazy(() => import('sites/pages/SearchTermsPage'));
const Touchpoints = lazy(() => import('sites/pages/Touchpoints'));

function createSitesDashboardApp(
	tabId: string,
	renderContent: (args: IDashboardContentArgs) => React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<BundleRouter
				componentProps={{renderContent, tabId}}
				data={SitesDashboard}
				destructured={false}
			/>
		</PageApp>
	);
}

export const PagesApp = createSitesDashboardApp(PAGES_TAB_ID, () => (
	<BundleRouter data={Touchpoints} destructured={false} />
));

export const SearchTermsApp = createSitesDashboardApp(
	SEARCH_TERMS_TAB_ID,
	() => <BundleRouter data={SearchTermsPage} destructured={false} />
);

export const SiteInterestApp = createSitesDashboardApp(INTEREST_TAB_ID, () => (
	<BundleRouter data={InterestDetails} destructured={false} />
));

export const SiteInterestsApp = createSitesDashboardApp(
	INTERESTS_TAB_ID,
	() => <BundleRouter data={Interests} destructured={false} />
);

export const SitesApp = createSitesDashboardApp(
	OVERVIEW_TAB_ID,
	({channelName}) => (
		<BundleRouter
			componentProps={{channelName}}
			data={Overview}
			destructured={false}
		/>
	)
);
