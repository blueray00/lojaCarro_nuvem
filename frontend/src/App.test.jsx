import React from 'react';

import {
    describe,
    it,
    expect,
    vi,
    beforeEach,
    afterEach
} from 'vitest';

import {
    render,
    screen,
    cleanup,
    fireEvent,
    waitFor
} from '@testing-library/react';

import '@testing-library/jest-dom/vitest';

import App from './App';
import Agendamentos from './Agendamentos';

import { api, CARROS } from './api';
import { within } from '@testing-library/dom';

vi.mock('./api', () => ({
    api: vi.fn(),
    CARROS: 'http://localhost:8080/carro',
    USUARIOS: 'http://localhost:8081'
}));

const carro = {
    id: 1,
    marca: 'Toyota',
    modelo: 'Corolla',
    anoFabricacao: 2023,
    anoModelo: 2024,
    cor: 'Prata',
    quilometragem: 10000,
    combustivel: 'FLEX',
    transmissao: 'AUTOMATICA',
    preco: 120000,
    descricao: 'Veículo de teste',
    situacao: 'DISPONIVEL',
    fotografia: null
};

describe('Loja Carro - Frontend', () => {

    beforeEach(() => {
        vi.resetAllMocks();
    });

    afterEach(() => {
        cleanup();
    });

    // TESTE 1 - LISTAGEM DE VEICULOS

    it('deve exibir os veículos disponíveis no catálogo', async () => {

        api.mockResolvedValue([carro]);

        render(<App />);

        fireEvent.click(
            within(
                screen.getByRole('navigation', {
                    name: 'Navegação principal'
                })
            ).getByRole('button', {
                name: /^catálogo$/i
            })
        );

        expect(
            await screen.findByText('Toyota Corolla')
        ).toBeInTheDocument();

        expect(api).toHaveBeenCalledWith(
            CARROS,
            expect.any(Object)
        );
    });

    // TESTE 2 - VALIDACAO DO LOGIN

    it('deve exigir email e senha no login', () => {

        render(<App />);

        fireEvent.click(
            screen.getByRole('button', {
                name: /^entrar$/i
            })
        );

        const email = document.querySelector(
            'input[type="email"]'
        );

        const senha = document.querySelector(
            'input[type="password"]'
        );

        expect(email).toBeRequired();
        expect(senha).toBeRequired();

        expect(email.checkValidity()).toBe(false);
        expect(senha.checkValidity()).toBe(false);

        expect(api).not.toHaveBeenCalled();
    });

    // TESTE 3 - VALIDACAO DO CADASTRO DE VEICULO

    it('deve exigir os dados obrigatórios do veículo', async () => {

        api.mockResolvedValueOnce({
            token: 'token-admin',
            usuario: {
                id: 1,
                nome: 'Administrador',
                perfil: 'ADMIN'
            }
        });

        render(<App />);

        fireEvent.click(
            screen.getByRole('button', {
                name: /^entrar$/i
            })
        );

        fireEvent.change(
            document.querySelector('input[type="email"]'),
            {
                target: {
                    value: 'admin@teste.com'
                }
            }
        );

        fireEvent.change(
            document.querySelector('input[type="password"]'),
            {
                target: {
                    value: 'Senha123'
                }
            }
        );

        fireEvent.submit(
            document.querySelector('form')
        );

        const administracao =
            await screen.findByRole('button', {
                name: /^administração$/i
            });

        api.mockResolvedValue([]);

        fireEvent.click(administracao);

        fireEvent.click(
            await screen.findByRole('button', {
                name: /cadastrar veículo/i
            })
        );

        const formulario =
            document.querySelector('form');

        expect(formulario).toBeInTheDocument();

        expect(
            formulario.querySelector('input[type="file"]')
        ).toBeRequired();

        expect(
            formulario.checkValidity()
        ).toBe(false);
    });

    // TESTE 4 - INTEGRACAO COM A API DE VEICULOS

    it('deve enviar os filtros para a API de veículos', async () => {

        api.mockResolvedValue([carro]);

        render(<App />);

        fireEvent.click(
            within(
                screen.getByRole('navigation', {
                    name: 'Navegação principal'
                })
            ).getByRole('button', {
                name: /^catálogo$/i
            })
        );

        await screen.findByText('Toyota Corolla');

        const marca = screen.getByLabelText(/marca/i);

        fireEvent.change(marca, {
            target: {
                value: 'Toyota'
            }
        });

        fireEvent.submit(
            marca.closest('form')
        );

        await waitFor(() => {

            expect(api).toHaveBeenCalledWith(
                expect.stringContaining('marca=Toyota'),
                expect.any(Object)
            );

        });
    });

    // TESTE 5 - VALIDACAO DO AGENDAMENTO

    it('deve impedir confirmação sem data e horário', () => {

        render(
            <Agendamentos
                token="token-cliente"
                admin={false}
                carro={carro}
                voltar={vi.fn()}
            />
        );

        expect(
            screen.getByRole('button', {
                name: /confirmar agendamento/i
            })
        ).toBeDisabled();

        expect(
            screen.getByRole('button', {
                name: /consultar horários/i
            })
        ).toBeDisabled();

        expect(api).not.toHaveBeenCalled();
    });
});