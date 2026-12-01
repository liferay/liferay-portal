ALTER DATABASE CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

SET @statement = CONCAT('CREATE USER IF NOT EXISTS ', QUOTE(@liferay_database_username), '@''%'' IDENTIFIED BY ', QUOTE(@liferay_database_password));

PREPARE statement FROM @statement;

EXECUTE statement;

SET @statement = CONCAT('ALTER USER ', QUOTE(@liferay_database_username), '@''%'' IDENTIFIED BY ', QUOTE(@liferay_database_password));

PREPARE statement FROM @statement;

EXECUTE statement;

SET @statement = CONCAT('GRANT ALL PRIVILEGES ON `', REPLACE(@database_name, '`', '``'), '`.* TO ', QUOTE(@liferay_database_username), '@''%''');

PREPARE statement FROM @statement;

EXECUTE statement;

DEALLOCATE PREPARE statement;