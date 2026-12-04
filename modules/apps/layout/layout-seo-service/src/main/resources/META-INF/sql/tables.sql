create table LayoutSEOEntry (
	mvccVersion LONG default 0 not null,
	ctCollectionId LONG default 0 not null,
	uuid_ VARCHAR(75) null,
	layoutSEOEntryId LONG not null,
	groupId LONG,
	companyId LONG,
	userId LONG,
	userName VARCHAR(75) null,
	createDate DATE null,
	modifiedDate DATE null,
	privateLayout BOOLEAN,
	layoutId LONG,
	canonicalURL STRING null,
	canonicalURLEnabled BOOLEAN,
	openGraphDescription STRING null,
	openGraphDescriptionEnabled BOOLEAN,
	openGraphImageAlt STRING null,
	openGraphImageFileEntryERC VARCHAR(75) null,
	openGraphImageFileEntrySERC VARCHAR(75) null,
	openGraphTitle STRING null,
	openGraphTitleEnabled BOOLEAN,
	lastPublishDate DATE null,
	primary key (layoutSEOEntryId, ctCollectionId)
);

create table LayoutSEOEntryCustomMetaTag (
	mvccVersion LONG default 0 not null,
	ctCollectionId LONG default 0 not null,
	layoutSEOEntryCustomMetaTagId LONG not null,
	groupId LONG,
	companyId LONG,
	layoutSEOEntryId LONG,
	content STRING null,
	property VARCHAR(75) null,
	primary key (layoutSEOEntryCustomMetaTagId, ctCollectionId)
);

create table LayoutSEOSite (
	mvccVersion LONG default 0 not null,
	ctCollectionId LONG default 0 not null,
	uuid_ VARCHAR(75) null,
	layoutSEOSiteId LONG not null,
	groupId LONG,
	companyId LONG,
	userId LONG,
	userName VARCHAR(75) null,
	createDate DATE null,
	modifiedDate DATE null,
	openGraphEnabled BOOLEAN,
	openGraphImageAlt STRING null,
	openGraphImageFileEntryId LONG,
	primary key (layoutSEOSiteId, ctCollectionId)
);

create table LayoutSEOStructuredData (
	mvccVersion LONG default 0 not null,
	ctCollectionId LONG default 0 not null,
	layoutSEOStructuredDataId LONG not null,
	groupId LONG,
	companyId LONG,
	userId LONG,
	userName VARCHAR(75) null,
	createDate DATE null,
	modifiedDate DATE null,
	classNameId LONG,
	classPK LONG,
	data_ TEXT null,
	primary key (layoutSEOStructuredDataId, ctCollectionId)
);