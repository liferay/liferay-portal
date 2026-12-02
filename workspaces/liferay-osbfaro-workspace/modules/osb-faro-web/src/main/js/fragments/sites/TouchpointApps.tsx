import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React, {lazy} from 'react';
import TouchpointProfile from 'sites/touchpoints/pages/TouchpointProfile';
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
	renderContent: (args: ITouchpointContentArgs) => React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<BundleRouter
				componentProps={{renderContent}}
				data={TouchpointProfile}
				destructured={false}
			/>
		</PageApp>
	);
}

export const PageAccountsApp = createTouchpointApp(() => (
	<BundleRouter data={Accounts} destructured={false} />
));

export const PageKnownIndividualsApp = createTouchpointApp(() => (
	<BundleRouter data={KnownIndividuals} destructured={false} />
));

export const PageOverviewApp = createTouchpointApp(() => (
	<BundleRouter data={TouchpointOverviewPage} destructured={false} />
));

export const PagePathApp = createTouchpointApp(({pathRangeSelectors}) => (
	<BundleRouter
		componentProps={{rangeSelectors: pathRangeSelectors}}
		data={PagePath}
		destructured={false}
	/>
));
