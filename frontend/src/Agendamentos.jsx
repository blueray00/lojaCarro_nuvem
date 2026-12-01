import { useState, useEffect } from 'react';
import { api, CARROS } from './api';
import './Agendamentos.css';

const URL = `${CARROS.replace(/\/carro\/?$/, '')}/agendamentos`;

function dataAtual() {
    return new Intl.DateTimeFormat('en-CA', {
        timeZone: 'America/Fortaleza',
        year: 'numeric',
        month: '2-digit',
        day: '2-digit'
    }).format(new Date());
}

function formatarData(data) {
    if (!data) return '';

    const [dia, hora] = data.split('T');

    return `${dia.split('-').reverse().join('/')} às ${hora.slice(0, 5)}`;
}

function visitaFutura(inicio) {
    return new Date(`${inicio}-03:00`).getTime() > Date.now();
}

export default function Agendamentos({
                                         token,
                                         admin,
                                         carro,
                                         voltar
                                     }) {

    const [data, setData] = useState('');
    const [hora, setHora] = useState('');
    const [horarios, setHorarios] = useState([]);
    const [agendamentos, setAgendamentos] = useState([]);
    const [veiculos, setVeiculos] = useState([]);

    const [filtroData, setFiltroData] = useState('');
    const [filtroCarro, setFiltroCarro] = useState('');

    const [erro, setErro] = useState('');
    const [aviso, setAviso] = useState('');
    const [ocupado, setOcupado] = useState(false);
    const [consultado, setConsultado] = useState(false);

    const [modoAgendar, setModoAgendar] = useState(
        Boolean(carro) && !admin
    );

    async function executar(funcao) {

        setErro('');
        setAviso('');
        setOcupado(true);

        try {
            await funcao();
        } catch (e) {
            setErro(
                e.message === 'Failed to fetch'
                    ? 'Não foi possível conectar ao servidor.'
                    : e.message
            );
        } finally {
            setOcupado(false);
        }
    }

    // LISTAR AGENDAMENTOS

    async function listar(limpar = false) {

        let endereco = `${URL}/meus`;

        if (admin) {

            const parametros = new URLSearchParams();

            if (!limpar && filtroData) {
                parametros.set('data', filtroData);
            }

            if (!limpar && filtroCarro) {
                parametros.set('carroId', filtroCarro);
            }

            endereco = `${URL}/admin`;

            if (parametros.size) {
                endereco += `?${parametros}`;
            }
        }

        const resultado = await api(endereco, { token });

        setAgendamentos(resultado);
    }

    useEffect(() => {

        if (!modoAgendar) {

            executar(async () => {

                await listar();

                if (admin) {
                    setVeiculos(await api(CARROS, { token }));
                }
            });
        }

    }, [modoAgendar, admin, token]);

    // CONSULTAR DISPONIBILIDADE

    async function consultarHorarios() {

        setHora('');
        setHorarios([]);
        setConsultado(false);

        if (!data) {
            setErro('Selecione uma data.');
            return;
        }

        await executar(async () => {

            const parametros = new URLSearchParams({
                carroId: carro.id,
                data
            });

            const resultado = await api(
                `${URL}/disponibilidade?${parametros}`,
                { token }
            );

            setHorarios(resultado);
            setConsultado(true);
        });
    }

    // CONFIRMAR AGENDAMENTO

    async function confirmar(e) {

        e.preventDefault();

        if (!data || !hora) {
            setErro('Selecione a data e o horário.');
            return;
        }

        await executar(async () => {

            const horario = hora.slice(0, 5);

            await api(URL, {
                method: 'POST',
                token,
                body: {
                    carroId: carro.id,
                    inicio: `${data}T${horario}:00`
                }
            });

            setModoAgendar(false);
            setAviso('Visita agendada com sucesso!');
        });
    }

    // CANCELAR

    async function cancelar(agendamento) {

        if (!window.confirm('Deseja cancelar esta visita?')) {
            return;
        }

        await executar(async () => {

            await api(
                `${URL}/${agendamento.id}/cancelar`,
                {
                    method: 'PUT',
                    token
                }
            );

            await listar();

            setAviso('Agendamento cancelado com sucesso.');
        });
    }

    // MARCAR COMO REALIZADO

    async function realizar(agendamento) {

        if (!window.confirm('Confirmar a realização desta visita?')) {
            return;
        }

        await executar(async () => {

            await api(
                `${URL}/${agendamento.id}/realizar`,
                {
                    method: 'PUT',
                    token
                }
            );

            await listar();

            setAviso('Visita marcada como realizada.');
        });
    }

    return (

        <section className="agenda">

            {erro && (
                <div className="erro" role="alert">
                    {erro}
                </div>
            )}

            {aviso && (
                <div className="aviso">
                    {aviso}
                </div>
            )}

            {ocupado && <p>Carregando...</p>}

            {modoAgendar ? (

                <>

                    <h2>Agendar visita</h2>

                    <div className="agenda-veiculo">

                        <h3>
                            {carro.marca} {carro.modelo}
                        </h3>

                        <p>
                            Ano: {carro.anoModelo}
                        </p>

                        <p>
                            Duração da visita: 30 minutos
                        </p>

                        <p>
                            Atendimento de segunda a sábado,
                            das 08h às 18h.
                        </p>

                    </div>

                    <form
                        className="agenda-form"
                        onSubmit={confirmar}
                    >

                        <label>
                            Data da visita

                            <input
                                type="date"
                                min={dataAtual()}
                                value={data}
                                required
                                onChange={e => {

                                    setData(e.target.value);
                                    setHora('');
                                    setHorarios([]);
                                    setConsultado(false);

                                }}
                            />

                        </label>

                        <button
                            type="button"
                            onClick={consultarHorarios}
                            disabled={ocupado || !data}
                        >
                            Consultar horários
                        </button>

                        {consultado && horarios.length === 0 && (

                            <p>
                                Nenhum horário disponível
                                para esta data.
                            </p>

                        )}

                        {horarios.length > 0 && (

                            <>

                                <h3>Horários disponíveis</h3>

                                <div className="agenda-horarios">

                                    {horarios.map(h => (

                                        <button
                                            key={h}
                                            type="button"
                                            className={
                                                hora === h
                                                    ? 'selecionado'
                                                    : ''
                                            }
                                            onClick={() => setHora(h)}
                                            disabled={ocupado}
                                            aria-pressed={hora === h}
                                        >
                                            {h.slice(0, 5)}
                                        </button>

                                    ))}

                                </div>

                                {hora && (

                                    <p>
                                        Horário selecionado:
                                        {' '}
                                        <strong>
                                            {hora.slice(0, 5)}
                                        </strong>
                                    </p>

                                )}

                            </>

                        )}

                        <div className="agenda-acoes">

                            <button
                                type="submit"
                                disabled={ocupado || !hora}
                            >
                                Confirmar agendamento
                            </button>

                            <button
                                type="button"
                                onClick={voltar}
                            >
                                Voltar
                            </button>

                        </div>

                    </form>

                </>

            ) : (

                <>

                    <h2>
                        {admin
                            ? 'Gerenciamento de agendamentos'
                            : 'Meus agendamentos'}
                    </h2>

                    {admin && (

                        <form
                            className="agenda-filtros"
                            onSubmit={e => {

                                e.preventDefault();
                                executar(() => listar());

                            }}
                        >

                            <label>
                                Data

                                <input
                                    type="date"
                                    value={filtroData}
                                    onChange={e =>
                                        setFiltroData(e.target.value)
                                    }
                                />

                            </label>

                            <label>
                                Veículo

                                <select
                                    value={filtroCarro}
                                    onChange={e =>
                                        setFiltroCarro(e.target.value)
                                    }
                                >

                                    <option value="">
                                        Todos os veículos
                                    </option>

                                    {veiculos.map(v => (

                                        <option
                                            key={v.id}
                                            value={v.id}
                                        >
                                            {v.marca} {v.modelo} - #{v.id}
                                        </option>

                                    ))}

                                </select>

                            </label>

                            <button
                                type="submit"
                                disabled={ocupado}
                            >
                                Filtrar
                            </button>

                            <button
                                type="button"
                                disabled={ocupado}
                                onClick={() => {

                                    setFiltroData('');
                                    setFiltroCarro('');

                                    executar(() => listar(true));

                                }}
                            >
                                Limpar filtros
                            </button>

                        </form>

                    )}

                    {!ocupado && agendamentos.length === 0 && (

                        <p>Nenhum agendamento encontrado.</p>

                    )}

                    <div className="agenda-lista">

                        {agendamentos.map(a => (

                            <article
                                key={a.id}
                                className="agenda-card"
                            >

                                <div className="agenda-card-topo">

                                    <h3>
                                        {a.marca} {a.modelo}
                                    </h3>

                                    <span
                                        className={
                                            `agenda-status ${a.status.toLowerCase()}`
                                        }
                                    >
                                        {a.status}
                                    </span>

                                </div>

                                {admin && (

                                    <p>
                                        <strong>Cliente:</strong>
                                        {' '}
                                        {a.clienteNome || `#${a.clienteId}`}
                                    </p>

                                )}

                                <p>
                                    <strong>Início:</strong>
                                    {' '}
                                    {formatarData(a.inicio)}
                                </p>

                                <p>
                                    <strong>Término:</strong>
                                    {' '}
                                    {formatarData(a.fim)}
                                </p>

                                <p>
                                    <strong>Agendamento:</strong>
                                    {' '}#{a.id}
                                </p>

                                {a.canceladoEm && (

                                    <p>
                                        <strong>Cancelado em:</strong>
                                        {' '}
                                        {formatarData(a.canceladoEm)}
                                    </p>

                                )}

                                {a.status === 'CONFIRMADO' && (

                                    <div className="agenda-acoes">

                                        {(admin || visitaFutura(a.inicio)) && (

                                            <button
                                                className="perigo"
                                                disabled={ocupado}
                                                onClick={() => cancelar(a)}
                                            >
                                                Cancelar visita
                                            </button>

                                        )}

                                        {admin && !visitaFutura(a.fim) && (

                                            <button
                                                disabled={ocupado}
                                                onClick={() => realizar(a)}
                                            >
                                                Marcar como realizada
                                            </button>

                                        )}

                                    </div>

                                )}

                            </article>

                        ))}

                    </div>

                    <button
                        type="button"
                        onClick={voltar}
                    >
                        Voltar
                    </button>

                </>

            )}

        </section>
    );
}