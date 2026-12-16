import Card from 'shared/components/Card';
import classNames from 'classnames';
import ClayIcon from 'shared/components/Icon';
import Loading from 'shared/components/Loading';
import React, {ReactNode} from 'react';
import {Align, ClayDropDownWithItems} from '@clayui/drop-down';
import {ClayButtonWithIcon} from '@clayui/button';
import {formatPercent} from 'shared/util/numbers';
import {getIcon, getStatsColor} from 'shared/util/metrics';
import {isNil} from 'lodash';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';
import {TrendClassification} from 'segment/types';
import {TREND_PLACEHOLDER} from '../util/constants';

interface IMetricCardTrend {
	percentage: number;
	trendClassification: TrendClassification;
}

export interface IMetricCardAction {
	label: string;
	onClick: () => void;
	symbol?: string;
}

interface IMetricCardProps {
	actions?: IMetricCardAction[];
	className?: string;
	description: string;
	errorMessage?: string;
	loading?: boolean;
	minHeight?: number;
	renderTrendLabel?: (percentageNode: ReactNode) => ReactNode;
	title: string;
	trend?: IMetricCardTrend;
	trendClassName?: string;
	value: ReactNode;
	valueClassName?: string;
}

type IMetricCardValueProps = Pick<
	IMetricCardProps,
	'renderTrendLabel' | 'trend' | 'trendClassName' | 'value' | 'valueClassName'
>;

const MetricCardValue: React.FC<IMetricCardValueProps> = ({
	renderTrendLabel,
	trend,
	trendClassName,
	value,
	valueClassName,
}) => {
	const percentageColor = getStatsColor(trend?.trendClassification || '');

	return (
		<div>
			<div
				className={classNames(
					'mt-2 text-weight-semi-bold',
					valueClassName
				)}
			>
				<Text size={7}>{value}</Text>
			</div>

			<div
				className={classNames('text-secondary', trendClassName)}
				data-testid="metric-card-trend"
			>
				{renderTrendLabel ? (
					<>
						{!isNil(trend?.trendClassification) &&
							trend?.trendClassification !==
								TrendClassification.Neutral && (
								<ClayIcon
									style={{color: percentageColor}}
									symbol={
										getIcon(trend?.percentage ?? 0) ?? ''
									}
								/>
							)}

						{renderTrendLabel(
							<span
								className="mr-1"
								key="percentage"
								style={{color: percentageColor}}
							>
								{formatPercent(
									Math.abs(trend?.percentage ?? 0),
									1
								)}
							</span>
						)}
					</>
				) : (
					TREND_PLACEHOLDER
				)}
			</div>
		</div>
	);
};

const MetricCard: React.FC<IMetricCardProps> = ({
	actions = [],
	className,
	description,
	errorMessage,
	loading = false,
	minHeight,
	renderTrendLabel,
	title,
	trend,
	trendClassName,
	value,
	valueClassName = 'text-lowercase',
}) => {
	if (loading) {
		return (
			<Card
				className={classNames(className, 'flex-fill p-3 w-100')}
				minHeight={minHeight}
			>
				<Card.Body>
					<Loading />
				</Card.Body>
			</Card>
		);
	}

	return (
		<Card
			className={classNames(className, 'flex-fill p-3 w-100')}
			minHeight={minHeight}
		>
			<Card.Title
				className={classNames({
					'align-items-center d-flex': !!actions.length,
				})}
			>
				<div className="text-uppercase text-weight-semi-bold">
					<Text>{title}</Text>
				</div>

				{!!actions.length && (
					<ClayDropDownWithItems
						alignmentPosition={Align.BottomRight}
						className="ml-auto"
						items={actions.map(({label, onClick, symbol}) => ({
							label,
							onClick,
							symbolLeft: symbol,
						}))}
						trigger={
							<ClayButtonWithIcon
								aria-label={
									sub(Liferay.Language.get('actions-for-x'), [
										title,
									]) as string
								}
								borderless
								displayType="secondary"
								size="sm"
								symbol="ellipsis-v"
							/>
						}
					/>
				)}
			</Card.Title>

			<Card.Body className="justify-content-between d-flex" noPadding>
				<div className="mt-2">
					<Text color="secondary" size={3}>
						{description}
					</Text>
				</div>

				{errorMessage ? (
					<div className="align-items-start d-flex mt-2">
						<ClayIcon
							className="flex-shrink-0 mr-2 mt-1 text-danger"
							symbol="exclamation-full"
						/>

						<Text color="secondary" size={3}>
							{errorMessage}
						</Text>
					</div>
				) : (
					<MetricCardValue
						renderTrendLabel={renderTrendLabel}
						trend={trend}
						trendClassName={trendClassName}
						value={value}
						valueClassName={valueClassName}
					/>
				)}
			</Card.Body>
		</Card>
	);
};

export default MetricCard;
