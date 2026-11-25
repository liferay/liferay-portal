ALTER DATABASE CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

SET @create_user = CONCAT('CREATE USER IF NOT EXISTS ', QUOTE(@liferay_database_username), '@''%'' IDENTIFIED BY ', QUOTE(@liferay_database_password));

PREPARE create_user FROM @create_user;

EXECUTE create_user;

DEALLOCATE PREPARE create_user;

SET @alter_user = CONCAT('ALTER USER ', QUOTE(@liferay_database_username), '@''%'' IDENTIFIED BY ', QUOTE(@liferay_database_password));

PREPARE alter_user FROM @alter_user;

EXECUTE alter_user;

DEALLOCATE PREPARE alter_user;

SET @grant_database = CONCAT('GRANT ALL PRIVILEGES ON `', REPLACE(DATABASE(), '`', '``'), '`.* TO ', QUOTE(@liferay_database_username), '@''%''');

PREPARE grant_database FROM @grant_database;

EXECUTE grant_database;

DEALLOCATE PREPARE grant_database;