import * as breadcrumbs from 'shared/util/breadcrumbs';
import AccountDropdown from 'shared/components/AccountDropdown';
import BasePage from 'shared/components/base-page';
import ClayLink from '@clayui/link';
import DownloadCSVReport from 'shared/components/download-report/DownloadCSVReport';
import DownloadPDFReport from 'shared/components/download-report/DownloadPDFReport';
import ExperienceDropdown from '../components/ExperienceDropdown';
import getCN from 'classnames';
import Loading from 'shared/components/Loading';
import PropTypes from 'prop-types';
import React, {Suspense, useEffect, useState} from 'react';
import SegmentDropdown from 'shared/components/SegmentDropdown';
import TextTruncate from 'shared/components/TextTruncate';
import {CSVType} from 'shared/components/download-report/utils';
import {DropdownRangeKey} from 'shared/components/dropdown-range-key/DropdownRangeKey';
import {getSafeDecodedURIComponent, getSafeTouchpoint} from 'shared/util/util';
import {pickBy} from 'lodash';
import {removeUriQueryParam, setUriQueryValues} from 'shared/util/url';
import {useAccountFilter} from 'shared/hooks/useAccountFilter';
import {useChannelContext} from 'shared/context/channel';
import {useDataSources} from 'shared/context/dataSources';
import {getAPIRangeParams} from 'shared/hooks/useRangeQueryValues';
import {useQueryRangeSelectors} from 'shared/hooks/useQueryRangeSelectors';
import {useSegmentFilter} from 'shared/hooks/useSegmentFilter';
import {usePageConfig} from 'shared/context/pageConfig';

export const ACCOUNTS_TAB_ID = 'accounts';

export const KNOWN_INDIVIDUALS_TAB_ID = 'known-individuals';

export const OVERVIEW_TAB_ID = 'overview';

export const PATH_TAB_ID = 'path';

function TouchpointProfile({className, renderContent, router, tabId}) {
	const dataSourceStates = useDataSources();
	const rangeSelectors = useQueryRangeSelectors();
	const {
		channelId,
		experienceId: experienceIdfromURL,
		groupId,
		title,
		touchpoint
	} = router.params;
	const {accountId, accountName, setAccount} = useAccountFilter();
	const {segmentId, segmentName, setSegment} = useSegmentFilter();
	const [pathRangeSelectors, setPathRangeSelectors] =
		useState(rangeSelectors);
	const {selectedChannel} = useChannelContext();
	const config = usePageConfig();

	const {ldpEnabled} = config;
	const decodedTitle = getSafeDecodedURIComponent(title);
	const decodedTouchpoint = getSafeDecodedURIComponent(touchpoint);
	const [experienceId, setExperienceId] = useState(experienceIdfromURL);

	const accountDropdown = ldpEnabled && (
		<AccountDropdown
			assetType='page'
			className='mr-3'
			initialAccountId={accountId}
			initialAccountName={accountName}
			onFilterChange={setAccount}
			rangeQueryValues={getAPIRangeParams(pathRangeSelectors)}
		/>
	);

	const segmentDropdown = ldpEnabled && (
		<SegmentDropdown
			className='mr-3'
			initialSegmentId={segmentId}
			initialSegmentName={segmentName}
			onFilterChange={setSegment}
		/>
	);

	useEffect(() => {
		setPathRangeSelectors(rangeSelectors);
	}, [tabId]);

	return (
		<BasePage
			className={getCN(className)}
			documentTitle={Liferay.Language.get('pages')}
		>
			<BasePage.Header
				breadcrumbs={[
					breadcrumbs.getHome({
						channelId,
						groupId,
						label: selectedChannel && selectedChannel.name
					}, config),
					breadcrumbs.getSites(config),
					breadcrumbs.getPages(config),
					breadcrumbs.getEntityName({label: decodedTitle})
				]}
				groupId={groupId}
			>
				<BasePage.Header.TitleSection
					subtitle={
						<TextTruncate title={decodedTouchpoint}>
							<ClayLink href={decodedTouchpoint} target='_blank'>
								{/* It should have double decode for cases when there are special characters */}

								{getSafeDecodedURIComponent(decodedTouchpoint)}
							</ClayLink>
						</TextTruncate>
					}
					title={decodedTitle}
				/>

				<BasePage.Header.NavBar />
			</BasePage.Header>

			{tabId === OVERVIEW_TAB_ID && (
				<BasePage.SubHeader>
					{accountDropdown}

					{segmentDropdown}

					{ldpEnabled && (
						<ExperienceDropdown
							groupId={groupId}
							onChange={experienceId => {
								Liferay.Util.navigate(setUriQueryValues({experienceId}));

								setExperienceId(experienceId);
							}}
						/>
					)}

					<div className='d-flex justify-content-end w-100'>
						<DropdownRangeKey
							legacy={false}
							onRangeSelectorChange={rangeSelectors => {
								Liferay.Util.navigate(
									setUriQueryValues(
										pickBy({
											...rangeSelectors
										}),
										removeUriQueryParam(
											window.location.href,
											'rangeEnd',
											'rangeStart'
										)
									)
								);

								setPathRangeSelectors(rangeSelectors);
							}}
							rangeSelectors={pathRangeSelectors}
						/>

						<DownloadPDFReport
							disabled={dataSourceStates.empty}
							subtitle={`${
								selectedChannel.name
							} | ${Liferay.Language.get('page-dashboard')}`}
							title={decodedTitle}
							url={decodedTouchpoint}
						/>
					</div>
				</BasePage.SubHeader>
			)}

			{tabId === ACCOUNTS_TAB_ID && (
				<BasePage.SubHeader>
					{segmentDropdown}
				</BasePage.SubHeader>
			)}

			{tabId === KNOWN_INDIVIDUALS_TAB_ID && (
				<BasePage.SubHeader>
					<div className='d-flex justify-content-end w-100'>
						<DownloadCSVReport
							assetId={getSafeTouchpoint(touchpoint)}
							assetType='page'
							disabled={dataSourceStates.empty}
							type={CSVType.Individual}
							typeLang={Liferay.Language.get('known-individuals')}
						/>
					</div>
				</BasePage.SubHeader>
			)}

			<BasePage.Context.Provider
				value={{
					accountId,
					experienceId,
					filters: {},
					rangeSelectors: pathRangeSelectors,
					router,
					segmentId,
					segmentName
				}}
			>
				{tabId === PATH_TAB_ID && (
					<BasePage.SubHeader>
						{accountDropdown}

						{segmentDropdown}

						<div className='d-flex justify-content-end w-100'>
							<DropdownRangeKey
								legacy={false}
								onRangeSelectorChange={setPathRangeSelectors}
								rangeSelectors={pathRangeSelectors}
							/>
						</div>
					</BasePage.SubHeader>
				)}

				<BasePage.Body>
					<Suspense fallback={<Loading />}>
						{renderContent({pathRangeSelectors})}
					</Suspense>
				</BasePage.Body>
			</BasePage.Context.Provider>
		</BasePage>
	);
}

TouchpointProfile.propTypes = {
	renderContent: PropTypes.func.isRequired,
	router: PropTypes.object,
	tabId: PropTypes.string.isRequired,
	title: PropTypes.string
};

export default TouchpointProfile;
