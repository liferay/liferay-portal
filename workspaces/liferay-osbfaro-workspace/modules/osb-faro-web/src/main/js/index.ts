import lazyApp from './fragments/lazyApp';

const accounts = () => import('./fragments/accounts');
const assets = () => import('./fragments/assets');
const campaigns = () => import('./fragments/campaigns');
const channels = () => import('./fragments/channels');
const events = () => import('./fragments/events');
const individuals = () => import('./fragments/individuals');
const lifecycles = () => import('./fragments/lifecycles');
const segments = () => import('./fragments/segments');
const settings = () => import('./fragments/settings');
const sites = () => import('./fragments/sites');
const tests = () => import('./fragments/tests');
const workspaces = () => import('./fragments/workspaces');

export const AccessRequests = lazyApp(settings, 'AccessRequests');
export const Account = lazyApp(accounts, 'Account');
export const AccountActivities = lazyApp(accounts, 'AccountActivities');
export const AccountProfile = lazyApp(accounts, 'AccountProfile');
export const Accounts = lazyApp(accounts, 'Accounts');
export const AddWorkspace = lazyApp(workspaces, 'AddWorkspace');
export const ApiTokens = lazyApp(settings, 'ApiTokens');
export const Asset = lazyApp(assets, 'Asset');
export const AssetAccounts = lazyApp(assets, 'AssetAccounts');
export const AssetKnownIndividuals = lazyApp(assets, 'AssetKnownIndividuals');
export const Assets = lazyApp(assets, 'Assets');
export const Behaviors = lazyApp(settings, 'Behaviors');
export const Campaign = lazyApp(campaigns, 'Campaign');
export const Campaigns = lazyApp(campaigns, 'Campaigns');
export const ChannelSelector = lazyApp(channels, 'ChannelSelector');
export const ConfigureCSV = lazyApp(settings, 'ConfigureCSV');
export const DataPrivacy = lazyApp(settings, 'DataPrivacy');
export const DataSource = lazyApp(settings, 'DataSource');
export const DataSourceOnboarding = lazyApp(settings, 'DataSourceOnboarding');
export const DataSources = lazyApp(settings, 'DataSources');
export const Definitions = lazyApp(settings, 'Definitions');
export const DefinitionsSearch = lazyApp(settings, 'DefinitionsSearch');
export const DeleteDataSource = lazyApp(settings, 'DeleteDataSource');
export const EditDataSource = lazyApp(settings, 'EditDataSource');
export const EditEventAnalysis = lazyApp(events, 'EditEventAnalysis');
export const EditLifecycle = lazyApp(lifecycles, 'EditLifecycle');
export const EditRecommendation = lazyApp(settings, 'EditRecommendation');
export const EditSegment = lazyApp(segments, 'EditSegment');
export const EventAttribute = lazyApp(settings, 'EventAttribute');
export const EventAttributes = lazyApp(settings, 'EventAttributes');
export const EventDefinition = lazyApp(settings, 'EventDefinition');
export const EventDefinitions = lazyApp(settings, 'EventDefinitions');
export const Events = lazyApp(events, 'Events');
export const FeatureFlags = lazyApp(settings, 'FeatureFlags');
export const Individual = lazyApp(individuals, 'Individual');
export const IndividualAttributes = lazyApp(settings, 'IndividualAttributes');
export const IndividualDetails = lazyApp(individuals, 'IndividualDetails');
export const IndividualInterest = lazyApp(individuals, 'IndividualInterest');
export const IndividualInterests = lazyApp(individuals, 'IndividualInterests');
export const IndividualSegments = lazyApp(individuals, 'IndividualSegments');
export const Individuals = lazyApp(individuals, 'Individuals');
export const IndividualsDistribution = lazyApp(
	individuals,
	'IndividualsDistribution'
);
export const IndividualsInterest = lazyApp(individuals, 'IndividualsInterest');
export const IndividualsInterests = lazyApp(
	individuals,
	'IndividualsInterests'
);
export const InterestTopics = lazyApp(settings, 'InterestTopics');
export const KnownIndividuals = lazyApp(individuals, 'KnownIndividuals');
export const Lifecycle = lazyApp(lifecycles, 'Lifecycle');
export const Lifecycles = lazyApp(lifecycles, 'Lifecycles');
export const OAuthReceive = lazyApp(workspaces, 'OAuthReceive');
export const Page = lazyApp(sites, 'Page');
export const PageAccounts = lazyApp(sites, 'PageAccounts');
export const PageKnownIndividuals = lazyApp(sites, 'PageKnownIndividuals');
export const PagePath = lazyApp(sites, 'PagePath');
export const Pages = lazyApp(sites, 'Pages');
export const Properties = lazyApp(settings, 'Properties');
export const Property = lazyApp(settings, 'Property');
export const Recommendation = lazyApp(settings, 'Recommendation');
export const Recommendations = lazyApp(settings, 'Recommendations');
export const SearchTerms = lazyApp(sites, 'SearchTerms');
export const Segment = lazyApp(segments, 'Segment');
export const SegmentDistribution = lazyApp(segments, 'SegmentDistribution');
export const SegmentInterest = lazyApp(segments, 'SegmentInterest');
export const SegmentInterests = lazyApp(segments, 'SegmentInterests');
export const SegmentMembership = lazyApp(segments, 'SegmentMembership');
export const Segments = lazyApp(segments, 'Segments');
export const SelectWorkspaceAccount = lazyApp(
	workspaces,
	'SelectWorkspaceAccount'
);
export const Settings = lazyApp(settings, 'Settings');
export const SiteInterest = lazyApp(sites, 'SiteInterest');
export const SiteInterests = lazyApp(sites, 'SiteInterests');
export const Sites = lazyApp(sites, 'Sites');
export const Test = lazyApp(tests, 'Test');
export const Tests = lazyApp(tests, 'Tests');
export const Usage = lazyApp(settings, 'Usage');
export const UsageExternal = lazyApp(settings, 'UsageExternal');
export const Users = lazyApp(settings, 'Users');
export const WorkspaceNotFound = lazyApp(workspaces, 'WorkspaceNotFound');
export const WorkspaceSettings = lazyApp(settings, 'WorkspaceSettings');
export const Workspaces = lazyApp(workspaces, 'Workspaces');
