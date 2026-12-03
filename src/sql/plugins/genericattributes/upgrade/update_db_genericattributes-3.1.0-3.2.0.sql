-- liquibase formatted sql

-- changeset genericattributes:update_db_genericattributes-3.1.0-3.2.0.sql
-- preconditions onFail:MARK_RAN onError:WARN
-- comment The images shown with the questions are public images of lutece-core (/image?resource_type=public_image_resource), served only
-- comment when their file has the origin publicImageFileStoreProvider: the files already referenced by the questions are reclassified, by
-- comment reference only (the illustration of a question, the image of an answer choice), never by their name. The files stored before
-- comment core 7.0.7 (bases migrated from V7) have no origin and are reclassified too. Run again, it changes nothing.
-- precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = database() AND table_name = 'core_file'
UPDATE core_file SET origin = 'publicImageFileStoreProvider'
WHERE ( origin = 'defaultDatabaseFileStoreProvider' OR origin IS NULL )
  AND ( CONCAT( id_file, '' ) IN ( SELECT value FROM genatt_field WHERE code = 'illustration_image' AND value IS NOT NULL )
     OR CONCAT( id_file, '' ) IN ( SELECT id_file_key FROM genatt_field WHERE id_file_key IS NOT NULL ) );

-- changeset genericattributes:update_db_genericattributes-3.1.0-3.2.0.sql-question-file-without-origin
-- preconditions onFail:MARK_RAN onError:WARN
-- comment The downloadable file of a comment question is stored, served and removed by defaultDatabaseFileStoreProvider. The files stored
-- comment before core 7.0.7 (bases migrated from V7) have no origin and are refused by that provider: the files referenced by a question
-- comment get its name, by reference only. No file that already has an origin is changed. Run again, it changes nothing.
UPDATE core_file SET origin = 'defaultDatabaseFileStoreProvider'
WHERE origin IS NULL
  AND CONCAT( id_file, '' ) IN ( SELECT value FROM genatt_field WHERE code = 'downloadable_file' AND value IS NOT NULL );
