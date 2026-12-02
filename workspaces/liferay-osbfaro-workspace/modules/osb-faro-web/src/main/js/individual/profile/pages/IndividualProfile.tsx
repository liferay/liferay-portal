import * as API from 'shared/api';
import * as breadcrumbs from 'shared/util/breadcrumbs';
import BasePage from 'shared/components/base-page';
import DownloadCSVReport from 'shared/components/download-report/DownloadCSVReport';
import Loading from 'shared/components/Loading';
import React, {Suspense, useContext} from 'react';
import {buildHeaderSubtitle, IndividualHeaderData} from './utils/utils';
import {ChannelContext} from 'shared/context/channel';
import {compose, withIndividual} from 'shared/hoc';
import {CSVType} from 'shared/components/download-report/utils';
import {useDataSources} from 'shared/context/dataSources';
import {useRequest} from 'shared/hooks/useRequest';
import {usePageConfig} from 'shared/context/pageConfig';

interface IIndividual {
	id: string;
	name?: string;
	toJS: () => IndividualHeaderData;
}

export const DETAILS_TAB_ID = 'details';

export const INTEREST_TAB_ID = 'interest';

export const INTERESTS_TAB_ID = 'interests';

export const OVERVIEW_TAB_ID = 'overview';

export const SEGMENTS_TAB_ID = 'segments';

export interface IIndividualProfileContentArgs {
	individual: IIndividual;
	ldpEnabled: boolean;
}

interface IIndividualProfileProps {
	channelId: string;
	groupId: string;
	individual: IIndividual;
	renderContent: (args: IIndividualProfileContentArgs) => React.ReactNode;
	tabId: string;
}

const IndividualProfile: React.FC<IIndividualProfileProps> = ({
	channelId,
	groupId,
	individual,
	renderContent,
	tabId,
}) => {
	const config = usePageConfig();

	const {ldpEnabled} = config;

	const dataSourceStates = useDataSources();

	const {selectedChannel} = useContext(ChannelContext);

	const entityName = individual.name || Liferay.Language.get('unknown');

	const {data: dataSourceData} = useRequest({
		dataSourceFn: API.dataSource.search,
		variables: {
			delta: 1,
			groupId,
		},
	});

	return (
		<BasePage
			className={tabId === OVERVIEW_TAB_ID ? 'overview-root' : undefined}
			documentTitle={`${entityName} - ${Liferay.Language.get(
				'individuals'
			)}`}
		>
			<BasePage.Header
				breadcrumbs={[
					breadcrumbs.getHome(
						{
							channelId,
							groupId,
							label: selectedChannel && selectedChannel.name,
						},
						config
					),
					breadcrumbs.getIndividuals({ldpEnabled}, config),
					breadcrumbs.getEntityName({label: entityName}),
				]}
				groupId={groupId}
			>
				<BasePage.Header.TitleSection
					subtitle={buildHeaderSubtitle(individual.toJS(), config)}
					title={entityName}
				/>

				<BasePage.Header.NavBar />
			</BasePage.Header>

			{tabId === OVERVIEW_TAB_ID && dataSourceData?.total > 0 && (
				<BasePage.SubHeader>
					<div className="d-flex justify-content-end w-100">
						<DownloadCSVReport
							disabled={!!dataSourceStates.empty}
							individualId={individual.id}
							type={CSVType.Event}
							typeLang={Liferay.Language.get('events')}
						/>
					</div>
				</BasePage.SubHeader>
			)}

			<BasePage.Body>
				<Suspense fallback={<Loading />}>
					{renderContent({individual, ldpEnabled})}
				</Suspense>
			</BasePage.Body>
		</BasePage>
	);
};

export default compose(withIndividual)(IndividualProfile);
