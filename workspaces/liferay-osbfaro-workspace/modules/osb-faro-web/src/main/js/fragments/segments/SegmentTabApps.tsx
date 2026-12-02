import BundleRouter from 'route-middleware/BundleRouter';
import PageApp, {IPageAppProps} from '../PageApp';
import React, {lazy} from 'react';
import SegmentProfile, {
	DISTRIBUTION_TAB_ID,
	INTERESTS_TAB_ID,
	INTEREST_TAB_ID,
	MEMBERSHIP_TAB_ID,
	OVERVIEW_TAB_ID,
} from 'segment/pages/SegmentProfile';
import SegmentLinkRedirect from 'shared/components/SegmentLinkRedirect';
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
	tabId: string,
	renderContent: (args: ISegmentTabContentArgs) => React.ReactNode
): React.FC<IPageAppProps> {
	return (props) => (
		<PageApp {...props}>
			<SegmentLinkRedirect>
				<SegmentProfile renderContent={renderContent} tabId={tabId} />
			</SegmentLinkRedirect>
		</PageApp>
	);
}

export const SegmentApp = createSegmentTabApp(
	OVERVIEW_TAB_ID,
	({isBatch, segment}) => (
		<BundleRouter
			componentProps={{segment}}
			data={isBatch ? Overview : OverviewRealTime}
		/>
	)
);

export const SegmentDistributionApp = createSegmentTabApp(
	DISTRIBUTION_TAB_ID,
	({segment}) => (
		<BundleRouter componentProps={{segment}} data={Distribution} />
	)
);

export const SegmentInterestApp = createSegmentTabApp(
	INTEREST_TAB_ID,
	({segment}) => (
		<BundleRouter componentProps={{segment}} data={InterestDetails} />
	)
);

export const SegmentInterestsApp = createSegmentTabApp(
	INTERESTS_TAB_ID,
	({segment}) => (
		<BundleRouter
			componentProps={{segment}}
			data={Interests}
			destructured={false}
		/>
	)
);

export const SegmentMembershipApp = createSegmentTabApp(
	MEMBERSHIP_TAB_ID,
	({segment}) => <BundleRouter componentProps={{segment}} data={Membership} />
);
