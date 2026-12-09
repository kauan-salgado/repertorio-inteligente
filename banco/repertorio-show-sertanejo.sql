-- Repertório real usado como base: show de sertanejo.
-- Origem: lista do show com o tom de cada música. Os pot-pourris foram separados em músicas.
-- A lista só informa o tom; a sequência de acordes fica vazia até a cifra ser colada no programa.
-- Ficou de fora o pot-pourri 4 (quatro músicas e só dois tons na lista: não dá para saber o tom de cada uma).
SET NAMES utf8mb4;
USE repertorio;

INSERT INTO musicas (titulo, tom, progressao) VALUES
    ('Tarde Demais', 'C', ''), ('Menina Veneno', 'Am', ''),
    ('Nova York', 'G', ''), ('Como um Anjo', 'G', ''), ('Entre Tapas e Beijos', 'G', ''),
    ('Fogueira', 'Bm', ''), ('Querendo Te Amar', 'A', ''),
    ('Rumo a Goiânia', 'A', ''), ('Goiás É Mais', 'A', ''),
    ('Inventor dos Amores', 'Gm', ''), ('Amo Noite e Dia', 'C#m', ''),
    ('Vida Vazia', 'G', ''), ('Talismã', 'G', ''), ('Choram as Rosas', 'G', ''),
    ('Por um Minuto', 'G', ''), ('É o Amor', 'G', ''),
    ('Marca Evidente', 'Em', ''), ('Pra Ter o Seu Amor', 'G', ''),
    ('Recaídas', 'G', ''), ('Um Dia Te Levo Comigo', 'Em', ''),
    ('Você Vai Ver', 'D', ''), ('Pão de Mel', 'D', ''), ('Borbulhas de Amor', 'D', ''), ('Morango do Nordeste', 'C', ''),
    ('Me Leva pra Casa', 'A', ''), ('Escrito nas Estrelas', 'A', ''), ('Saudade', 'A', ''),
    ('Voa Beija-Flor', 'A', ''), ('Só Falta Você', 'A', ''), ('Pode Chorar', 'C', ''),
    ('Amor Covarde', 'F', ''), ('Pra Sempre com Você', 'C', ''), ('Flor', 'Bb', ''),
    ('Maus Bocados', 'C', ''), ('Cê Que Sabe', 'Bb', ''),
    ('Chora Me Liga', 'C', ''), ('E Daí', 'C', ''), ('Não Tô Valendo Nada', 'C#m', ''), ('Balada Boa', 'Bm', ''),
    ('Você Virou Saudade', 'D', ''), ('Quero', 'A', ''), ('Vem Me Amar', 'A', ''), ('Cumadi e Cumpadi', 'D', ''),
    ('Mais Amor e Menos Drama', 'F#', ''), ('Nada Nada', 'A', ''), ('Parece Piada', 'E', ''), ('Logo Eu', 'E', ''),
    ('Boate Azul', 'Am', ''), ('Telefone Mudo', 'G', ''), ('Ainda Ontem Chorei de Saudade', 'C', ''),
    ('Saudade da Minha Terra', 'C', ''), ('60 Dias Apaixonado', 'C', ''), ('Loira do Carro Branco', 'D', ''),
    ('Catireiro Safado', 'E', ''), ('Amor de Primavera', 'E', ''), ('Chora Viola', 'E', ''), ('Caminheiro', 'E', ''),
    ('Ladrão de Mulher', 'E', ''), ('O Campeão', 'E', ''), ('Pagode em Brasília', 'E', ''),
    ('Convite de Casamento', 'C', ''), ('Página de Amigos', 'C', ''), ('Solidão', 'C', ''),
    ('Na Hora de Amar', 'C', ''), ('Quando um Grande Amor Se Faz', 'D', ''),
    ('Por um Gole a Mais', 'G', ''), ('Te Amar Foi Ilusão', 'C', ''), ('Inevitável', 'C', ''),
    ('Barulho do Foguete', 'B', ''), ('Briga Feia', 'B', ''),
    ('Paredes', 'G#', ''), ('A Rosa e o Beija-Flor', 'G#', ''), ('Jeito Carinhoso', 'G#', ''),
    ('Daqui pra Sempre', 'C#', ''), ('Casca de Bala', 'Fm', ''), ('Americana na Vaquejada', 'Bm', ''),
    ('La Belle de Jour', 'C', ''), ('Anunciação', 'G', ''),
    ('Gosta de Rua', 'Ebm', ''), ('Haverá Sinais', 'B', ''), ('Todo Seu', 'G', ''),
    ('Pergunta Boba', 'D', ''), ('Pé na Areia', 'D', ''), ('Você Mudou', 'D', ''),
    ('Cópia Proibida', 'Cm', ''), ('Tubarões', 'Ab', ''), ('Apaga, Apaga, Apaga', 'D', ''),
    ('Morena Goiânia', 'C', ''), ('Triplex', 'G#m', ''), ('Mentirosa', 'C', ''),
    ('Última Saudade', 'G', ''), ('Amor na Praia', 'Em', ''), ('A Gente Se Entrega', 'G', ''),
    ('Chorei na Vaquejada', 'E', ''), ('Última Noite', 'Fm', ''),
    ('Peão Apaixonado', 'D', ''), ('Mexe Que É Bom', 'D', ''), ('Festa de Rodeio', 'C', ''), ('De São Paulo a Belém', 'G', '');
