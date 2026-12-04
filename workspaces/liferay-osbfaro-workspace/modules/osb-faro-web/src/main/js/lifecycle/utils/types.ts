import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {Metric, Trend} from '../../contacts/pages/account/utils/types';

export enum AccountDataStatus {
	Error = 'error',
	Loading = 'loading',
	NoAccountData = 'noAccountData',
	NoDataSources = 'noDataSources',
	Ready = 'ready',
}

export enum OverviewMetricType {
	AtRisk = 'at-risk',
	NewPipeline = 'new-pipeline',
	Stalled = 'stalled',
}

export interface IOverviewMetric extends Metric {
	metricType: OverviewMetricType;
}

export interface ILifecycleStage {
	accountsCount: number;
	averageStageDuration: number;
	conversionRateToNextStage: number | null;
	description: string;
	id: string;
	name: string;
	percentage: number;
	position: number;
}

export type OverviewMetricSlots<T = IOverviewMetricDefinition> = [T, T, T];

export interface IOverviewMetricValue {
	error: boolean;
	metricId: string;
	trend: Trend | null;
	value: number;
}

export enum OverviewMetricSource {
	Custom = 'custom',
	Suggested = 'suggested',
}

export type OverviewMetricKey =
	| 'new-accounts'
	| 'stalled-accounts'
	| 'total-accounts';
