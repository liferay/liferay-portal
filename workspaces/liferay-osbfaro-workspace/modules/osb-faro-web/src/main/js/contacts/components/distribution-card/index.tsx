import AddDataSource from './AddDataSource';
import AddPropertyForm from './AddPropertyForm';
import Card from 'shared/components/Card';
import DistributionChart from './DistributionChart';
import ErrorDisplay from 'shared/components/ErrorDisplay';
import Loading from 'shared/components/Loading';
import React from 'react';
import Tabs from './Tabs';
import {addAlert} from 'shared/util/alerts';
import {
	addDistributionTab,
	fetchDistributionTabs,
	removeDistributionTab,
} from 'shared/actions/preferences';
import {Alert} from 'shared/types';
import {connect, ConnectedProps} from 'react-redux';
import {DistributionTab} from 'shared/util/records';
import {List, Map} from 'immutable';
import {PreferencesScopes} from 'shared/util/constants';
import {ReportContainer} from 'shared/components/download-report/DownloadPDFReport';
import {RootState} from 'shared/store';

const connector = connect(
	(state: RootState, {distributionKey}: {distributionKey: string}) => {
		const distributionTabs = state.getIn(
			[
				'preferences',
				PreferencesScopes.Group,
				'distributionCardTabs',
				distributionKey,
			],
			Map()
		);

		return {
			distributionTabsIList: distributionTabs.get('data', List()),
			error: distributionTabs.get('error', false),
			loading: distributionTabs.get('loading', true),
		};
	},
	{addDistributionTab, fetchDistributionTabs, removeDistributionTab}
);

type PropsFromRedux = ConnectedProps<typeof connector>;

interface IDistributionCardProps
	extends React.HTMLAttributes<HTMLElement>,
		PropsFromRedux {
	channelId: string;
	distributionKey: string;
	fetchDistribution: (params: object) => Promise<any>;
	groupId: string;
	id: string;
	noResultsRenderer?: () => React.ReactElement;
	showAddDataSource: boolean;
	showContext?: boolean;
	viewAllLink: string;
}

interface IDistributionCardState {
	selectedTabIndex: number;
	showAddProperty: boolean;
}

class DistributionCard extends React.Component<
	IDistributionCardProps,
	IDistributionCardState
> {
	static defaultProps = {
		showAddDataSource: false,
	};

	state = {
		selectedTabIndex: 0,
		showAddProperty: false,
	};

	constructor(props: IDistributionCardProps) {
		super(props);
		this.handleAddTab = this.handleAddTab.bind(this);
		this.handleDeleteTab = this.handleDeleteTab.bind(this);
		this.handleFetchDistributionTabs =
			this.handleFetchDistributionTabs.bind(this);
		this.handleSelectTab = this.handleSelectTab.bind(this);
		this.handleShowAddProperty = this.handleShowAddProperty.bind(this);
	}

	componentDidMount() {
		this.handleFetchDistributionTabs();
	}

	handleAddTab(tab: DistributionTab) {
		const {addDistributionTab, distributionKey, groupId, id} = this.props;

		const addPromise = addDistributionTab({
			distributionKey,
			distributionTab: tab,
			distributionTabId: tab.id,
			groupId,
			id,
		}) as unknown as Promise<{payload: {order: unknown[]}}>;

		return addPromise
			.then(({payload: {order}}: {payload: {order: unknown[]}}) =>
				this.setState({
					selectedTabIndex: order.length - 1,
					showAddProperty: false,
				})
			)
			.catch(({message}: {message: string}) =>
				addAlert({
					alertType: Alert.Types.Error,
					message,
					timeout: false,
				})
			);
	}

	handleDeleteTab(tabId: string) {
		const {distributionKey, groupId, id, removeDistributionTab} =
			this.props;

		this.setState({selectedTabIndex: 0}, () =>
			removeDistributionTab({
				distributionKey,
				distributionTabId: tabId,
				groupId,
				id,
			})
		);
	}

	handleFetchDistributionTabs() {
		const {distributionKey, fetchDistributionTabs, groupId, id} =
			this.props;

		fetchDistributionTabs({distributionKey, groupId, id});
	}

	handleSelectTab(tabId: string) {
		const {distributionTabsIList} = this.props;

		this.setState({
			selectedTabIndex: distributionTabsIList.findIndex(
				(tabIMap: Map<string, string>) => tabIMap.get('id') === tabId
			),
		});
	}

	handleShowAddProperty(showAddProperty: boolean) {
		this.setState({showAddProperty});
	}

	render() {
		const {
			props: {
				channelId,
				distributionKey,
				distributionTabsIList,
				error,
				fetchDistribution,
				groupId,
				id,
				loading,
				noResultsRenderer,
				showAddDataSource,
				viewAllLink,
			},
			state: {selectedTabIndex, showAddProperty},
		} = this;

		const tabsCount = distributionTabsIList.size;

		return (
			<Card
				className="distribution-card-root"
				minHeight={536}
				reportContainer={ReportContainer.DistributionBreakdownCard}
			>
				{error && !showAddProperty && (
					<ErrorDisplay
						onReload={this.handleFetchDistributionTabs}
						spacer
					/>
				)}

				{!loading && showAddDataSource && (
					<AddDataSource groupId={groupId} />
				)}

				{(!error || showAddProperty) && !showAddDataSource && (
					<>
						<Card.Header>
							<Tabs
								itemsIList={distributionTabsIList}
								onAdd={() => this.handleShowAddProperty(true)}
								onDelete={this.handleDeleteTab}
								onSelect={this.handleSelectTab}
								selectedTabIndex={selectedTabIndex}
								showAddProperty={showAddProperty || !tabsCount}
							/>
						</Card.Header>

						{((!tabsCount && !loading) || showAddProperty) && (
							<AddPropertyForm
								groupId={groupId}
								onCancel={() =>
									this.handleShowAddProperty(false)
								}
								onSubmit={this.handleAddTab}
								tabsIList={distributionTabsIList}
							/>
						)}

						{loading && <Loading />}

						{!!tabsCount && !showAddProperty && !loading && (
							<DistributionChart
								channelId={channelId}
								distributionKey={distributionKey}
								fetchDistribution={fetchDistribution}
								groupId={groupId}
								id={id}
								noResultsRenderer={noResultsRenderer}
								selectedTab={distributionTabsIList.get(
									selectedTabIndex
								)}
								viewAllLink={viewAllLink}
							/>
						)}
					</>
				)}
			</Card>
		);
	}
}

export default connector(DistributionCard);
