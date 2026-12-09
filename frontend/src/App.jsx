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

    if (carro.id != null && carro.fotografia) {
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

            if (!r.headers.get('content-type')?.startsWith('image/')) throw Error('Resposta não é uma imagem');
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
            <img src="/car-outline.svg" alt="" />
            <span>
            {falha
                ? 'Foto indisponível'
                : carro.fotografia
                    ? 'Carregando fotografia…'
                    : 'Foto não cadastrada'}
        </span>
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

      <div className={`app ${pagina === 'inicio' ? 'landing' : 'interior'} ${admin ? 'staff' : ''}`}>

        <div className="topline"><span>LOJA CARRO · EXPERIÊNCIA AUTOMOTIVA</span><span>Catálogo digital / Test drive</span></div><div className="masthead"><header>

          <h1><span className="brand-mark" aria-hidden="true"><svg viewBox="0 0 48 48" fill="none"><path d="M7 29l7-12h20l7 12v8h-5v-4H12v4H7z" stroke="currentColor" strokeWidth="2.5" strokeLinejoin="round"/><path d="M9 28h30M13 30h5m12 0h5" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round"/></svg></span> LOJA<span className="brand-accent">CARRO</span></h1>

          <span>
          {sessao
              ? `${sessao.usuario.nome} · ${sessao.usuario.perfil}`
              : 'Encontre seu próximo veículo'}
        </span>

        </header>

        <nav aria-label="Navegação principal">

          <button aria-current={pagina === 'inicio' ? 'page' : undefined} onClick={() => navegar('inicio')}>
            Início
          </button>

          <button aria-current={pagina === 'catalogo' ? 'page' : undefined} onClick={abrirCatalogo}>
            Catálogo
          </button>

          {admin && (
              <button aria-current={pagina === 'admin' ? 'page' : undefined} onClick={abrirAdmin}>
                Administração
              </button>
          )}

          {sessao && (
              <button aria-current={pagina === 'agendamentos' ? 'page' : undefined} onClick={() => navegar('agendamentos')}>
                {admin ? 'Agendamentos' : 'Meus agendamentos'}
              </button>
          )}

          {sessao ? (
              <button onClick={sair}>
                Sair
              </button>
          ) : (
              <>
                <button aria-current={pagina === 'login' ? 'page' : undefined} onClick={() => navegar('login')}>
                  Entrar
                </button>

                <button aria-current={pagina === 'cadastro' ? 'page' : undefined} onClick={() => navegar('cadastro')}>
                  Cadastrar
                </button>
              </>
          )}

        </nav></div>

        <main className={`page-${pagina}`}>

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

              <>
<section className="midhero"><div><small>LOJACARRO / EXPERIÊNCIA AUTOMOTIVA</small><h2>O mundo<br/>é seu.</h2><p>Descubra seu próximo veículo e sinta a diferença ao volante.</p><button onClick={abrirCatalogo}>Ver veículos ↗</button></div><figure><img src="/banner-porsche.jpg" alt="Porsche azul em uma estrada entre montanhas"/><figcaption>Imagem ilustrativa</figcaption></figure></section>
<section className="midstory"><div><small>01 / A ESCOLHA</small><h2>Mais que um carro.<br/><em>Um novo caminho.</em></h2><p>Explore nosso estoque, compare características e encontre o veículo que acompanha seu estilo de vida.</p><button onClick={abrirCatalogo}>Explorar catálogo ↗</button></div><img src="/banner-porsche.jpg" alt="Fotografia automotiva" loading="lazy"/></section>
<section className="midvisit"><div><small>02 / AO VOLANTE</small><h2>A melhor decisão começa dirigindo.</h2><p>Reserve seu test drive diretamente pela plataforma.</p><button onClick={abrirCatalogo}>Escolher veículo ↗</button></div><div className="midsteps"><div><small>01</small><h3>Descubra</h3><p>Explore modelos, preços e especificações.</p></div><div><small>02</small><h3>Reserve</h3><p>Entre na sua conta e escolha um horário disponível.</p></div><div><small>03</small><h3>Experimente</h3><p>Acompanhe sua reserva nos agendamentos.</p></div></div></section>
              </>
          )}

          {/* LOGIN E CADASTRO */}

          {['login', 'cadastro'].includes(pagina) && (

              <section className="auth-layout"><div className="auth-art"><span className="eyebrow">LOJA CARRO / SUA CONTA</span><h2>O caminho é seu.</h2><p>Uma experiência digital para encontrar seu próximo veículo.</p></div><div className="auth-content"><span className="eyebrow">ACESSO À PLATAFORMA</span>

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
                <p className="auth-switch">{pagina === 'login' ? 'Ainda não tem conta?' : 'Já possui uma conta?'} <button className="text-button" onClick={() => navegar(pagina === 'login' ? 'cadastro' : 'login')}>{pagina === 'login' ? 'Criar conta' : 'Acessar conta'}</button></p></div>
              </section>

          )}

          {/* CATALOGO */}

          {pagina === 'catalogo' && (

              <>

                <div className="page-heading"><span className="eyebrow">ESTOQUE / ENCONTRE SEU CARRO</span><h2>Catálogo de veículos</h2><p>Escolha o veículo que combina com você.</p></div>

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

                <div className="results-heading"><strong>{carros.filter(c => c.situacao === 'DISPONIVEL').length} veículos disponíveis</strong><button className="text-button" disabled={ocupado} onClick={() => { setFiltros({marca:'',modelo:'',precoMinimo:'',precoMaximo:'',anoModelo:''}); executar(() => listar()); }}>Limpar filtros</button></div>
                <div className="grade">

                  {carros
                      .filter(
                          c => c.situacao === 'DISPONIVEL'
                      )
                      .map(c => (

                          <article className="vehicle-card" key={c.id}>

                            <Foto
                                key={c.fotografia}
                                carro={c}
                                token={token}
                            />

                            <div className="card-body"><span className="stock-status">Disponível</span>
                            <h3>
                              {c.marca} {c.modelo}
                            </h3>

                            <strong>
                              {dinheiro(c.preco)}
                            </strong>

                            <div className="vehicle-specs"><span><small>ANO</small>{c.anoModelo}</span><span><small>KM</small>{Number(c.quilometragem).toLocaleString('pt-BR')}</span><span><small>CÂMBIO</small>{c.transmissao === 'AUTOMATICA' ? 'Automático' : c.transmissao}</span></div><p className="fuel">Combustível · {c.combustivel}</p>

                            <button onClick={() => ver(c)}>
                              Detalhes <span aria-hidden="true">→</span>
                            </button></div>

                          </article>

                      ))}

                </div>

                {!ocupado &&
                    !carros.some(
                        c => c.situacao === 'DISPONIVEL'
                    ) && (

                        <div className="empty-state"><h3>Nenhum veículo disponível.</h3><p>Tente alterar os filtros para encontrar outras opções.</p></div>

                    )}

              </>

          )}

          {/* DETALHES */}

          {pagina === 'detalhe' && detalhe && (

              <section className="detail-layout"><div className="detail-media"><span className="eyebrow">CATÁLOGO / DETALHES</span>
                <Foto
                    key={detalhe.fotografia}
                    carro={detalhe}
                    token={token}
                /></div><div className="detail-content"><span className="stock-status">{detalhe.situacao}</span>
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
                </button></div>
              </section>

          )}

          {/* PAINEL ADMINISTRATIVO */}

          {pagina === 'admin' && admin && (

              <>

                <div className="page-heading"><span className="eyebrow">GESTÃO / ESTOQUE</span><h2>Painel administrativo</h2><p>Gerencie os veículos e acompanhe a disponibilidade.</p></div><div className="metrics">{[["Veículos",carros.length],["Disponíveis",carros.filter(c=>c.situacao==='DISPONIVEL').length],["Reservados",carros.filter(c=>c.situacao==='RESERVADO').length],["Vendidos",carros.filter(c=>c.situacao==='VENDIDO').length]].map(([label,n])=><div key={label}><span>{label}</span><strong>{n}</strong></div>)}</div>

                <div className="inventory-heading"><div><span className="eyebrow">INVENTÁRIO</span><h3>Veículos cadastrados</h3></div><button onClick={novo}>Cadastrar veículo</button></div>

                <div className="grade">

                  {carros.map(c => (

                      <article className="vehicle-card" key={c.id}>

                        <Foto
                            key={c.fotografia}
                            carro={c}
                            token={token}
                        />

                        <div className="card-body"><span className={`stock-status ${c.situacao.toLowerCase()}`}>{c.situacao}</span>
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
                        </button></div>

                      </article>

                  ))}

                </div>

              </>

          )}

          {/* FORMULARIO DE VEICULO */}

          {pagina === 'form' && admin && (

              <section><span className="eyebrow">GESTÃO / DADOS DO VEÍCULO</span>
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
<footer className="midfooter"><div><small>EXPERIÊNCIA AUTOMOTIVA DIGITAL</small><h2>O próximo destino é seu.</h2><button onClick={abrirCatalogo}>Explorar veículos ↗</button></div><div className="midfootnav"><strong>LOJACARRO.</strong><button onClick={() => navegar('inicio')}>Página inicial</button><button onClick={abrirCatalogo}>Catálogo</button>{sessao ? <button onClick={() => navegar('agendamentos')}>Agendamentos</button> : <button onClick={() => navegar('login')}>Minha conta</button>}</div></footer>

      </div>
  );
}