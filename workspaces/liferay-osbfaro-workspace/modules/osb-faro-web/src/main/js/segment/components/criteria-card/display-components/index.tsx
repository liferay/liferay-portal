import AccountDisplay from './AccountDisplay';
import BehaviorDisplay from './BehaviorDisplay';
import CampaignDisplay from './CampaignDisplay';
import EventDisplay from './EventDisplay';
import IndividualActivityDisplay from './IndividualActivityDisplay';
import IndividualDisplay from './IndividualDisplay';
import InterestDisplay from './InterestDisplay';
import OrganizationDisplay from './OrganizationDisplay';
import React from 'react';
import SearchTermDisplay from './SearchTermDisplay';
import SessionDisplay from './SessionDisplay';
import {getRemoteCriterionTypeByPropertyKey} from 'segment/segment-editor/dynamic/criterion-types/registry';
import {IDisplayComponentProps} from '../types';

const NON_REMOTE_DISPLAYS: Record<string, React.ComponentType<any>> = {
	account: AccountDisplay,
	campaign: CampaignDisplay,
	event: EventDisplay,
	individual: IndividualDisplay,
	'individual-activity': IndividualActivityDisplay,
	interest: InterestDisplay,
	organization: OrganizationDisplay,
	'search-term': SearchTermDisplay,
	session: SessionDisplay,
	web: BehaviorDisplay,
};

const DisplayComponent: React.FC<IDisplayComponentProps> = ({
	criterion,
	property,
	segmentCategory,
	segmentType,
}) => {
	const Display = (getRemoteCriterionTypeByPropertyKey(property.propertyKey)
		?.DisplayComponent ??
		NON_REMOTE_DISPLAYS[property.propertyKey] ??
		IndividualDisplay) as React.FC<IDisplayComponentProps>;

	return (
		<Display
			criterion={criterion}
			property={property}
			segmentCategory={segmentCategory}
			segmentType={segmentType}
		/>
	);
};

export default DisplayComponent;
