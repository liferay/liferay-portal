import Card from 'shared/components/Card';
import ClayLabel from '@clayui/label';
import CriteriaView from './CriteriaView';
import Panel from '@clayui/panel';
import React, {useContext, useEffect, useMemo} from 'react';
import {extractRemoteCriterionEntries} from 'segment/segment-editor/dynamic/criterion-types/extract';
import {ReferencedObjectsContext} from 'segment/segment-editor/dynamic/context/referencedObjects';
import {ReportContainer} from 'shared/components/download-report/DownloadPDFReport';
import {SegmentCategories, SegmentTypes} from 'shared/util/constants';
import {translateQueryToCriteria} from 'segment/segment-editor/dynamic/utils/odata';
import {useIndividualActivityTypeProperties} from 'segment/segment-editor/dynamic/criteria-sidebar/useIndividualActivityTypeProperties';

interface ICriteriaCardProps {
	channelId?: string;
	criteriaString: string;
	groupId?: string;
	includeAnonymousUsers: boolean;
	segmentCategory?: SegmentCategories;
	segmentType: SegmentTypes;
	sequential: boolean;
	timeZoneId: string;
}

const CriteriaCard: React.FC<ICriteriaCardProps> = ({
	channelId,
	criteriaString,
	groupId,
	includeAnonymousUsers,
	segmentCategory,
	segmentType,
	sequential,
	timeZoneId,
}) => {
	const _criteriaViewRef = React.createRef<HTMLDivElement>();

	const {addProperty} = useContext(ReferencedObjectsContext);

	const criteria = useMemo(
		() => translateQueryToCriteria(criteriaString),
		[criteriaString]
	);

	useIndividualActivityTypeProperties({channelId, criteria});

	useEffect(() => {
		if (!channelId || !groupId || !addProperty) {
			return;
		}

		extractRemoteCriterionEntries(criteria).forEach(
			({criterionType, id, name}) => {
				addProperty(criterionType.createProperty({id, name}));
			}
		);
	}, [channelId, groupId, criteria]);

	return (
		<Card reportContainer={ReportContainer.SegmentCriteriaCard}>
			<Panel
				className="card-root"
				collapsable
				defaultExpanded
				displayTitle={
					<Panel.Title className="card-title">
						{Liferay.Language.get('segment-criteria')}
					</Panel.Title>
				}
			>
				<Panel.Body className="criteria-card-root">
					{includeAnonymousUsers && (
						<ClayLabel displayType="info" inverse size="lg">
							{Liferay.Language.get(
								'includes-anonymous-individuals'
							)}
						</ClayLabel>
					)}

					{segmentType === SegmentTypes.RealTime && sequential && (
						<ClayLabel displayType="info" inverse size="lg">
							{Liferay.Language.get('sequential-events')}
						</ClayLabel>
					)}

					{criteria && (
						<CriteriaView
							criteria={criteria}
							ref={_criteriaViewRef}
							segmentCategory={segmentCategory}
							segmentType={segmentType}
							sequential={sequential}
							timeZoneId={timeZoneId}
						/>
					)}
				</Panel.Body>
			</Panel>
		</Card>
	);
};

export default CriteriaCard;
