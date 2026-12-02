const API = "/api/cores";
const $ = (id) => document.getElementById(id);

let cores = [];
let filtro = "todas";
let editandoId = null;

const escapar = (t) => String(t ?? "").replace(/[&<>"']/g,
    (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

async function chamar(url, opcoes) {
    const resp = await fetch(url, opcoes);
    if (resp.status === 204) return null;
    const corpo = await resp.json().catch(() => ({}));
    if (!resp.ok) throw new Error(corpo.mensagem || "Não foi possível concluir a operação.");
    return corpo;
}

function mostrarAviso(msg) {
    $("aviso").textContent = msg || "";
    $("aviso").hidden = !msg;
}

async function carregar() {
    try {
        const busca = encodeURIComponent($("busca").value.trim());
        const [lista, resumo] = await Promise.all([
            chamar(`${API}?busca=${busca}`),
            chamar(`${API}/resumo`)
        ]);
        cores = lista;
        $("n-total").textContent = resumo.total;
        $("n-comuns").textContent = resumo.comuns;
        $("n-especiais").textContent = resumo.especiais;
        $("n-metalicas").textContent = resumo.metalicas;
        mostrarAviso("");
        desenhar();
    } catch (e) {
        mostrarAviso("Não foi possível carregar as cores. " + e.message);
    }
}

function visiveis() {
    if (filtro === "todas") return cores;
    if (filtro === "METALICA") return cores.filter((c) => c.metalica);
    return cores.filter((c) => c.tipo === filtro);
}

function desenhar() {
    const lista = visiveis();
    if (lista.length === 0) {
        $("grade").innerHTML = `<p class="vazio">${$("busca").value.trim()
            ? "Nenhuma cor com esse nome."
            : "Nenhuma cor aqui ainda. Use Nova cor para cadastrar a primeira."}</p>`;
        return;
    }
    $("grade").innerHTML = lista.map((c) => `
        <article class="amostra">
            <div class="cor ${c.metalica ? "metalica" : ""}" style="background:${escapar(c.codigoHex)}"></div>
            <div class="info">
                <h3>${escapar(c.nome)}</h3>
                <span class="hex">${escapar(c.codigoHex)}</span>
                <span class="meta">${escapar(c.familia)}</span>
                <div class="selos">
                    <span class="selo">${c.tipo === "ESPECIAL" ? "Especial" : "Comum"}</span>
                    ${c.metalica ? '<span class="selo">Metálica</span>' : ""}
                    ${c.acabamento ? `<span class="selo">${escapar(c.acabamento)}</span>` : ""}
                </div>
            </div>
            <div class="rodape">
                <button data-acao="editar" data-id="${c.id}">Editar</button>
                <button data-acao="excluir" data-id="${c.id}">Excluir</button>
            </div>
        </article>`).join("");
}

/* ---------- formulário ---------- */
const form = $("form");

function alternarEspecial() {
    $("campos-especiais").hidden = form.tipo.value !== "ESPECIAL";
}

function abrirForm(cor) {
    editandoId = cor ? cor.id : null;
    $("titulo-form").textContent = cor ? "Editar cor" : "Nova cor";
    form.reset();
    $("erro-form").hidden = true;
    form.nome.value = cor?.nome ?? "";
    form.familia.value = cor?.familia ?? "";
    form.codigoHex.value = cor?.codigoHex ?? "";
    $("seletor").value = cor?.codigoHex ?? "#FFD700";
    form.tipo.value = cor?.tipo ?? "COMUM";
    form.metalica.checked = !!cor?.metalica;
    form.acabamento.value = cor?.acabamento ?? "";
    alternarEspecial();
    $("dialogo").showModal();
    form.nome.focus();
}

$("btn-nova").addEventListener("click", () => abrirForm(null));
$("btn-cancelar").addEventListener("click", () => $("dialogo").close());
form.querySelectorAll("[name=tipo]").forEach((r) => r.addEventListener("change", alternarEspecial));
$("seletor").addEventListener("input", (e) => { form.codigoHex.value = e.target.value.toUpperCase(); });
form.codigoHex.addEventListener("input", (e) => {
    if (/^#[0-9A-Fa-f]{6}$/.test(e.target.value)) $("seletor").value = e.target.value;
});

form.addEventListener("submit", async (e) => {
    e.preventDefault();
    const especial = form.tipo.value === "ESPECIAL";
    const dados = {
        nome: form.nome.value,
        familia: form.familia.value,
        codigoHex: form.codigoHex.value.trim(),
        tipo: form.tipo.value,
        metalica: especial ? form.metalica.checked : null,
        acabamento: especial ? form.acabamento.value : null
    };
    try {
        await chamar(editandoId ? `${API}/${editandoId}` : API, {
            method: editandoId ? "PUT" : "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(dados)
        });
        $("dialogo").close();
        carregar();
    } catch (err) {
        $("erro-form").textContent = err.message;
        $("erro-form").hidden = false;
    }
});

/* ---------- lista, filtros e busca ---------- */
$("grade").addEventListener("click", async (e) => {
    const botao = e.target.closest("button[data-acao]");
    if (!botao) return;
    const cor = cores.find((c) => c.id === Number(botao.dataset.id));
    if (botao.dataset.acao === "editar") return abrirForm(cor);

    if (confirm(`Excluir a cor "${cor.nome}"? Essa ação não pode ser desfeita.`)) {
        try {
            await chamar(`${API}/${cor.id}`, { method: "DELETE" });
            carregar();
        } catch (err) {
            mostrarAviso(err.message);
        }
    }
});

document.querySelectorAll(".filtro").forEach((b) => b.addEventListener("click", () => {
    filtro = b.dataset.filtro;
    document.querySelectorAll(".filtro").forEach((x) => x.classList.toggle("ativo", x === b));
    desenhar();
}));

let atraso;
$("busca").addEventListener("input", () => {
    clearTimeout(atraso);
    atraso = setTimeout(carregar, 250);
});

carregar();
