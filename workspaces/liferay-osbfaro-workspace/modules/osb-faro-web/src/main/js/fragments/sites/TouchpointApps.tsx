import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React, {lazy} from 'react';
import TouchpointProfile, {
	ACCOUNTS_TAB_ID,
	KNOWN_INDIVIDUALS_TAB_ID,
	OVERVIEW_TAB_ID,
	PATH_TAB_ID,
} from 'sites/touchpoints/pages/TouchpointProfile';
import {RangeSelectors} from 'shared/types';

const Accounts = lazy(() => import('sites/touchpoints/pages/Accounts'));
const KnownIndividuals = lazy(
	() => import('sites/touchpoints/pages/KnownIndividuals')
);
const PagePath = lazy(() => import('sites/touchpoints/pages/PagePath'));
const TouchpointOverviewPage = lazy(
	() => import('sites/touchpoints/pages/TouchpointOverviewPage')
);

interface ITouchpointContentArgs {
	pathRangeSelectors: RangeSelectors;
}

function createTouchpointApp(
	tabId: string,
	renderContent: (args: ITouchpointContentArgs) => React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<BundleRouter
				componentProps={{renderContent, tabId}}
				data={TouchpointProfile}
				destructured={false}
			/>
		</PageApp>
	);
}

export const PageAccountsApp = createTouchpointApp(ACCOUNTS_TAB_ID, () => (
	<BundleRouter data={Accounts} destructured={false} />
));

export const PageKnownIndividualsApp = createTouchpointApp(
	KNOWN_INDIVIDUALS_TAB_ID,
	() => <BundleRouter data={KnownIndividuals} destructured={false} />
);

export const PageOverviewApp = createTouchpointApp(OVERVIEW_TAB_ID, () => (
	<BundleRouter data={TouchpointOverviewPage} destructured={false} />
));

export const PagePathApp = createTouchpointApp(
	PATH_TAB_ID,
	({pathRangeSelectors}) => (
		<BundleRouter
			componentProps={{rangeSelectors: pathRangeSelectors}}
			data={PagePath}
			destructured={false}
		/>
	)
);
