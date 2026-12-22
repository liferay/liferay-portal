import moment from 'moment';
import {
	AccountIndividualActivity,
	AccountUserSession,
} from 'shared/queries/AccountUserSessionQuery';
import {EventDashboardContext} from 'shared/util/getEventDashboardUrl';
import {
	formatGroupingTime,
	getDisplayableFields,
	groupBy,
	groupEventsByPage,
	groupSessionsByDay,
	isWebhookUserAgent,
	SessionEvent,
	TimelineDay,
	toDayKey,
	VerticalTimelineIndividual,
	VerticalTimelineSession,
} from 'shared/util/activities';
import {UserSessionEvent} from 'shared/queries/UserSessionQuery';
import {Config} from 'shared/util/config';
import {formatActivity} from 'shared/util/marketoActivities';
import {setUriQueryValues} from 'shared/util/url';

const ANONYMOUS_KEY = '__anonymous__';

/**
 * Resolves the individual shown ahead of their sessions. A session that
 * carries an `individualId` is a known individual (the user icon); one
 * without is anonymous (the anonymize icon). An anonymous session always
 * carries the generic "Anonymous User" label — never the tracked `userName`,
 * which would otherwise read as if the visitor were identified — and its raw
 * id, which the row heads with, since the anonymous label carries no
 * information on its own. Either way the row links to the profile page — by
 * `individualId` when present, otherwise by `userId` — as long as one of the
 * two ids is available.
 */
const getIndividual = (
	{individualId, jobTitle, userId, userName}: AccountUserSession,
	{channelId, groupId}: EventDashboardContext,
	config: Config
): VerticalTimelineIndividual => {
	const isAnonymous = !individualId;

	const linkId = individualId || userId;

	return {
		...(isAnonymous && userId && {individualId: userId}),
		individual: true,
		individualName: isAnonymous
			? Liferay.Language.get('anonymous-user')
			: userName || userId || '',
		...(linkId &&
			channelId &&
			groupId && {
				individualUrl: setUriQueryValues(
					{id: linkId},
					config.individualURL
				),
			}),
		isAnonymous,
		...(jobTitle && {jobTitle}),
	};
};

const toSessionItem = (
	session: AccountUserSession,
	context: EventDashboardContext,
	config: Config
): VerticalTimelineSession => {

	// Assigned rather than cast, so a field the account query stops selecting
	// fails to compile here instead of silently emptying the timeline.

	const events: UserSessionEvent[] = session.events ?? [];

	// An anonymous session's row shows "Anonymous User" rather than the tracked
	// name (see getIndividual), so its attributes leave the name out as well.

	return {
		applicationId: events[0]?.applicationId ?? '',
		attributes: getDisplayableFields(
			session.individualId ? session : {...session, userName: null}
		),
		browserName: session.browserName,
		device: session.deviceType,
		endTime: session.completeDate,
		nestedItems: groupEventsByPage(
			config,
			events,
			session.userAgent,
			context
		),
		noTimestamps: isWebhookUserAgent(session.userAgent),
		session: true,
		time: session.createDate,
		totalEvents: events.length,
		userAgent: session.userAgent,
	};
};

/**
 * Resolves the individual shown ahead of an activity from an external source,
 * such as Marketo. These activities always belong to a known individual, so
 * the row links to the individual's profile page.
 */
const getActivityIndividual = (
	{individualId, individualName}: AccountIndividualActivity,
	{channelId, groupId}: EventDashboardContext,
	config: Config
): VerticalTimelineIndividual => ({
	individual: true,
	individualName: individualName || individualId || '',
	...(individualId &&
		channelId &&
		groupId && {
			individualUrl: setUriQueryValues(
				{id: individualId},
				config.individualURL
			),
		}),
	isAnonymous: false,
});

type DayEntry = {
	getIndividual: () => VerticalTimelineIndividual;
	item: SessionEvent | VerticalTimelineSession;
	key: string;
	time: number;
};

/**
 * Formats account user sessions and the account members' activities from
 * external sources for the shared VerticalTimeline. Both are grouped by day
 * and then by individual: a plain, unexpandable individual row comes first,
 * followed by that individual's sessions and activities for the day, newest
 * first. Inside each session the events are grouped by the page they happened
 * on (see `groupEventsByPage`), so the stream reads as a list of visited pages
 * rather than a list of raw events.
 */
export const formatAccountSessions = (
	config: Config,
	sessions: AccountUserSession[] = [],
	context: EventDashboardContext = {},
	activities: AccountIndividualActivity[] = []
): TimelineDay[] => {
	const {timeZoneId} = context;

	const datedActivities = activities.filter(
		(
			activity
		): activity is AccountIndividualActivity & {activityDate: string} =>
			!!activity.activityDate
	);

	const activitiesByDay = groupBy(datedActivities, ({activityDate}) =>
		toDayKey(activityDate, timeZoneId)
	);

	const sessionDays = groupSessionsByDay(sessions, timeZoneId);

	const sessionDayKeys = new Set(sessionDays.map(({date}) => date));

	const activityOnlyDays = Array.from(activitiesByDay.keys())
		.filter((dayKey) => !sessionDayKeys.has(dayKey))
		.map((dayKey) => ({
			date: dayKey,
			daySessions: [] as AccountUserSession[],
			header: {
				header: true as const,
				title: formatGroupingTime(dayKey, timeZoneId),
				totalEvents: 0,
			},
		}));

	return [...sessionDays, ...activityOnlyDays]
		.sort((a, b) => b.date.localeCompare(a.date))
		.map(({date, daySessions, header}) => {
			const dayActivities = activitiesByDay.get(date) ?? [];

			const dayEntries: DayEntry[] = [
				...daySessions.map((session) => ({
					getIndividual: () =>
						getIndividual(session, context, config),
					item: toSessionItem(session, context, config),
					key:
						session.individualId ??
						session.userId ??
						session.userName ??
						ANONYMOUS_KEY,
					time: moment(session.createDate).valueOf(),
				})),
				...dayActivities.map((activity) => ({
					getIndividual: () =>
						getActivityIndividual(activity, context, config),
					item: formatActivity(activity),
					key: activity.individualId ?? ANONYMOUS_KEY,
					time: moment.utc(activity.activityDate).valueOf(),
				})),
			];

			const entriesByIndividual = groupBy(
				dayEntries.sort((a, b) => b.time - a.time),
				({key}) => key
			);

			const items: (
				| SessionEvent
				| VerticalTimelineIndividual
				| VerticalTimelineSession
			)[] = [];

			entriesByIndividual.forEach((individualEntries) => {
				items.push(individualEntries[0].getIndividual());

				individualEntries.forEach(({item}) => items.push(item));
			});

			return {
				date,
				header: {
					...header,
					totalEvents:
						(header.totalEvents ?? 0) + dayActivities.length,
				},
				items,
			};
		});
};

export default formatAccountSessions;
