-- Banco do Repertório Inteligente (MySQL 8)
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS repertorio CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE repertorio;

CREATE TABLE IF NOT EXISTS musicas (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    titulo     VARCHAR(150) NOT NULL,
    artista    VARCHAR(150) NOT NULL DEFAULT '',
    tom        VARCHAR(4)   NOT NULL,              -- "G", "Em", "Bb"
    ritmo      VARCHAR(40)  NOT NULL DEFAULT '',   -- xote, vaneira, modão...
    bpm        INT          NOT NULL DEFAULT 0,    -- 0 = não informado
    progressao VARCHAR(200) NOT NULL,              -- sequência principal: "G D Em C"
    criado_em  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
