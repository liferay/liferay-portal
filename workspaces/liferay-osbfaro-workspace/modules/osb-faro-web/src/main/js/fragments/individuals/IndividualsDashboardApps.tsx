import BundleRouter from 'route-middleware/BundleRouter';
import IndividualsDashboard from 'individual/dashboard/pages';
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
	content: React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<LDPElement
				fallback={
					<IndividualsDashboard>{content}</IndividualsDashboard>
				}
			>
				<IndividualsDashboardCDP />
			</LDPElement>
		</PageApp>
	);
}

export const IndividualsApp = createIndividualsDashboardApp(
	<BundleRouter data={Overview} destructured={false} />
);

export const IndividualsDistributionApp = createIndividualsDashboardApp(
	<BundleRouter data={Distribution} />
);

export const IndividualsInterestApp = createIndividualsDashboardApp(
	<BundleRouter data={InterestDetails} destructured={false} />
);

export const IndividualsInterestsApp = createIndividualsDashboardApp(
	<BundleRouter data={Interests} destructured={false} />
);

export const KnownIndividualsApp = createIndividualsDashboardApp(
	<BundleRouter data={KnownIndividuals} />
);
