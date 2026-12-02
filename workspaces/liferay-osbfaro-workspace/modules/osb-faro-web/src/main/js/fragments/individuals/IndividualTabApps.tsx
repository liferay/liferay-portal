import BundleRouter from 'route-middleware/BundleRouter';
import IndividualProfile, {
	IIndividualProfileContentArgs,
} from 'individual/profile/pages/IndividualProfile';
import PageApp, {IPageAppProps} from '../PageApp';
import React, {lazy} from 'react';

const AssociatedSegments = lazy(
	() => import('individual/profile/pages/AssociatedSegments')
);
const Details = lazy(() => import('individual/profile/pages/Details'));
const IndividualProfileCDP = lazy(
	() => import('individual/profile/pages/IndividualProfileCDP')
);
const InterestDetails = lazy(
	() => import('individual/profile/pages/InterestDetails')
);
const Interests = lazy(() => import('individual/profile/pages/Interests'));
const Overview = lazy(() => import('individual/profile/pages/Overview'));
const OverviewCDP = lazy(() => import('individual/profile/pages/OverviewCDP'));

function createIndividualTabApp(
	renderContent: (args: IIndividualProfileContentArgs) => React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<BundleRouter
				componentProps={{renderContent}}
				data={IndividualProfile}
			/>
		</PageApp>
	);
}

export const IndividualApp = createIndividualTabApp(
	({individual, ldpEnabled}) => (
		<BundleRouter
			componentProps={{individual}}
			data={ldpEnabled ? OverviewCDP : Overview}
		/>
	)
);

export const IndividualDetailsApp = createIndividualTabApp(
	({individual, ldpEnabled}) => (
		<BundleRouter
			componentProps={{individual}}
			data={ldpEnabled ? IndividualProfileCDP : Details}
		/>
	)
);

export const IndividualInterestApp = createIndividualTabApp(({individual}) => (
	<BundleRouter componentProps={{individual}} data={InterestDetails} />
));

export const IndividualInterestsApp = createIndividualTabApp(({individual}) => (
	<BundleRouter componentProps={{individual}} data={Interests} />
));

export const IndividualSegmentsApp = createIndividualTabApp(({individual}) => (
	<BundleRouter componentProps={{individual}} data={AssociatedSegments} />
));
