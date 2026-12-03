create table Audit_AuditEvent (
	auditEventId LONG not null primary key,
	groupId LONG,
	companyId LONG,
	userId LONG,
	userName VARCHAR(200) null,
	createDate DATE null,
	accountEntryId LONG,
	additionalInfo TEXT null,
	className VARCHAR(200) null,
	classPK VARCHAR(75) null,
	clientHost VARCHAR(255) null,
	clientIP VARCHAR(255) null,
	contextName VARCHAR(75) null,
	correlationId VARCHAR(75) null,
	eventType VARCHAR(75) null,
	httpMethod VARCHAR(75) null,
	impersonated BOOLEAN,
	impersonatedUserEmailAddress VARCHAR(254) null,
	impersonatedUserId LONG,
	impersonatedUserName VARCHAR(75) null,
	message STRING null,
	objectName VARCHAR(75) null,
	requestId VARCHAR(200) null,
	requestIdGenerated BOOLEAN,
	resourceAction VARCHAR(75) null,
	resourceType VARCHAR(75) null,
	roles TEXT null,
	serverName VARCHAR(255) null,
	serverPort INTEGER,
	sessionID VARCHAR(255) null,
	userAgent VARCHAR(255) null,
	userEmailAddress VARCHAR(254) null
);

create table Audit_AuditEventPseudonymField (
	auditEventPseudonymFieldId LONG not null primary key,
	companyId LONG,
	createDate DATE null,
	contextName VARCHAR(75) null,
	name VARCHAR(75) null,
	value VARCHAR(255) null,
	valueHash VARCHAR(75) null
);

create table Audit_EventAccountEntryRel (
	auditEventAccountEntryRelId LONG not null primary key,
	companyId LONG,
	createDate DATE null,
	accountEntryId LONG,
	auditEventId LONG
);