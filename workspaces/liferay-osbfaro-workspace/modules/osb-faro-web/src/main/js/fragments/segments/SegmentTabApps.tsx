import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React, {lazy} from 'react';
import SegmentLinkRedirect from 'shared/components/SegmentLinkRedirect';
import SegmentProfile from 'segment/pages/SegmentProfile';
import {Segment} from 'shared/util/records';

const Distribution = lazy(() => import('segment/pages/Distribution'));
const InterestDetails = lazy(() => import('segment/pages/InterestDetails'));
const Interests = lazy(() => import('segment/pages/Interests'));
const Membership = lazy(() => import('segment/pages/Membership'));
const Overview = lazy(() => import('segment/pages/Overview'));
const OverviewRealTime = lazy(() => import('segment/pages/OverviewRealTime'));

interface ISegmentTabContentArgs {
	isBatch: boolean;
	segment: Segment;
}

function createSegmentTabApp(
	renderContent: (args: ISegmentTabContentArgs) => React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<SegmentLinkRedirect>
				<SegmentProfile renderContent={renderContent} />
			</SegmentLinkRedirect>
		</PageApp>
	);
}

export const SegmentApp = createSegmentTabApp(({isBatch, segment}) => (
	<BundleRouter
		componentProps={{segment}}
		data={isBatch ? Overview : OverviewRealTime}
	/>
));

export const SegmentDistributionApp = createSegmentTabApp(({segment}) => (
	<BundleRouter componentProps={{segment}} data={Distribution} />
));

export const SegmentInterestApp = createSegmentTabApp(({segment}) => (
	<BundleRouter componentProps={{segment}} data={InterestDetails} />
));

export const SegmentInterestsApp = createSegmentTabApp(({segment}) => (
	<BundleRouter
		componentProps={{segment}}
		data={Interests}
		destructured={false}
	/>
));

export const SegmentMembershipApp = createSegmentTabApp(({segment}) => (
	<BundleRouter componentProps={{segment}} data={Membership} />
));
