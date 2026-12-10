create index IX_106FBFC3 on RedirectEntry (groupId, destinationURL[$COLUMN_LENGTH:4000$]);
create unique index IX_A1A9256D on RedirectEntry (groupId, type_, sourceURL[$COLUMN_LENGTH:4000$], userAgent[$COLUMN_LENGTH:75$]);
create unique index IX_E33009E6 on RedirectEntry (groupId, uuid_[$COLUMN_LENGTH:75$]);
create index IX_90CD5218 on RedirectEntry (uuid_[$COLUMN_LENGTH:75$]);

create unique index IX_84671762 on RedirectNotFoundEntry (groupId, url[$COLUMN_LENGTH:4000$]);