import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import ClayLabel, {LabelDisplayType} from '@clayui/label';
import ClayLink from '@clayui/link';
import ClaySticker from '@clayui/sticker';
import ClayTable from '@clayui/table';
import CopyButton from 'shared/components/CopyButton';
import DataValue from 'shared/components/DataValue';
import EventCountPill from 'shared/components/EventCountPill';
import getCN from 'classnames';
import Loading from 'shared/components/Loading';
import moment from 'moment';
import React, {FC, useId, useState} from 'react';
import RowMain from 'shared/components/RowMain';
import TextTruncate from './TextTruncate';
import {capitalize} from 'lodash';
import {Colors} from 'shared/util/colors-size';
import {formatDateToTimeZone, TIME_FORMAT} from 'shared/util/date';
import {
	formatPayloadTables,
	PayloadTable as IPayloadTable,
	PayloadLayout,
} from 'shared/util/payloadTables';
import {
	ACTIVITY_PAYLOAD_LAYOUT,
	isWebhookUserAgent,
	SESSION_PAYLOAD_LAYOUT,
	SessionEvent,
	VerticalTimelineIndividual,
	VerticalTimelineItem,
	VerticalTimelinePageGroup,
	VerticalTimelineSession,
} from 'shared/util/activities';
import {LIFERAY_DXP_APPLICATION_IDS} from 'shared/util/constants';
import {sub} from 'shared/util/lang';
import {Text} from '@clayui/core';

const DEVICE_ICONS_MAP = {
	any: {
		color: Colors.MainLighten65,
		id: 'anyIcon',
		symbol: 'devices',
		title: Liferay.Language.get('unknown-device'),
	},
	desktop: {symbol: 'display', title: Liferay.Language.get('desktop')},
	mobile: {symbol: 'mobile-portrait', title: Liferay.Language.get('mobile')},
	smartphone: {
		symbol: 'mobile-portrait',
		title: Liferay.Language.get('mobile'),
	},
	tablet: {
		symbol: 'tablet-landscape',
		title: Liferay.Language.get('tablet'),
	},
};

const normalizeApplicationId = (applicationId: string): string =>
	LIFERAY_DXP_APPLICATION_IDS.has(applicationId)
		? 'DXP'
		: capitalize(applicationId);

type ITEM_SHAPE = VerticalTimelineItem;

type IRowProps<Item> = {
	initialExpanded?: boolean;
	item: Item;
	ldpEnabled?: boolean;
	timeZoneId: string;
};

const RowIconLabel: FC<{
	displayType: LabelDisplayType;
	icon: string;
	rootClassName: string;
	text: string;
	title: string;
}> = ({displayType, icon, rootClassName, text, title}) => (
	<span
		className={`${rootClassName}-root align-items-center d-inline-flex flex-shrink-0`}
		data-tooltip
		data-tooltip-align="top"
		title={title}
	>
		<ClayLabel
			className={`${rootClassName} flex-shrink-0 font-weight-semi-bold m-0`}
			displayType={displayType}
			inverse
			withClose={false}
		>
			<ClayLabel.ItemBefore>
				<ClayIcon symbol={icon} />
			</ClayLabel.ItemBefore>

			<ClayLabel.ItemExpand>{text}</ClayLabel.ItemExpand>
		</ClayLabel>
	</span>
);

const DeviceIcon: FC<{browserName?: string; device?: string}> = ({
	browserName,
	device = '',
}) => {
	const {title, ...otherIconAttributes} =
		(DEVICE_ICONS_MAP as any)[device.toLowerCase()] || DEVICE_ICONS_MAP.any;

	return (
		<span
			className="device-icon align-items-center d-inline-flex flex-shrink-0"
			data-tooltip
			data-tooltip-align="bottom"
			title={[title, browserName].filter(Boolean).join('\n')}
		>
			<ClayIcon
				className="icon-root text-secondary"
				{...otherIconAttributes}
			/>
		</span>
	);
};

const RowTime: FC<{time?: moment.Moment; timeZoneId: string}> = ({
	time,
	timeZoneId,
}) => (
	<span className="row-time text-secondary flex-shrink-0 font-weight-semi-bold text-right">
		{time && formatDateToTimeZone(time, TIME_FORMAT, timeZoneId)}
	</span>
);

/**
 * Names the data source the session came from: `DXP` for anything Liferay
 * produced, the application id itself for an external source reaching Analytics
 * Cloud through a webhook.
 */
const DataSourceLabel: FC<{applicationId?: string; isWebhook: boolean}> = ({
	applicationId,
	isWebhook,
}) =>
	applicationId ? (
		<ClayLabel
			className={getCN(
				'data-source-label',
				'flex-shrink-0',
				'font-weight-semi-bold',
				'm-0'
			)}
			displayType={isWebhook ? 'success' : 'info'}
			inverse
		>
			<strong>{normalizeApplicationId(applicationId)}</strong>
		</ClayLabel>
	) : null;

const BecameKnownLabel: FC = () => (
	<ClayLabel
		className="became-known-label flex-shrink-0 font-weight-semi-bold m-0"
		displayType="success"
		inverse
		withClose={false}
	>
		<ClayLabel.ItemBefore>
			<ClayIcon symbol="user" />
		</ClayLabel.ItemBefore>

		<ClayLabel.ItemExpand>
			{Liferay.Language.get('became-known')}
		</ClayLabel.ItemExpand>
	</ClayLabel>
);

const ExternalLink: FC<{url: string}> = ({url}) => (
	<ClayLink
		className="subtitle align-items-center align-self-start d-inline-flex font-weight-normal mw-100 text-secondary"
		href={url}
		rel="noopener noreferrer"
		target="_blank"
	>
		<TextTruncate title={url} />

		<ClayIcon className="ml-2" fontSize={12} symbol="shortcut" />
	</ClayLink>
);

/**
 * One titled table of the expanded row's payload. The table takes its name from
 * the title, so a screen reader announces which table it enters. The property
 * column carries the heading role so a screen reader announces which attribute a
 * value belongs to, the same way the visible bold treatment does.
 */
const PayloadTable: FC<{table: IPayloadTable}> = ({table: {rows, title}}) => {
	const titleId = useId();

	return (
		<div className="payload-table">
			<div className="payload-table-title text-uppercase" id={titleId}>
				<Text size={2} weight="semi-bold">
					{title}
				</Text>
			</div>

			<ClayTable
				aria-labelledby={titleId}
				className="table-sm"
				striped={false}
			>
				<ClayTable.Head>
					<ClayTable.Row>
						<ClayTable.Cell headingCell>
							{Liferay.Language.get('property')}
						</ClayTable.Cell>

						<ClayTable.Cell headingCell>
							{Liferay.Language.get('value')}
						</ClayTable.Cell>
					</ClayTable.Row>
				</ClayTable.Head>

				<ClayTable.Body>
					{rows.map(({href, property, value}) => (
						<ClayTable.Row key={property}>
							<ClayTable.Cell className="text-dark" headingCell>
								{property}
							</ClayTable.Cell>

							<ClayTable.Cell>
								{href ? (
									<ClayLink className="text-dark" href={href}>
										{value}
									</ClayLink>
								) : (
									<DataValue value={value} />
								)}
							</ClayTable.Cell>
						</ClayTable.Row>
					))}
				</ClayTable.Body>
			</ClayTable>
		</div>
	);
};

/**
 * The payload as the API returned it, with a button that copies exactly what is
 * on screen. The copy sits over the code rather than in the row's header so it
 * travels with the view it belongs to, and never offers to copy a table.
 */
const PayloadCode: FC<{payload: Record<string, unknown>}> = ({payload}) => {
	const code = JSON.stringify(payload, null, 2);

	return (
		<div className="payload-code-root position-relative">
			<CopyButton
				borderless
				className="payload-copy position-absolute"
				displayType="secondary"
				label={Liferay.Language.get('copy-details')}
				monospaced
				size="xs"
				text={code}
			/>

			<code className="payload-code text-secondary d-block w-100">
				{code}
			</code>
		</div>
	);
};

const PAYLOAD_VIEWS = ['table', 'code'] as const;

type PayloadView = (typeof PAYLOAD_VIEWS)[number];

const PAYLOAD_VIEW_LANG_MAP: Record<PayloadView, string> = {
	code: Liferay.Language.get('code'),
	table: Liferay.Language.get('table'),
};

/**
 * Picks which shape the expanded payload is read in. The tables are the way in,
 * and the raw payload sits one click away for the times a reader needs the keys
 * and nesting the tables flatten away.
 */
const PayloadViewSelector: FC<{
	onChange: (view: PayloadView) => void;
	view: PayloadView;
}> = ({onChange, view}) => (
	<ClayButton.Group className="payload-view-selector">
		{PAYLOAD_VIEWS.map((payloadView) => (
			<ClayButton
				className={getCN('button-root payload-view-option', {
					active: payloadView === view,
				})}
				displayType="secondary"
				key={payloadView}
				onClick={() => onChange(payloadView)}
				size="xs"
			>
				{PAYLOAD_VIEW_LANG_MAP[payloadView]}
			</ClayButton>
		))}
	</ClayButton.Group>
);

/**
 * The payload an expanded row reveals. The chosen view is state of this
 * component, which the timeline instantiates once per row, so switching one
 * row to the raw payload leaves every other row on the tables.
 */
const RowAttributes: FC<{
	layout: PayloadLayout;
	payload: Record<string, unknown>;
}> = ({layout, payload}) => {
	const [view, setView] = useState<PayloadView>('table');

	return (
		<div className="attributes-payload d-block w-100">
			<div className="payload-header d-flex align-items-center justify-content-between">
				<Text size={3} weight="semi-bold">
					{Liferay.Language.get('details')}
				</Text>

				<PayloadViewSelector onChange={setView} view={view} />
			</div>

			{view === 'table' ? (
				formatPayloadTables(payload, layout).map((table) => (
					<PayloadTable key={table.title} table={table} />
				))
			) : (
				<PayloadCode payload={payload} />
			)}
		</div>
	);
};

/**
 * The individual a group of sessions belongs to: a plain, unexpandable row —
 * no caret, no click handler — ahead of that individual's sessions for the
 * day. The heading is what identifies the person and carries the profile
 * link: their name, or their raw id when they are still anonymous. The line
 * beneath describes them: a known individual's job title, or the anonymous
 * label standing in for one.
 */
const IndividualRow: FC<{item: VerticalTimelineIndividual}> = ({
	item: {individualId, individualName, individualUrl, isAnonymous, jobTitle},
}) => {
	const title = (isAnonymous && individualId) || individualName;

	const subtitle = isAnonymous
		? individualId && individualName
		: jobTitle || individualId;

	return (
		<li className="timeline-row individual-row bg-white w-100">
			<div className="row-content flex-fill d-flex align-items-center">
				<ClaySticker
					className="flex-shrink-0 individual-sticker"
					shape="user-icon"
				>
					<ClayIcon
						color="gray"
						symbol={isAnonymous ? 'anonymize' : 'user'}
					/>
				</ClaySticker>

				<div className="align-items-start d-flex flex-column individual-info">
					{individualUrl ? (
						<ClayLink
							className="individual-title"
							href={individualUrl}
						>
							<Text size={3} weight="semi-bold">
								<DataValue value={title} />
							</Text>
						</ClayLink>
					) : (
						<span className="individual-title">
							<Text size={3} weight="semi-bold">
								<DataValue value={title} />
							</Text>
						</span>
					)}

					{subtitle && (
						<div className="individual-subtitle">
							<Text color="secondary" size={3} weight="normal">
								{subtitle}
							</Text>
						</div>
					)}
				</div>
			</div>
		</li>
	);
};

/**
 * A session. Its details read device, data source, then event count, so the
 * count closes the row in the same column as a campaign row's touch count. Expanding it reveals its
 * raw attributes (browser, device, screen size…) — the pages visited during the
 * session are not gated behind that expand; they always render below, so the
 * stream reads as a list of visited pages without an extra click.
 */
const SessionRow: FC<IRowProps<VerticalTimelineSession>> = ({
	initialExpanded,
	item: {
		applicationId,
		attributes,
		becameKnown,
		browserName,
		device,
		endTime,
		nestedItems,
		noTimestamps,
		time,
		totalEvents,
		userAgent,
	},
	ldpEnabled,
	timeZoneId,
}) => {
	const [expanded, setExpanded] = useState<boolean>(!!initialExpanded);

	const getEndLabel = () => {
		if (noTimestamps) {
			return Liferay.Language.get('no-timestamps').toLowerCase();
		}

		if (endTime) {
			return formatDateToTimeZone(endTime, TIME_FORMAT, timeZoneId);
		}

		return Liferay.Language.get('in-progress').toLowerCase();
	};

	return (
		<li
			className={getCN(
				'timeline-row',
				'session-row',
				'bg-white',
				'w-100',
				{expanded}
			)}
		>
			<RowMain infoButton onToggle={() => setExpanded(!expanded)}>
				<div className="row-content flex-fill">
					<span className="title text-secondary">
						{sub(Liferay.Language.get('session-x-x'), [
							time
								? formatDateToTimeZone(
										time,
										TIME_FORMAT,
										timeZoneId
									)
								: '',
							getEndLabel(),
						])}
					</span>
				</div>

				<div className="row-details ml-auto pl-3 d-flex align-items-center">
					{becameKnown && <BecameKnownLabel />}

					<DeviceIcon browserName={browserName} device={device} />

					{ldpEnabled && (
						<DataSourceLabel
							applicationId={applicationId}
							isWebhook={isWebhookUserAgent(userAgent)}
						/>
					)}

					<EventCountPill totalEvents={totalEvents} />
				</div>
			</RowMain>

			{expanded && (
				<RowAttributes
					layout={SESSION_PAYLOAD_LAYOUT}
					payload={attributes}
				/>
			)}

			{!!nestedItems.length && (
				<VerticalTimeline
					items={nestedItems}
					ldpEnabled={ldpEnabled}
					nested
					timeZoneId={timeZoneId}
				/>
			)}
		</li>
	);
};

/**
 * Every event of one visited page, collapsed into a single row: the page title
 * links to its dashboard, the URL opens the page itself, and the pill counts the
 * events the row stands for. Expanding it reveals those events.
 */
const PageGroupRow: FC<IRowProps<VerticalTimelinePageGroup>> = ({
	item: {
		campaign,
		descriptionUrl,
		experienceNames,
		nestedItems,
		subtitle,
		time,
		title,
		totalEvents,
	},
	ldpEnabled,
	timeZoneId,
}) => {
	const [expanded, setExpanded] = useState<boolean>(false);

	return (
		<li
			className={getCN('timeline-row', 'page-row', 'bg-white', 'w-100', {
				expanded,
			})}
		>
			<RowMain
				expanded={expanded}
				onToggle={() => setExpanded(!expanded)}
			>
				<div className="row-content flex-fill">
					<div className="page-row-header">
						<RowTime time={time} timeZoneId={timeZoneId} />

						<ClaySticker className="page-sticker flex-shrink-0">
							<ClayIcon
								className="row-icon icon-root text-secondary"
								symbol="page"
							/>
						</ClaySticker>

						{descriptionUrl ? (
							<ClayLink
								className="title text-dark"
								href={descriptionUrl}
							>
								<TextTruncate title={title} />
							</ClayLink>
						) : (
							<span className="title text-dark">
								<TextTruncate title={title} />
							</span>
						)}
					</div>

					<div className="d-flex flex-column page-info">
						{subtitle && <ExternalLink url={subtitle} />}

						<div className="row-metrics d-flex align-items-center">
							<EventCountPill totalEvents={totalEvents} />

							{campaign && (
								<RowIconLabel
									displayType="warning"
									icon="megaphone"
									rootClassName="campaign-label"
									text={Liferay.Language.get(
										'campaign-touch'
									)}
									title={
										campaign.campaignName ??
										(sub(
											Liferay.Language.get(
												'unresolved-campaign-x'
											),
											[campaign.campaignId]
										) as string)
									}
								/>
							)}

							{!!experienceNames?.length && (
								<RowIconLabel
									displayType="info"
									icon="test"
									rootClassName="experience-label"
									text={Liferay.Language.get('experience')}
									title={experienceNames.join('\n')}
								/>
							)}
						</div>
					</div>
				</div>
			</RowMain>

			{expanded && !!nestedItems.length && (
				<VerticalTimeline
					items={nestedItems}
					ldpEnabled={ldpEnabled}
					nested
					timeZoneId={timeZoneId}
				/>
			)}
		</li>
	);
};

/**
 * A single event. Expanding it reveals its raw attributes.
 */
const EventRow: FC<IRowProps<SessionEvent>> = ({
	item: {
		attributes,
		campaign,
		description,
		descriptionUrl,
		source,
		subtitle,
		time,
		title,
	},
	timeZoneId,
}) => {
	const [expanded, setExpanded] = useState<boolean>(false);

	return (
		<li
			className={getCN('timeline-row', 'event-row', 'bg-white', 'w-100', {
				expanded,
			})}
		>
			<RowMain infoButton onToggle={() => setExpanded(!expanded)}>
				<div className="row-content flex-fill">
					<div className="event-header">
						<RowTime time={time} timeZoneId={timeZoneId} />

						<ClaySticker className="event-sticker flex-shrink-0">
							<ClayIcon
								className="row-icon icon-root text-secondary"
								symbol="click"
							/>
						</ClaySticker>

						<span className="title text-dark">
							<TextTruncate title={title} />
						</span>
					</div>

					<div className="d-flex event-info flex-column">
						{description && (
							<div className="description align-self-start font-weight-normal mw-100 text-secondary">
								{descriptionUrl ? (
									<ClayLink
										className="description-link font-weight-normal text-secondary"
										href={descriptionUrl}
									>
										<TextTruncate title={description} />
									</ClayLink>
								) : (
									<TextTruncate title={description} />
								)}
							</div>
						)}

						{subtitle && <ExternalLink url={subtitle} />}

						{campaign && (
							<div className="row-metrics d-flex align-items-center">
								<RowIconLabel
									displayType="warning"
									icon="megaphone"
									rootClassName="campaign-label"
									text={Liferay.Language.get(
										'campaign-touch'
									)}
									title={
										campaign.campaignName ??
										(sub(
											Liferay.Language.get(
												'unresolved-campaign-x'
											),
											[campaign.campaignId]
										) as string)
									}
								/>
							</div>
						)}
					</div>
				</div>

				{source && (
					<div className="row-details ml-auto pl-3 d-flex align-items-center">
						<DataSourceLabel applicationId={source} isWebhook />
					</div>
				)}
			</RowMain>

			{expanded && (
				<RowAttributes
					layout={ACTIVITY_PAYLOAD_LAYOUT}
					payload={attributes}
				/>
			)}
		</li>
	);
};

const TimelineRow: FC<IRowProps<ITEM_SHAPE>> = (props) => {
	const {item} = props;

	if ('individual' in item) {
		return <IndividualRow item={item} />;
	}

	if ('session' in item) {
		return <SessionRow {...props} item={item} />;
	}

	if ('pageGroup' in item) {
		return <PageGroupRow {...props} item={item} />;
	}

	return <EventRow {...props} item={item} />;
};

type IVerticalTimelineProps = {
	initialExpanded?: boolean;
	items: ITEM_SHAPE[];
	ldpEnabled?: boolean;
	loading?: boolean;
	nested?: boolean;
	timeZoneId: string;
};

/**
 * Renders the activity stream as a list of rows: day, session, visited page and
 * event. Each level reveals the next one when expanded, so the stream reads as a
 * summary until the marketer drills into it.
 */
const VerticalTimeline: FC<IVerticalTimelineProps> = ({
	initialExpanded,
	items = [],
	ldpEnabled = true,
	loading = false,
	nested = false,
	timeZoneId,
}) =>
	loading ? (
		<Loading />
	) : (
		<div className="vertical-timeline-root">
			<ul className={getCN('timeline-rows', {nested})}>
				{items.map((item, i) => (
					<TimelineRow
						initialExpanded={initialExpanded}
						item={item}
						key={i}
						ldpEnabled={ldpEnabled}
						timeZoneId={timeZoneId}
					/>
				))}
			</ul>
		</div>
	);

export default VerticalTimeline;
