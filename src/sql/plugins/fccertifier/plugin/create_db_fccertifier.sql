-- liquibase formatted sql
-- changeset fccertifier:create_db_fccertifier.sql
-- preconditions onFail:MARK_RAN onError:WARN
-- precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=database() AND table_name='fccertifier_insee_communes'
CREATE TABLE fccertifier_insee_communes ( 
    code_commune VARCHAR( 5 ), 
    nom_commune VARCHAR( 100 ),
    PRIMARY KEY (code_commune )
); 

CREATE TABLE fccertifier_insee_pays ( 
    code_pays VARCHAR( 5 ), 
    nom_pays VARCHAR( 100 )
); 