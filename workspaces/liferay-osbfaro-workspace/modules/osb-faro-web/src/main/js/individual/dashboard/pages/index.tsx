import * as breadcrumbs from 'shared/util/breadcrumbs';
import BasePage from 'shared/components/base-page';
import DownloadPDFReport from 'shared/components/download-report/DownloadPDFReport';
import Loading from 'shared/components/Loading';
import React, {Suspense} from 'react';
import {CSVType} from 'shared/components/download-report/utils';
import {DownloadStaticCSVReport} from 'shared/components/download-report/DownloadStaticCSVReport';
import {sub} from 'shared/util/lang';
import {useChannelContext} from 'shared/context/channel';
import {useDataSources} from 'shared/context/dataSources';
import {usePageConfig} from 'shared/context/pageConfig';

export const DISTRIBUTION_TAB_ID = 'distribution';

export const INTEREST_TAB_ID = 'interest';

export const INTERESTS_TAB_ID = 'interests';

export const KNOWN_INDIVIDUALS_TAB_ID = 'known-individuals';

export const OVERVIEW_TAB_ID = 'overview';

interface IDashboardProps {
	children: React.ReactNode;
	tabId: string;
}

const Dashboard: React.FC<IDashboardProps> = ({children, tabId}) => {
	const config = usePageConfig();

	const dataSourceStates = useDataSources();
	const {selectedChannel} = useChannelContext();
	const {channelId = '', groupId = ''} = config;

	return (
		<BasePage
			className="individuals-dashboard-root"
			documentTitle={Liferay.Language.get('individuals')}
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
				]}
				groupId={groupId}
			>
				<BasePage.Header.TitleSection
					title={Liferay.Language.get('individuals')}
				/>

				<BasePage.Header.NavBar />
			</BasePage.Header>

			{tabId === OVERVIEW_TAB_ID && (
				<BasePage.SubHeader>
					<div className="d-flex justify-content-end w-100">
						<DownloadPDFReport
							dateRangeDescription={
								sub(
									Liferay.Language.get(
										'only-select-a-date-range-if-you-want-to-modify-the-current-date-filter-for-the-x-report'
									),
									[Liferay.Language.get('active-individuals')]
								) as string
							}
							disabled={!!dataSourceStates.empty}
							subtitle={selectedChannel?.name}
							title={Liferay.Language.get(
								'individuals-dashboard'
							)}
						/>
					</div>
				</BasePage.SubHeader>
			)}

			{tabId === KNOWN_INDIVIDUALS_TAB_ID && (
				<BasePage.SubHeader>
					<div className="d-flex justify-content-end w-100">
						<DownloadStaticCSVReport
							disabled={!!dataSourceStates.empty}
							type={CSVType.Individual}
							typeLang={Liferay.Language.get('individuals')}
						/>
					</div>
				</BasePage.SubHeader>
			)}

			<Suspense fallback={<Loading />}>{children}</Suspense>
		</BasePage>
	);
};

export default Dashboard;
