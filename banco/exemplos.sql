-- Músicas inventadas, só para demonstrar o programa. Apague quando cadastrar as suas.
SET NAMES utf8mb4;
USE repertorio;

INSERT INTO musicas (titulo, artista, tom, ritmo, bpm, progressao) VALUES
    ('Estrada de Chão',      'Dupla Exemplo',   'G',  'modão',   78,  'G D Em C'),
    ('Luar na Porteira',     'Dupla Exemplo',   'G',  'modão',   80,  'G C D G'),
    ('Saudade da Querência', 'Trio Fictício',   'Em', 'guarânia', 74, 'Em C G D'),
    ('Baile do Galpão',      'Grupo Inventado', 'D',  'vaneira', 120, 'D A Bm G'),
    ('Chamamé da Fronteira', 'Grupo Inventado', 'A',  'chamamé', 112, 'A E F#m D'),
    ('Poeira e Viola',       'Trio Fictício',   'C',  'modão',   82,  'C F G C'),
    ('Xote da Varanda',      'Banda Modelo',    'D',  'xote',    96,  'D G A D'),
    ('Rancho Velho',         'Banda Modelo',    'Bm', 'vaneira', 118, 'Bm G D A'),
    ('Noite de Sanfona',     'Dupla Exemplo',   'E',  'xote',    98,  'E B C#m A'),
    ('Coração Caipira',      'Trio Fictício',   'Am', 'guarânia', 72, 'Am Dm E Am');
