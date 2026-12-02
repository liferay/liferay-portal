import BundleRouter from 'route-middleware/BundleRouter';
import IndividualsDashboard, {
	DISTRIBUTION_TAB_ID,
	INTERESTS_TAB_ID,
	INTEREST_TAB_ID,
	KNOWN_INDIVIDUALS_TAB_ID,
	OVERVIEW_TAB_ID,
} from 'individual/dashboard/pages';
import IndividualsDashboardCDP from 'individual/dashboard/pages/IndividualsDashboardCDP';
import PageApp, {IPageAppProps} from '../PageApp';
import React, {lazy} from 'react';
import {LDPElement} from 'shared/components/LDPElement';

const Distribution = lazy(
	() => import('individual/dashboard/pages/Distribution')
);
const InterestDetails = lazy(
	() => import('individual/dashboard/pages/InterestDetails')
);
const Interests = lazy(() => import('individual/dashboard/pages/Interests'));
const KnownIndividuals = lazy(
	() => import('individual/dashboard/pages/KnownIndividuals')
);
const Overview = lazy(() => import('individual/dashboard/pages/Overview'));

function createIndividualsDashboardApp(
	tabId: string,
	content: React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<LDPElement
				fallback={
					<IndividualsDashboard tabId={tabId}>
						{content}
					</IndividualsDashboard>
				}
			>
				<IndividualsDashboardCDP />
			</LDPElement>
		</PageApp>
	);
}

export const IndividualsApp = createIndividualsDashboardApp(
	OVERVIEW_TAB_ID,
	<BundleRouter data={Overview} destructured={false} />
);

export const IndividualsDistributionApp = createIndividualsDashboardApp(
	DISTRIBUTION_TAB_ID,
	<BundleRouter data={Distribution} />
);

export const IndividualsInterestApp = createIndividualsDashboardApp(
	INTEREST_TAB_ID,
	<BundleRouter data={InterestDetails} destructured={false} />
);

export const IndividualsInterestsApp = createIndividualsDashboardApp(
	INTERESTS_TAB_ID,
	<BundleRouter data={Interests} destructured={false} />
);

export const KnownIndividualsApp = createIndividualsDashboardApp(
	KNOWN_INDIVIDUALS_TAB_ID,
	<BundleRouter data={KnownIndividuals} />
);
