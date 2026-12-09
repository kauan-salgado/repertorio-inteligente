'use strict';

const MOTIVOS_FORTES = ['mesma sequência', 'mesmo tom', 'tom relativo'];
const SEM_LIGACAO = 'sem ligação harmônica forte';

const elementos = {
    aviso: document.getElementById('aviso'),
    avisoTexto: document.getElementById('aviso-texto'),
    modalExcluir: document.getElementById('modal-excluir'),
    textoExcluir: document.getElementById('texto-excluir'),
    confirmarExcluir: document.getElementById('confirmar-excluir'),
    baixar: document.getElementById('baixar'),
    baixarTxt: document.getElementById('baixar-txt'),
    baixarJson: document.getElementById('baixar-json'),
    contagem: document.getElementById('contagem-acervo'),
    acervo: document.getElementById('lista-acervo'),
    formCadastro: document.getElementById('form-cadastro'),
    botaoAnalisar: document.getElementById('botao-analisar'),
    resultadoAnalise: document.getElementById('resultado-analise'),
    formRepertorio: document.getElementById('form-repertorio'),
    abertura: document.getElementById('abertura'),
    quantidade: document.getElementById('quantidade'),
    tituloFolha: document.getElementById('titulo-folha'),
    folhaVazia: document.getElementById('folha-vazia'),
    folha: document.getElementById('lista-folha'),
};

// Componentes do Bootstrap controlados pelo JavaScript.
const toastDoAviso = bootstrap.Toast.getOrCreateInstance(elementos.aviso);
const modalDeExclusao = bootstrap.Modal.getOrCreateInstance(elementos.modalExcluir);

async function pedir(caminho, opcoes) {
    let resposta;
    try {
        resposta = await fetch(caminho, opcoes);
    } catch (erro) {
        throw new Error('O programa não respondeu. Confira se ele ainda está aberto.');
    }
    const dados = await resposta.json();
    if (!resposta.ok) {
        throw new Error(dados.erro || 'Erro inesperado.');
    }
    return dados;
}

function enviar(caminho, campos) {
    return pedir(caminho, { method: 'POST', body: new URLSearchParams(campos) });
}

function criar(tag, classe, texto) {
    const elemento = document.createElement(tag);
    if (classe) elemento.className = classe;
    if (texto !== undefined) elemento.textContent = texto;
    return elemento;
}

function avisar(mensagem, ehErro = false) {
    elementos.avisoTexto.textContent = mensagem;
    elementos.aviso.classList.toggle('erro', ehErro);
    toastDoAviso.show();
}

/**
 * Abre o modal de confirmação e espera a resposta.
 * @param {string} mensagem
 * @returns {Promise<boolean>} verdadeiro se a pessoa confirmou
 */
function confirmar(mensagem) {
    elementos.textoExcluir.textContent = mensagem;
    return new Promise((resolver) => {
        let confirmou = false;
        const aoConfirmar = () => {
            confirmou = true;
            modalDeExclusao.hide();
        };
        elementos.confirmarExcluir.addEventListener('click', aoConfirmar, { once: true });
        elementos.modalExcluir.addEventListener('hidden.bs.modal', () => {
            elementos.confirmarExcluir.removeEventListener('click', aoConfirmar);
            resolver(confirmou);
        }, { once: true });
        modalDeExclusao.show();
    });
}

/** Roda uma ação e mostra o erro na tela em vez de deixar passar em silêncio. */
async function tentar(acao) {
    try {
        await acao();
    } catch (erro) {
        avisar(erro.message, true);
    }
}

function detalheDa(musica) {
    const partes = [musica.artista, musica.ritmo, musica.bpm > 0 ? `${musica.bpm} bpm` : ''];
    return partes.filter(Boolean).join(' · ');
}

function sequenciaDa(musica) {
    if (!musica.progressao) return 'sequência de acordes ainda não cadastrada';
    return `${musica.progressao}   (${musica.graus.join(' – ')})`;
}

function botao(texto, classe, aoClicar) {
    const elemento = criar('button', classe, texto);
    elemento.type = 'button';
    elemento.addEventListener('click', () => tentar(aoClicar));
    return elemento;
}

function itemDoAcervo(musica) {
    const item = criar('li', 'musica');
    const acoes = criar('div', 'musica-acoes');
    acoes.append(
        botao('Abrir o show com esta', 'botao-leve', () => sugerirRepertorio(musica.id)),
        botao('O que emenda depois?', 'botao-leve', () => mostrarEmendas(musica)),
        botao('Excluir', 'botao-leve botao-perigo', () => excluir(musica)),
    );
    const corpo = criar('div');
    corpo.append(
        criar('p', 'musica-titulo', musica.titulo),
        criar('p', 'musica-detalhe', detalheDa(musica)),
        criar('p', 'musica-detalhe acordes', sequenciaDa(musica)),
        acoes,
    );
    item.append(criar('span', 'tom', musica.tom), corpo);
    return item;
}

async function carregarAcervo() {
    const musicas = await pedir('/api/musicas');
    const escolhida = elementos.abertura.value;
    elementos.acervo.replaceChildren(...musicas.map(itemDoAcervo));
    elementos.abertura.replaceChildren(...musicas.map((musica) => {
        const opcao = criar('option', '', `${musica.titulo} (${musica.tom})`);
        opcao.value = musica.id;
        return opcao;
    }));
    if (musicas.some((musica) => String(musica.id) === escolhida)) {
        elementos.abertura.value = escolhida;
    }
    elementos.contagem.textContent = musicas.length === 0
        ? 'Nenhuma música ainda. Cadastre a primeira colando a cifra aqui embaixo.'
        : `${musicas.length} músicas. O quadro verde é o tom; em laranja, a sequência principal de acordes.`;
}

function classeDoMotivo(motivo) {
    if (motivo.startsWith(SEM_LIGACAO)) return 'motivo fraco';
    return MOTIVOS_FORTES.some((inicio) => motivo.startsWith(inicio)) ? 'motivo forte' : 'motivo';
}

function itemDaFolha(passo, posicao) {
    const item = criar('li', 'passo');
    item.style.animationDelay = `${posicao * 60}ms`;
    const motivos = criar('ul', 'motivos');
    const textos = passo.motivos.length > 0 ? passo.motivos : [`${SEM_LIGACAO}; era a melhor opção que restava`];
    motivos.append(...textos.map((motivo) => criar('li', classeDoMotivo(motivo), motivo)));
    const titulo = criar('p', 'passo-titulo', passo.musica.titulo);
    const detalhe = detalheDa(passo.musica);
    if (detalhe) titulo.append(criar('span', 'musica-detalhe', `  ${detalhe}`));
    item.append(titulo, criar('span', 'passo-tom', passo.musica.tom), motivos);
    return item;
}

/**
 * @param {string} titulo
 * @param {Array} passos
 * @param {URLSearchParams | null} consultaParaBaixar quando há repertório, os links de download usam esta consulta
 */
function mostrarNaFolha(titulo, passos, consultaParaBaixar = null) {
    elementos.tituloFolha.textContent = titulo;
    elementos.folhaVazia.hidden = passos.length > 0;
    elementos.folha.replaceChildren(...passos.map(itemDaFolha));
    elementos.baixar.hidden = consultaParaBaixar === null;
    if (consultaParaBaixar) {
        elementos.baixarTxt.href = `/api/folha?${consultaParaBaixar}&formato=txt`;
        elementos.baixarJson.href = `/api/folha?${consultaParaBaixar}&formato=json`;
    }
}

async function sugerirRepertorio(idDaAbertura) {
    elementos.abertura.value = idDaAbertura;
    const consulta = new URLSearchParams({ abertura: idDaAbertura, quantidade: elementos.quantidade.value });
    const passos = await pedir(`/api/repertorio?${consulta}`);
    mostrarNaFolha('Folha do show', passos, consulta);
}

async function mostrarEmendas(musica) {
    const passos = await pedir(`/api/emendas?${new URLSearchParams({ id: musica.id })}`);
    mostrarNaFolha(`Depois de “${musica.titulo}”`, passos);
}

async function excluir(musica) {
    const confirmou = await confirmar(`Excluir “${musica.titulo}” do acervo? Não dá para desfazer.`);
    if (!confirmou) return;
    await enviar('/api/excluir', { id: musica.id });
    await carregarAcervo();
    avisar(`“${musica.titulo}” foi excluída.`);
}

async function analisarCifra() {
    const cifra = elementos.formCadastro.elements.cifra.value;
    let analise;
    try {
        analise = await enviar('/api/analisar', { cifra });
    } catch (erro) {
        elementos.resultadoAnalise.textContent = `Não deu para analisar: ${erro.message}`;
        throw erro;
    }
    const campos = elementos.formCadastro.elements;
    campos.tom.value = analise.tom;
    if (!campos.titulo.value && analise.titulo) campos.titulo.value = analise.titulo;
    if (!campos.artista.value && analise.artista) campos.artista.value = analise.artista;
    const origemDoTom = analise.tomVeioDaPagina ? 'Tom informado na página' : 'Tom detectado pelos acordes';
    elementos.resultadoAnalise.textContent =
        `${origemDoTom}: ${analise.tom}. Sequência principal: ${analise.progressao} (${analise.graus.join(' – ')}). `
        + 'Confira o título, o artista e o tom antes de salvar.';
}

async function salvarMusica() {
    const campos = Object.fromEntries(new FormData(elementos.formCadastro));
    const salva = await enviar('/api/musicas', campos);
    elementos.formCadastro.reset();
    elementos.resultadoAnalise.textContent = 'O tom detectado aparece aqui para você conferir.';
    await carregarAcervo();
    const acao = salva.atualizada ? 'já estava no acervo e foi atualizada' : 'salva';
    avisar(`“${salva.titulo}” ${acao}: tom ${salva.tom}, sequência ${salva.progressao}.`);
}

elementos.botaoAnalisar.addEventListener('click', () => tentar(analisarCifra));
// Ao colar, o texto só chega ao campo depois do evento; por isso a análise espera um instante.
elementos.formCadastro.elements.cifra.addEventListener('paste', () => {
    setTimeout(() => tentar(analisarCifra), 0);
});
elementos.formCadastro.addEventListener('submit', (evento) => {
    evento.preventDefault();
    tentar(salvarMusica);
});
elementos.formRepertorio.addEventListener('submit', (evento) => {
    evento.preventDefault();
    tentar(() => sugerirRepertorio(elementos.abertura.value));
});

tentar(carregarAcervo);
