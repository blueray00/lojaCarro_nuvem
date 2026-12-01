import { useState, useEffect } from 'react';
import { api, CARROS, USUARIOS } from './api';
import './App.css';
import Agendamentos from './Agendamentos';

const combustiveis = [
  'GASOLINA', 'ETANOL', 'FLEX', 'DIESEL',
  'GNV', 'ELETRICO', 'HIBRIDO'
];

const transmissoes = [
  'MANUAL', 'AUTOMATICA', 'AUTOMATIZADA', 'CVT'
];

const situacoes = [
  'DISPONIVEL', 'RESERVADO', 'VENDIDO'
];

const inicial = {
  marca: '',
  modelo: '',
  anoFabricacao: '',
  anoModelo: '',
  cor: '',
  quilometragem: '',
  combustivel: 'FLEX',
  transmissao: 'MANUAL',
  preco: '',
  descricao: '',
  situacao: 'DISPONIVEL'
};

const dinheiro = n =>
    Number(n).toLocaleString('pt-BR', {
      style: 'currency',
      currency: 'BRL'
    });

// COMPONENTE DE FOTOGRAFIA

function Foto({ carro, token }) {
  const [src, setSrc] = useState('');
  const [falha, setFalha] = useState('');

  useEffect(() => {
    let ativa = true;
    let url;

    setSrc('');
    setFalha('');

    const abort = new AbortController();

    if (carro.fotografia) {
      fetch(`${CARROS}/${carro.id}/fotografia`, {
        headers: token
            ? { Authorization: `Bearer ${token}` }
            : {},
        signal: abort.signal
      })
          .then(r => {
            if (!r.ok) {
              throw Error(`HTTP ${r.status}`);
            }

            return r.blob();
          })
          .then(blob => {
            if (ativa) {
              url = URL.createObjectURL(blob);
              setSrc(url);
            }
          })
          .catch(e => {
            if (ativa && e.name !== 'AbortError') {
              setFalha(
                  `Falha ao carregar fotografia: ${e.message}`
              );
            }
          });
    }

    return () => {
      ativa = false;
      abort.abort();

      if (url) {
        URL.revokeObjectURL(url);
      }
    };
  }, [carro.id, carro.fotografia, token]);

  return src ? (
      <img
          className="foto"
          src={src}
          alt={`${carro.marca} ${carro.modelo}`}
          onError={() => {
            setSrc('');
            setFalha('Imagem inválida ou indisponível.');
          }}
      />
  ) : (
      <div className="foto placeholder">
        {falha ||
            (carro.fotografia
                ? 'Carregando fotografia...'
                : 'Sem fotografia')}
      </div>
  );
}

// COMPONENTES DE FORMULARIO

function Campo({ label, ...props }) {
  return (
      <label>
        {label}
        <input {...props} />
      </label>
  );
}

function Escolha({ label, opcoes, ...props }) {
  return (
      <label>
        {label}

        <select {...props}>
          {opcoes.map(x => (
              <option key={x}>{x}</option>
          ))}
        </select>
      </label>
  );
}

// COMPONENTE PRINCIPAL

export default function App() {

  const [sessao, setSessao] = useState(null);
  const [pagina, setPagina] = useState('inicio');
  const [carros, setCarros] = useState([]);
  const [detalhe, setDetalhe] = useState(null);
  const [erro, setErro] = useState('');
  const [aviso, setAviso] = useState('');
  const [ocupado, setOcupado] = useState(false);

  const [cred, setCred] = useState({
    nome: '',
    email: '',
    senha: ''
  });

  const [filtros, setFiltros] = useState({
    marca: '',
    modelo: '',
    precoMinimo: '',
    precoMaximo: '',
    anoModelo: ''
  });

  const [form, setForm] = useState({ ...inicial });
  const [arquivo, setArquivo] = useState(null);
  const [editando, setEditando] = useState(null);
  const [preview, setPreview] = useState('');

  const token = sessao?.token;
  const admin = sessao?.usuario?.perfil === 'ADMIN';

  // PRE-VISUALIZACAO DA FOTOGRAFIA

  useEffect(() => {
    if (!arquivo) {
      setPreview('');
      return;
    }

    const url = URL.createObjectURL(arquivo);

    setPreview(url);

    return () => URL.revokeObjectURL(url);
  }, [arquivo]);

  // VALIDACAO DA FOTOGRAFIA

  function selecionarArquivo(e) {

    const f = e.target.files[0];

    setArquivo(null);
    setErro('');

    if (!f) return;

    if (f.size > 5 * 1024 * 1024) {

      setErro(
          'A fotografia excede o limite de 5 MB. ' +
          'Selecione uma imagem menor.'
      );

      e.target.value = '';
      return;
    }

    if (!/\.(jpe?g|png|webp)$/i.test(f.name)) {

      setErro(
          'Formato inválido. Use JPG, PNG ou WebP.'
      );

      e.target.value = '';
      return;
    }

    setArquivo(f);
  }

  // TRATAMENTO DAS REQUISICOES

  async function executar(fn) {

    setErro('');
    setAviso('');
    setOcupado(true);

    try {

      await fn();

    } catch (e) {

      setErro(
          e.message === 'Failed to fetch'
              ? 'Não foi possível conectar à API. Verifique os backends.'
              : e.message
      );

    } finally {

      setOcupado(false);
    }
  }

  // NAVEGACAO

  function navegar(p) {

    setErro('');
    setAviso('');
    setPagina(p);
    setDetalhe(null);
  }

  // LISTAGEM

  async function listar(f = {}) {

    const q = new URLSearchParams(
        Object.entries(f).filter(([, v]) => v !== '')
    );

    setCarros(
        await api(
            `${CARROS}${q.size ? '/filtrar?' + q : ''}`,
            { token }
        )
    );
  }

  function abrirCatalogo() {

    navegar('catalogo');
    executar(() => listar());
  }

  function abrirAdmin() {

    if (!admin) return;

    navegar('admin');
    executar(() => listar());
  }

  // LOGOUT

  function sair() {

    setSessao(null);
    setCarros([]);

    setCred({
      nome: '',
      email: '',
      senha: ''
    });

    navegar('inicio');
  }

  // LOGIN E CADASTRO

  function autenticar(e) {

    e.preventDefault();

    executar(async () => {

      if (pagina === 'cadastro') {

        await api(`${USUARIOS}/auth/cadastro`, {
          method: 'POST',
          body: cred
        });

        setPagina('login');
        setAviso('Cadastro realizado. Faça login.');

      } else {

        const { email, senha } = cred;

        setSessao(
            await api(`${USUARIOS}/auth/login`, {
              method: 'POST',
              body: { email, senha }
            })
        );

        setPagina('inicio');
        setAviso('Login realizado.');
      }

      setCred({
        nome: '',
        email: '',
        senha: ''
      });
    });
  }

  // EDICAO DE VEICULO

  function editar(c) {

    setEditando(c.id);

    setForm(
        Object.fromEntries(
            Object.keys(inicial).map(
                k => [k, c[k] ?? '']
            )
        )
    );

    setArquivo(null);

    navegar('form');
  }

  // NOVO VEICULO

  function novo() {

    setEditando(null);
    setForm({ ...inicial });
    setArquivo(null);

    navegar('form');
  }

  // SALVAR VEICULO

  function salvar(e) {

    e.preventDefault();

    if (!admin) return;

    executar(async () => {

      const dados = { ...form };

      for (const k of [
        'anoFabricacao',
        'anoModelo',
        'quilometragem',
        'preco'
      ]) {
        dados[k] = Number(dados[k]);
      }

      if (
          arquivo &&
          (
              !/\.(jpe?g|png|webp)$/i.test(arquivo.name) ||
              arquivo.size > 5 * 1024 * 1024
          )
      ) {
        throw Error(
            'Use JPG, PNG ou WebP de até 5 MB.'
        );
      }

      if (editando) {

        await api(`${CARROS}/${editando}`, {
          method: 'PUT',
          token,
          body: dados
        });

        if (arquivo) {

          const fd = new FormData();

          fd.append('arquivo', arquivo);

          await api(
              `${CARROS}/${editando}/fotografia`,
              {
                method: 'POST',
                token,
                body: fd
              }
          );
        }

      } else {

        if (!arquivo) {
          throw Error('Fotografia obrigatória.');
        }

        const fd = new FormData();

        fd.append(
            'carro',
            new Blob(
                [JSON.stringify(dados)],
                { type: 'application/json' }
            )
        );

        fd.append('arquivo', arquivo);

        await api(CARROS, {
          method: 'POST',
          token,
          body: fd
        });
      }

      setPagina('admin');

      await listar();

      setAviso('Veículo salvo.');
    });
  }

  // EXCLUSAO LOGICA

  function excluir(c) {

    if (
        !admin ||
        !window.confirm(`Desativar ${c.modelo}?`)
    ) return;

    executar(async () => {

      await api(`${CARROS}/${c.id}`, {
        method: 'DELETE',
        token
      });

      await listar();

      setAviso('Veículo desativado.');
    });
  }

  // DETALHES DO VEICULO

  function ver(c) {

    executar(async () => {

      setDetalhe(
          await api(`${CARROS}/${c.id}`, { token })
      );

      setPagina('detalhe');
    });
  }

  // CAMPOS AUXILIARES

  const campo = (
      k,
      label,
      type = 'text',
      extra = {}
  ) => (
      <Campo
          key={k}
          label={label}
          type={type}
          required
          value={form[k]}
          onChange={e =>
              setForm({
                ...form,
                [k]: e.target.value
              })
          }
          {...extra}
      />
  );

  const escolha = (k, label, opcoes) => (
      <Escolha
          label={label}
          opcoes={opcoes}
          value={form[k]}
          onChange={e =>
              setForm({
                ...form,
                [k]: e.target.value
              })
          }
      />
  );

  // INTERFACE

  return (

      <div className="app">

        <header>

          <h1>Loja Carro</h1>

          <span>
          {sessao
              ? `${sessao.usuario.nome} · ${sessao.usuario.perfil}`
              : 'Encontre seu próximo veículo'}
        </span>

        </header>

        <nav>

          <button onClick={() => navegar('inicio')}>
            Início
          </button>

          <button onClick={abrirCatalogo}>
            Catálogo
          </button>

          {admin && (
              <button onClick={abrirAdmin}>
                Administração
              </button>
          )}

          {sessao && (
              <button onClick={() => navegar('agendamentos')}>
                {admin ? 'Agendamentos' : 'Meus agendamentos'}
              </button>
          )}

          {sessao ? (
              <button onClick={sair}>
                Sair
              </button>
          ) : (
              <>
                <button onClick={() => navegar('login')}>
                  Entrar
                </button>

                <button onClick={() => navegar('cadastro')}>
                  Cadastrar
                </button>
              </>
          )}

        </nav>

        <main>

          {erro && (
              <p role="alert" className="erro">
                {erro}
              </p>
          )}

          {aviso && (
              <p className="aviso">
                {aviso}
              </p>
          )}

          {ocupado && <p>Carregando...</p>}

          {/* PAGINA INICIAL */}

          {pagina === 'inicio' && (

              <section>

                <h2>Bem-vindo à Loja Carro</h2>

                <p>
                  Consulte nosso catálogo de veículos disponíveis.
                </p>

                <button onClick={abrirCatalogo}>
                  Ver veículos
                </button>

              </section>

          )}

          {/* LOGIN E CADASTRO */}

          {['login', 'cadastro'].includes(pagina) && (

              <section>

                <h2>
                  {pagina === 'login'
                      ? 'Entrar'
                      : 'Cadastro de cliente'}
                </h2>

                <form onSubmit={autenticar}>

                  {pagina === 'cadastro' && (

                      <Campo
                          label="Nome"
                          required
                          maxLength={150}
                          value={cred.nome}
                          onChange={e =>
                              setCred({
                                ...cred,
                                nome: e.target.value
                              })
                          }
                      />

                  )}

                  <Campo
                      label="E-mail"
                      type="email"
                      required
                      value={cred.email}
                      onChange={e =>
                          setCred({
                            ...cred,
                            email: e.target.value
                          })
                      }
                  />

                  <Campo
                      label="Senha"
                      type="password"
                      required
                      minLength={
                        pagina === 'cadastro' ? 8 : 1
                      }
                      maxLength={72}
                      value={cred.senha}
                      onChange={e =>
                          setCred({
                            ...cred,
                            senha: e.target.value
                          })
                      }
                  />

                  <button disabled={ocupado}>
                    Confirmar
                  </button>

                </form>

              </section>

          )}

          {/* CATALOGO */}

          {pagina === 'catalogo' && (

              <>

                <h2>Catálogo de veículos</h2>

                <form
                    className="filtros"
                    onSubmit={e => {

                      e.preventDefault();

                      executar(() =>
                          listar({
                            ...filtros,
                            situacao: 'DISPONIVEL'
                          })
                      );
                    }}
                >

                  {Object.entries({
                    marca: 'Marca',
                    modelo: 'Modelo',
                    precoMinimo: 'Preço mínimo',
                    precoMaximo: 'Preço máximo',
                    anoModelo: 'Ano modelo'
                  }).map(([k, label]) => (

                      <Campo
                          key={k}
                          label={label}
                          type={
                            ['marca', 'modelo'].includes(k)
                                ? 'text'
                                : 'number'
                          }
                          value={filtros[k]}
                          onChange={e =>
                              setFiltros({
                                ...filtros,
                                [k]: e.target.value
                              })
                          }
                      />

                  ))}

                  <button disabled={ocupado}>
                    Filtrar
                  </button>

                </form>

                <div className="grade">

                  {carros
                      .filter(
                          c => c.situacao === 'DISPONIVEL'
                      )
                      .map(c => (

                          <article key={c.id}>

                            <Foto
                                key={c.fotografia}
                                carro={c}
                                token={token}
                            />

                            <h3>
                              {c.marca} {c.modelo}
                            </h3>

                            <strong>
                              {dinheiro(c.preco)}
                            </strong>

                            <p>
                              {c.anoModelo} · {c.quilometragem} km
                              · {c.combustivel}
                            </p>

                            <button onClick={() => ver(c)}>
                              Detalhes
                            </button>

                          </article>

                      ))}

                </div>

                {!ocupado &&
                    !carros.some(
                        c => c.situacao === 'DISPONIVEL'
                    ) && (

                        <p>Nenhum veículo disponível.</p>

                    )}

              </>

          )}

          {/* DETALHES */}

          {pagina === 'detalhe' && detalhe && (

              <section>

                <Foto
                    key={detalhe.fotografia}
                    carro={detalhe}
                    token={token}
                />

                <h2>
                  {detalhe.marca} {detalhe.modelo}
                </h2>

                <h3>
                  {dinheiro(detalhe.preco)}
                </h3>

                <p>
                  Fabricação/modelo:
                  {' '}
                  {detalhe.anoFabricacao}/{detalhe.anoModelo}
                </p>

                <p>
                  {detalhe.cor} · {detalhe.quilometragem} km
                  · {detalhe.combustivel}
                  · {detalhe.transmissao}
                </p>

                <p>{detalhe.descricao}</p>

                {!admin && detalhe.situacao === 'DISPONIVEL' && (
                    <button
                        onClick={() => {
                          if (sessao) {
                            setPagina('agendar');
                          } else {
                            navegar('login');
                          }
                        }}
                    >
                      Agendar visita
                    </button>
                )}

                <button onClick={abrirCatalogo}>
                  Voltar
                </button>

              </section>

          )}

          {/* PAINEL ADMINISTRATIVO */}

          {pagina === 'admin' && admin && (

              <>

                <h2>Painel administrativo</h2>

                <button onClick={novo}>
                  Cadastrar veículo
                </button>

                <div className="grade">

                  {carros.map(c => (

                      <article key={c.id}>

                        <Foto
                            key={c.fotografia}
                            carro={c}
                            token={token}
                        />

                        <h3>
                          {c.marca} {c.modelo}
                        </h3>

                        <p>
                          {dinheiro(c.preco)} · {c.situacao}
                        </p>

                        <button onClick={() => editar(c)}>
                          Editar
                        </button>

                        {' '}

                        <button
                            className="perigo"
                            disabled={ocupado}
                            onClick={() => excluir(c)}
                        >
                          Desativar
                        </button>

                      </article>

                  ))}

                </div>

              </>

          )}

          {/* FORMULARIO DE VEICULO */}

          {pagina === 'form' && admin && (

              <section>

                <h2>
                  {editando
                      ? 'Editar veículo'
                      : 'Cadastrar veículo'}
                </h2>

                <form onSubmit={salvar}>

                  {campo('marca', 'Marca')}

                  {campo('modelo', 'Modelo')}

                  {campo(
                      'anoFabricacao',
                      'Ano fabricação',
                      'number',
                      {
                        min: 1886,
                        max: new Date().getFullYear()
                      }
                  )}

                  {campo(
                      'anoModelo',
                      'Ano modelo',
                      'number',
                      {
                        min: 1886,
                        max: new Date().getFullYear() + 1
                      }
                  )}

                  {campo('cor', 'Cor')}

                  {campo(
                      'quilometragem',
                      'Quilometragem',
                      'number',
                      { min: 0 }
                  )}

                  {escolha(
                      'combustivel',
                      'Combustível',
                      combustiveis
                  )}

                  {escolha(
                      'transmissao',
                      'Transmissão',
                      transmissoes
                  )}

                  {campo(
                      'preco',
                      'Preço',
                      'number',
                      {
                        min: 0.01,
                        step: '0.01'
                      }
                  )}

                  {campo(
                      'descricao',
                      'Descrição',
                      'text',
                      { maxLength: 2000 }
                  )}

                  {escolha(
                      'situacao',
                      'Situação',
                      situacoes
                  )}

                  <Campo
                      label="Fotografia (JPG, PNG, WebP até 5 MB)"
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      required={!editando}
                      onChange={selecionarArquivo}
                  />

                  {preview && (

                      <img
                          className="foto"
                          src={preview}
                          alt="Pré-visualização da fotografia"
                      />

                  )}

                  <button disabled={ocupado}>
                    Salvar
                  </button>

                  <button
                      type="button"
                      onClick={abrirAdmin}
                  >
                    Cancelar
                  </button>

                </form>

              </section>

          )}

          {sessao && (
              pagina === 'agendamentos' ||
              (pagina === 'agendar' && detalhe && !admin)
          ) && (

              <Agendamentos
                  key={pagina}
                  token={token}
                  admin={admin}
                  carro={pagina === 'agendar' ? detalhe : null}
                  voltar={abrirCatalogo}
              />

          )}
        </main>

      </div>
  );
}